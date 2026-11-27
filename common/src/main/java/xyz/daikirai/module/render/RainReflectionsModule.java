package xyz.daikirai.module.render;

import xyz.daikirai.compat.ActiveRenderInfo;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.WorldEvent;
import xyz.daikirai.compat.EventPriority;
import xyz.daikirai.compat.SubscribeEvent;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.render.RainReflectionRenderer;
import xyz.daikirai.render.furiah.render.OptiFineCompat;

public final class RainReflectionsModule extends Module {
    public static final String NAME = "Rain Reflections";
    private final RainReflectionRenderer renderer = new RainReflectionRenderer();

    public RainReflectionsModule(int key) {
        super(NAME, Category.render, key);
    }

    @Override public void onEnable() {
        renderer.reset();
    }

    @Override public void onDisable() {
        renderer.dispose();
    }

    @SubscribeEvent public void unload(WorldEvent.Unload event) {
        if (event.world.isClientSide()) renderer.dispose();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void render(RenderWorldLastEvent event) {
        if (mc.level == null || (xyz.daikirai.compat.LegacyWorld.dimensionId(mc.level) == -1) || mc.getCameraEntity() == null) return;
        float rain = mc.level.getRainLevel(event.partialTicks);
        if (rain <= 0.01F || OptiFineCompat.shadersActive()) return;
        if (xyz.daikirai.compat.Material.from(ActiveRenderInfo.getBlockAtEntityViewpoint(mc.level, mc.getCameraEntity(), event.partialTicks)).isLiquid()) return;
        renderer.render(event.partialTicks, rain);
    }
}
