package xyz.daikirai.module.movement;

import xyz.daikirai.compat.LegacyInput;
import xyz.daikirai.compat.LegacyRender;
import xyz.daikirai.compat.LegacyKeys;

import net.minecraft.core.Direction;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.WorldEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.gl.GL11;
import xyz.daikirai.gui.onyx.material.Theme;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.ModuleManager;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.render.WorldRenderState;
import xyz.daikirai.util.MoveDirection;
import xyz.daikirai.util.PlayerUtils;
import xyz.daikirai.util.RotationUtils;

public final class TargetStrafeModule extends Module {
    private SliderSetting range, dots, thickness;
    private ButtonSetting holdJump, requireSpeedOrFlight, autoThirdPerson, circle, glow, behind;
    private LivingEntity target;
    private float yaw;
    private MoveDirection inputDirection;
    private boolean left, collided, ownsCamera, manualCamera;

    public TargetStrafeModule(int key) {
        super("TargetStrafe", Category.movement, key);
    }

    @Override public void link() {
        range = (SliderSetting) ModuleManager.setting(this, "Range");
        dots = (SliderSetting) ModuleManager.setting(this, "Dots");
        thickness = (SliderSetting) ModuleManager.setting(this, "Thickness");
        holdJump = (ButtonSetting) ModuleManager.setting(this, "Hold Jump");
        requireSpeedOrFlight = (ButtonSetting) ModuleManager.setting(this, "Require Speed or Flight");
        autoThirdPerson = (ButtonSetting) ModuleManager.setting(this, "Auto third person camera");
        circle = (ButtonSetting) ModuleManager.setting(this, "Circle");
        glow = (ButtonSetting) ModuleManager.setting(this, "Glow");
        behind = (ButtonSetting) ModuleManager.setting(this, "Behind");
    }

    @Override public void onEnable() {
        left = collided = false;
    }

    @Override public void onDisable() {
        clearTarget();
    }

    @Override public void onUpdate() {
        if (!eligible() || target != null && !valid(target)) clearTarget();
        else updateCamera();
    }

    @SubscribeEvent public void unload(WorldEvent.Unload event) {
        if (event.world.isClientSide()) clearTarget();
    }

    private void clearTarget() {
        target = null;
        collided = false;
        updateCamera();
    }

    private boolean eligible() {
        return mc.level != null && mc.player != null && mc.player.isAlive()
                && !mc.player.isSpectator() && mc.player.getVehicle() == null
                && mc.getCameraEntity() == mc.player && mc.gui.screen() == null
                && ModuleManager.enabled("Scaffold") == null && ModuleManager.enabled("Scaffold2") == null
                && (!holdJump.isToggled() || xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyJump))
                && (!requireSpeedOrFlight.isToggled() || ModuleManager.enabled("Speed") != null
                    || flying());
    }

    private boolean flying() {
        return mc.player.getAbilities().flying || ModuleManager.enabled("Fly") != null;
    }

    private boolean valid(Entity entity) {
        if (!(entity instanceof LivingEntity) || entity == mc.player
                || entity.level() != mc.level || !entity.isAlive()) return false;
        double limit = range.getInput() + 6;
        return mc.player.distanceToSqr(entity) <= limit * limit;
    }

    private LivingEntity findTarget() {
        Module aura2 = ModuleManager.enabled("KillAura2");
        Entity primary = aura2 == null ? null : aura2.getTarget();
        if (valid(primary)) return (LivingEntity) primary;
        Module aura = ModuleManager.enabled("KillAura");
        Entity fallback = aura == null ? null : aura.getTarget();
        return valid(fallback) ? (LivingEntity) fallback : null;
    }

    @Override public void onPostPlayerInput() {
        target = eligible() ? findTarget() : null;
        if (target == null) {
            clearTarget();
            return;
        }
        LocalPlayer player = mc.player;
        boolean leftKey = xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyLeft);
        boolean rightKey = xyz.daikirai.compat.LegacyKeys.isDown(mc.options.keyRight);
        if (leftKey != rightKey) left = leftKey;
        else if (player.horizontalCollision && !collided) left = !left;
        collided = player.horizontalCollision;
        yaw = orbitYaw(player, target);
        if (xyz.daikirai.compat.LegacyPackets.onGround(player) && !flying() && !groundAhead(player, yaw)) {
            if (!behind.isToggled()) {
                left = !left;
                yaw = orbitYaw(player, target);
            }
            if (!groundAhead(player, yaw)) {
                clearTarget();
                return;
            }
        }
        float forward = xyz.daikirai.compat.LegacyInput.forward(player);
        float strafe = xyz.daikirai.compat.LegacyInput.strafe(player);
        inputDirection = PlayerUtils.direction(forward, strafe);
        xyz.daikirai.compat.LegacyInput.setForward(player, (float) Math.min(1, Math.hypot(forward, strafe)));
        xyz.daikirai.compat.LegacyInput.setStrafe(player, 0);
        updateCamera();
    }

    private float orbitYaw(LocalPlayer player, LivingEntity center) {
        float bearing = RotationUtils.fromDelta(center.getX() - player.getX(), 0, center.getZ() - player.getZ())[0];
        double orbit = Math.toRadians(behind.isToggled() ? center.getYRot() + 180 : bearing + (left ? -135 : 135));
        double x = center.getX() - Math.sin(orbit) * range.getInput();
        double z = center.getZ() + Math.cos(orbit) * range.getInput();
        return RotationUtils.fromDelta(x - player.getX(), 0, z - player.getZ())[0];
    }

    private boolean groundAhead(LocalPlayer player, float direction) {
        double radians = Math.toRadians(direction);
        double x = player.getX() - Math.sin(radians), z = player.getZ() + Math.cos(radians);
        return xyz.daikirai.compat.LegacyWorld.rayTraceBlocks(mc.level, new Vec3(x, player.getY() + .1, z), new Vec3(x, player.getY() - 3, z), false, false, false) != null;
    }

    @Override public Float getMovementYaw() {
        if (!eligible() || !valid(target)) return null;
        return yaw;
    }

    public static TargetStrafeModule activeOrbit() {
        TargetStrafeModule module = (TargetStrafeModule) ModuleManager.enabled("TargetStrafe");
        return module != null && module.getMovementYaw() != null ? module : null;
    }

    public float orbitDirection() {
        return yaw;
    }

    MoveDirection inputDirection() {
        return inputDirection;
    }

    private void updateCamera() {
        if (target == null || !autoThirdPerson.isToggled()) {
            if (ownsCamera && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) == 1) xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options, 0);
            ownsCamera = manualCamera = false;
        } else if (ownsCamera && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) != 1) {
            ownsCamera = false;
            manualCamera = true;
        } else if (!ownsCamera && !manualCamera && xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) == 0) {
            xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options, 1);
            ownsCamera = true;
        }
    }

    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        if (!circle.isToggled() || !eligible() || !valid(target)) return;
        Vec3 center = WorldRenderState.position(target, event.partialTicks);
        EntityRenderDispatcher origin = mc.getEntityRenderDispatcher();
        double x = center.x - xyz.daikirai.compat.LegacyRender.viewX(origin);
        double y = center.y - xyz.daikirai.compat.LegacyRender.viewY(origin) + .025;
        double z = center.z - xyz.daikirai.compat.LegacyRender.viewZ(origin);
        int color = Theme.scheme().primary;
        float size = (float) thickness.getInput();
        try (WorldRenderState state = new WorldRenderState(false)) {
            GL11.glEnable(GL11.GL_POINT_SMOOTH);
            if (glow.isToggled()) {
                drawDots(x, y, z, size + 4, color, .14);
                drawDots(x, y, z, size + 2, color, .30);
            }
            drawDots(x, y, z, size, color, .94);
        }
    }

    private void drawDots(double x, double y, double z, float size, int color, double alpha) {
        double radius = range.getInput();
        int step = Math.max(1, (int) dots.getInput());
        GL11.glPointSize(size);
        WorldRenderState.color(color, alpha);
        GL11.glBegin(GL11.GL_POINTS);
        for (int i = 0; i < 360; i += step) {
            double angle = Math.toRadians(i);
            GL11.glVertex3d(x + Math.sin(angle) * radius, y, z + Math.cos(angle) * radius);
        }
        GL11.glEnd();
    }
}
