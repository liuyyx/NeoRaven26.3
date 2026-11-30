package xyz.daikirai.gui.onyx.menu;

import net.minecraft.client.Minecraft;

import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import xyz.daikirai.compat.GuiModList;
import xyz.daikirai.module.ClickGuiModule;
import xyz.daikirai.gui.onyx.material.*;
import xyz.daikirai.gui.onyx.render.*;
import java.util.*;

public final class MainMenu extends xyz.daikirai.compat.NeoRavenScreen implements AnimatedMenu {
    protected static final Minecraft mc = Minecraft.getInstance();
    private UI ui;
    private float scale=1, top;
    private long last;
    private final List<MenuButton> buttons=new ArrayList<MenuButton>();
    @Override public void initGui() { if (ui==null) ui=new UI(); layout(); last=0; }
    private void layout() {
        ClickGuiModule.sync();
        scale=Theme.screenScale(Math.min(width*0.8F/560,height*0.92F/468.4F));
        float logicalHeight=height/scale, logicalWidth=width/scale;
        top=Math.max(logicalHeight/4+56,logicalHeight/2-151+30);
        top=Math.min(top,logicalHeight-322);
        buttons.clear();
        Runnable[] actions={()->mc.gui.setScreen(new SelectWorldScreen(this)),()->mc.gui.setScreen(new JoinMultiplayerScreen(this)),
                ()->mc.gui.setScreen(new AccountsScreen(this)),()->mc.gui.setScreen(new ProxyScreen(this)),
                ()->mc.gui.setScreen(new OptionsScreen(this,mc.options)),()->mc.close()};
        String[] labels={"Singleplayer","Multiplayer","Alt Manager","Proxy","Options","Quit Game"};
        for(int i=0;i<labels.length;i++) buttons.add(new MenuButton(logicalWidth/2-110,top+i*52,220,42,labels[i],null,0,actions[i]));
        buttons.add(new MenuButton(14,logicalHeight-44,64,30,"Mods",null,2,()->mc.gui.setScreen(new GuiModList(this))));
        buttons.add(new MenuButton(86,logicalHeight-44,104,30,"Background",null,2,()->mc.gui.setScreen(new BackgroundScreen(this))));
    }
    @Override public void drawScreen(int mx,int my,float ticks) {
        ClickGuiModule.sync();
        float next=Theme.screenScale(Math.min(width*0.8F/560,height*0.92F/468.4F));
        if(next!=scale) layout();
        long now=System.nanoTime(); float dt=last==0 ? 16 : Math.min(100,(now-last)/1E6F); last=now;
        ui.begin(); MenuBackground.draw(ui,width,height); ui.end();
        if(Theme.frost()) Blur.prepare();
        ui.begin(); ui.push(); ui.scale(scale,0,0);
        Scheme s=Theme.scheme();
        ui.push(); float cx=width/scale/2, cy=Math.min(height/scale/5,top-66);
        ui.translate(cx,cy); ui.scale(5.2F,0,0);
        ui.text(Typeface.HEADLINE,"NeoRaven",0,0,s.onSurface,UI.ALIGN_CENTER); ui.pop();
        for(MenuButton b:buttons) b.draw(ui,s,mx/scale,my/scale,dt);
        // Bottom left next to "Mods": the bottom right corner belongs to the style switcher.
        ui.text(Typeface.CAPTION,"Minecraft " + net.minecraft.SharedConstants.getCurrentVersion().name(),200,height/scale-29,Material.withAlpha(s.onSurface,0.7F),UI.ALIGN_LEFT);
        ui.pop();
        MenuStyleSwitch.draw(ui,false,width,height,mx,my,dt);
        ui.end();
    }
    @Override protected void mouseClicked(int x,int y,int button) {
        if(button!=0) return;
        if(MenuStyleSwitch.click(x,y,width,height)) return;
        for(MenuButton b:buttons) if(b.hit(x/scale,y/scale)) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.parse("gui.button.press")), 1));
            MenuScreen.enterFrom(x,y); b.action.run(); return;
        }
    }
    @Override protected void mouseReleased(int x,int y,int b) { }
    @Override protected void keyTyped(char c,int key) {
        if(MenuStyleSwitch.keyTyped(key)) return;
        if(ClickGuiModule.instance!=null && key!=0 && key==ClickGuiModule.instance.getKeycode())
            ClickGuiModule.instance.enable();
    }
    @Override public void updateScreen() { }
}
