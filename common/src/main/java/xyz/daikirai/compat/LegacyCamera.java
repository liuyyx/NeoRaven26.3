package xyz.daikirai.compat;

import net.minecraft.client.CameraType;
import net.minecraft.client.Options;

public final class LegacyCamera {
    private LegacyCamera() {
    }

    public static int thirdPersonView(Options options) {
        if (options == null) return 0;
        return switch (options.getCameraType()) {
            case FIRST_PERSON -> 0;
            case THIRD_PERSON_BACK -> 1;
            case THIRD_PERSON_FRONT -> 2;
        };
    }

    public static void thirdPersonView(Options options, int view) {
        if (options == null) return;
        options.setCameraType(switch (view) {
            case 1 -> CameraType.THIRD_PERSON_BACK;
            case 2 -> CameraType.THIRD_PERSON_FRONT;
            default -> CameraType.FIRST_PERSON;
        });
    }
}
