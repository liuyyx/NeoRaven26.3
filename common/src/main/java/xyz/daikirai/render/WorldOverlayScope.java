package xyz.daikirai.render;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import xyz.daikirai.compat.gl.LegacyGL;

/**
 * Restores the camera view/projection while {@code RenderWorldLastEvent} subscribers draw auras,
 * outlines and trails. Level rendering has already restored its own matrices by then; without this
 * scope every immediate vertex is transformed by an identity projection and never reaches the
 * screen.
 */
public final class WorldOverlayScope implements AutoCloseable {
    private static ProjectionMatrixBuffer projectionBuffer;
    private static boolean active;
    private static boolean pushed;

    private WorldOverlayScope() {
    }

    public static WorldOverlayScope begin(Matrix4f projection, Matrix4f viewRotation) {
        if (active || projection == null || viewRotation == null) {
            return new WorldOverlayScope();
        }
        if (projectionBuffer == null) {
            projectionBuffer = new ProjectionMatrixBuffer("neoraven-world-overlay");
        }
        active = true;
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(projection), ProjectionType.PERSPECTIVE);
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.identity();
        stack.mul(viewRotation);
        pushed = true;
        LegacyGL.pushMatrix();
        LegacyGL.modelView().identity();
        return new WorldOverlayScope();
    }

    @Override
    public void close() {
        if (!active) {
            return;
        }
        LegacyGL.popMatrix();
        if (pushed) {
            RenderSystem.getModelViewStack().popMatrix();
            pushed = false;
        }
        RenderSystem.restoreProjectionMatrix();
        active = false;
    }
}
