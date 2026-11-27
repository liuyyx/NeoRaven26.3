package xyz.daikirai.compat.glu;

import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/** GLU project/unproject replacement using JOML. */
public final class Project {
    private Project() {
    }

    public static boolean gluProject(float objX, float objY, float objZ,
                                     FloatBuffer model, FloatBuffer projection, IntBuffer viewport,
                                     FloatBuffer out) {
        Matrix4f modelView = new Matrix4f().set(model.duplicate());
        Matrix4f proj = new Matrix4f().set(projection.duplicate());
        Vector4f point = new Vector4f(objX, objY, objZ, 1.0F);
        proj.mul(modelView).transform(point);
        if (point.w == 0.0F) return false;
        float x = point.x / point.w;
        float y = point.y / point.w;
        float z = point.z / point.w;
        int vx = viewport.get(viewport.position());
        int vy = viewport.get(viewport.position() + 1);
        int vw = viewport.get(viewport.position() + 2);
        int vh = viewport.get(viewport.position() + 3);
        out.put(out.position(), vx + (1.0F + x) * vw * 0.5F);
        out.put(out.position() + 1, vy + (1.0F + y) * vh * 0.5F);
        out.put(out.position() + 2, (1.0F + z) * 0.5F);
        return true;
    }
}
