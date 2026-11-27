package xyz.daikirai.module.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.compat.TickEvent;
import xyz.daikirai.compat.gl.GL11;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.module.setting.ColorSetting;
import xyz.daikirai.module.setting.SliderSetting;
import xyz.daikirai.render.WorldRenderState;
import xyz.daikirai.render.furiah.module.trails.FuriahTrails;
import xyz.daikirai.render.furiah.module.trails.TrailStyle;

public final class TrailsModule extends VisualModule {
    private static final TrailStyle[] FURIAH_STYLES = TrailStyle.values();
    private final SliderSetting mode = mode("Mode", 0, modeNames());
    private final ColorSetting color = color("Color", -10178561);
    private final SliderSetting length = slider("Length", 1, .25, 5, .05, " s");
    private final SliderSetting opacity = slider("Opacity", 60, 5, 100, 5, "%");
    private final SliderSetting lineWidth = slider("Line width", 1.5, .5, 5, .5, " px");
    private final SliderSetting pointSize = slider("Point size", 4, 1, 12, .5, " px");
    private final ButtonSetting firstPerson = toggle("First person", false);
    private final ButtonSetting throughWalls = toggle("Through walls", false);
    private final List<Sample> samples = new ArrayList<Sample>();
    private ClientLevel world;
    private FuriahTrails furiah;

    public TrailsModule(int key) { super("Trails", key); }
    private static String[] modeNames() {
        String[] names = new String[2 + FURIAH_STYLES.length];
        names[0] = "Wall";
        names[1] = "Points";
        for (int i = 0; i < FURIAH_STYLES.length; i++) names[2 + i] = FURIAH_STYLES[i].displayName();
        return names;
    }

    private void clear() {
        samples.clear();
        world = mc.level;
        if (furiah != null) furiah.clear();
    }
    @Override public void onEnable() { clear(); }
    @Override public void onDisable() { clear(); }

    private void prune(long now) { samples.removeIf(sample -> now - sample.time >= length.getInput() * 1000); }

    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (world != mc.level || mc.player == null) clear();
        if (world == null || mc.player == null) return;
        long now = System.currentTimeMillis();
        prune(now);
        Vec3 p = new Vec3(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        if (samples.isEmpty() || samples.get(samples.size() - 1).position.distanceToSqr(p) > 1E-8)
            samples.add(new Sample(p, now));
    }

    @SubscribeEvent public void render(RenderWorldLastEvent event) {
        if (world != mc.level) clear();
        if (mc.player == null || world == null || mc.getCameraEntity() == null) return;
        int selected = (int) mode.getInput();
        if (selected >= 2) {
            if (furiah == null) furiah = new FuriahTrails();
            furiah.render(FURIAH_STYLES[selected - 2], event.partialTicks, length.getInput(), opacity.getInput(),
                    color.color(), throughWalls.isToggled(), xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) != 0 || firstPerson.isToggled());
            return;
        }
        if (furiah != null) furiah.clear();
        long now = System.currentTimeMillis();
        prune(now);
        if (samples.isEmpty() || xyz.daikirai.compat.LegacyCamera.thirdPersonView(mc.options) == 0 && !firstPerson.isToggled()) return;
        List<Sample> path = new ArrayList<Sample>(samples);
        path.add(new Sample(WorldRenderState.position(mc.player, event.partialTicks), now));
        Vec3 origin = WorldRenderState.camera(event.partialTicks);
        double h = mc.player.getBbHeight() * (mc.player.isShiftKeyDown() ? .8 : 1);
        draw(path, origin, h, now);
    }

    public void previewLegacy(java.util.function.DoubleFunction<Vec3> path, double seconds) {
        long now = Math.round(seconds * 1000);
        List<Sample> demo = new ArrayList<>();
        double age = Math.min(seconds, length.getInput());
        for (int i = 0; i <= 48; i++) {
            double at = seconds - age * (48 - i) / 48;
            demo.add(new Sample(path.apply(at), Math.round(at * 1000)));
        }
        draw(demo, new Vec3(0, 0, 0), 1.8, now);
    }

    private void draw(List<Sample> path, Vec3 origin, double h, long now) {
        try (WorldRenderState state = new WorldRenderState(throughWalls.isToggled())) {
            GL11.glTranslated(-origin.x, -origin.y, -origin.z);
            if (mode.getInput() == 1) {
                GL11.glEnable(GL11.GL_POINT_SMOOTH);
                GL11.glPointSize((float) pointSize.getInput());
                GL11.glBegin(GL11.GL_POINTS);
                for (Sample sample : path) vertex(sample, .8, now, true);
                GL11.glEnd();
            } else {
                GL11.glBegin(GL11.GL_QUADS);
                for (int i = 1; i < path.size(); i++) {
                    Sample a = path.get(i - 1), b = path.get(i);
                    vertex(a, 0, now, false); vertex(a, h, now, false);
                    vertex(b, h, now, false); vertex(b, 0, now, false);
                }
                GL11.glEnd();
                GL11.glLineWidth((float) lineWidth.getInput());
                for (double y : new double[]{.004, h - .004}) {
                    GL11.glBegin(GL11.GL_LINE_STRIP);
                    for (Sample sample : path) vertex(sample, y, now, true);
                    GL11.glEnd();
                }
            }
        }
    }

    private void vertex(Sample s, double y, long now, boolean edge) {
        double remaining = Math.max(0, 1 - (now - s.time) / (length.getInput() * 1000));
        WorldRenderState.color(color.color(), Math.min(1, opacity.getInput() / 100 * (edge ? 2.5 : 1)) * remaining);
        GL11.glVertex3d(s.position.x, s.position.y + y, s.position.z);
    }

    private static final class Sample {
        final Vec3 position;
        final long time;
        Sample(Vec3 position, long time) { this.position = position; this.time = time; }
    }
}
