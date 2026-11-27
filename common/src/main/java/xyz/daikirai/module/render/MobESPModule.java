package xyz.daikirai.module.render;

import xyz.daikirai.client.Chat;
import xyz.daikirai.module.Category;
import xyz.daikirai.module.Module;
import xyz.daikirai.module.setting.ButtonSetting;
import xyz.daikirai.util.Render3D;
import xyz.daikirai.util.RenderUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.animal.wolf.Wolf;
import xyz.daikirai.compat.RenderWorldLastEvent;
import xyz.daikirai.compat.SubscribeEvent;

import java.awt.Color;

public class MobESPModule extends Module {
    private ButtonSetting renderSelf;
    public static ButtonSetting healthBar, outline, shaded, blaze, creeper, enderman, ghast, ironGolem, silverfish, skeleton, slime, spider, witch, wolf, zombie, zombiePigman;

    public MobESPModule(int key) {
        super("MobESP", Category.render, key);
    }

    public void link() {
        renderSelf = (ButtonSetting) xyz.daikirai.module.ModuleManager.setting(this, "Render self");
        ButtonSetting[] s = new ButtonSetting[16];
        for (int i = 0; i < s.length; ++i) {
            s[i] = (ButtonSetting) this.settings.get(i);
        }
        healthBar = s[0];
        outline = s[1];
        shaded = s[2];
        blaze = s[3];
        creeper = s[4];
        enderman = s[5];
        ghast = s[6];
        ironGolem = s[7];
        silverfish = s[8];
        skeleton = s[9];
        slime = s[10];
        spider = s[11];
        witch = s[12];
        wolf = s[13];
        zombie = s[14];
        zombiePigman = s[15];
    }

    private void render(Entity entity, int n, float f) {
        if (healthBar.isToggled()) {
            Render3D.entityBox(entity, 4, n, f);
        }
        if (outline.isToggled()) {
            Render3D.entityBox(entity, 1, n, f);
        }
        if (shaded.isToggled()) {
            Render3D.shadedBox((LivingEntity) entity, RenderUtils.withAlpha(n, 90), f);
        }
    }

    @SubscribeEvent
    public void onRenderWorld(RenderWorldLastEvent e) {
        if (!Chat.inWorld()) {
            return;
        }
        if (Render3D.showSelf(renderSelf)) render(mc.player, -1, e.partialTicks);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity) || entity == mc.player || ((LivingEntity) entity).deathTime != 0) continue;
            this.renderMob(entity, e.partialTicks);
        }
    }

    private void renderMob(Entity entity, float f) {
        if (entity instanceof Blaze) {
            if (blaze.isToggled()) this.render(entity, Color.orange.getRGB(), f);
        } else if (entity instanceof Creeper) {
            if (creeper.isToggled()) this.render(entity, Color.green.getRGB(), f);
        } else if (entity instanceof Enderman) {
            if (enderman.isToggled()) this.render(entity, Color.black.getRGB(), f);
        } else if (entity instanceof Ghast) {
            if (ghast.isToggled()) this.render(entity, -1, f);
        } else if (entity instanceof IronGolem) {
            if (ironGolem.isToggled()) this.render(entity, -1, f);
        } else if (entity instanceof Silverfish) {
            if (silverfish.isToggled()) this.render(entity, Color.gray.getRGB(), f);
        } else if (entity instanceof Skeleton) {
            if (skeleton.isToggled()) this.render(entity, -1, f);
        } else if (entity instanceof Slime) {
            if (slime.isToggled()) this.render(entity, Color.green.getRGB(), f);
        } else if (entity instanceof Spider) {
            if (spider.isToggled()) this.render(entity, Color.black.getRGB(), f);
        } else if (entity instanceof Witch) {
            if (witch.isToggled()) this.render(entity, Color.magenta.getRGB(), f);
        } else if (entity instanceof Wolf) {
            if (wolf.isToggled()) this.render(entity, -1, f);
        } else if (entity instanceof ZombifiedPiglin) {
            if (zombiePigman.isToggled()) this.render(entity, Color.pink.getRGB(), f);
        } else if (entity instanceof Zombie) {
            if (zombie.isToggled()) this.render(entity, Color.blue.getRGB(), f);
        }
    }
}
