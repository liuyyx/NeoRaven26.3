package xyz.daikirai.compat.glu;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import xyz.daikirai.compat.gl.LegacyGL;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

public final class GLU {
    private GLU() {
    }

    public static void gluPerspective(float fovy, float aspect, float zNear, float zFar) {
        float top = (float) (Math.tan(Math.toRadians(fovy) * 0.5D) * zNear);
        float bottom = -top;
        float right = top * aspect;
        LegacyGL.glFrustum(-right, right, bottom, top, zNear, zFar);
    }

    public static void gluLookAt(float eyeX, float eyeY, float eyeZ,
                                 float centerX, float centerY, float centerZ,
                                 float upX, float upY, float upZ) {
        Matrix4f view = new Matrix4f().lookAt(
                new Vector3f(eyeX, eyeY, eyeZ),
                new Vector3f(centerX, centerY, centerZ),
                new Vector3f(upX, upY, upZ));
        LegacyGL.multMatrix(view);
    }

    public static boolean gluProject(float x, float y, float z,
                                     FloatBuffer model, FloatBuffer projection, IntBuffer viewport,
                                     FloatBuffer out) {
        return Project.gluProject(x, y, z, model, projection, viewport, out);
    }
}
