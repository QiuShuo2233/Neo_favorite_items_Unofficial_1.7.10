package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.client.Minecraft;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.render.*;
import mycraft.yuyears.neofavoriteitems.render.pipeline.*;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.client.ui.NfiGraphics;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

final class Markers implements AutoCloseable {
    private static final ResourceLocation[] ICONS={icon("heart"),icon("lock"),icon("star"),icon("mark"),icon("brackets"),icon("border")};
    private static ResourceLocation icon(String s){return new ResourceLocation(Nfi.ID,"textures/"+s+".png");}
    private final boolean light=GL11.glIsEnabled(GL11.GL_LIGHTING), depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST), blend=GL11.glIsEnabled(GL11.GL_BLEND),texture=GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
    private final int src=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dst=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),sa=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),da=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
    private int last=-1;
    Markers(){this(0,0);}
    Markers(int left,int top){graphics=new NfiGraphics(left,top);
        GL11.glDisable(GL11.GL_LIGHTING);GL11.glDisable(GL11.GL_DEPTH_TEST);GL11.glEnable(GL11.GL_BLEND);GL11.glEnable(GL11.GL_TEXTURE_2D);
        org.lwjgl.opengl.GL14.glBlendFuncSeparate(770,771,1,0);
    }

    static final OverlayProfileCompiler compiler=new OverlayProfileCompiler();
    static final OverlayDrawEngine engine=new OverlayDrawEngine();
    final NfiGraphics graphics;
    void draw(int x,int y,OverlayMode mode){
        ConfigManager cfg=ConfigManager.getInstance();
        engine.renderOne(graphics,SlotRenderTarget.standard(LogicalSlotIndex.of(0),true,x,y),compiler.resolve(cfg.getConfig().overlay,mode,cfg.getRevision()));
    }
    void preview(int x,int y,boolean locked){draw(x,y,locked?OverlayMode.UNLOCKABLE:OverlayMode.LOCKABLE);}
    void lock(int x,int y,int style,boolean skip){draw(x,y,skip?OverlayMode.BYPASS_LOCKED:OverlayMode.LOCKED);}
    public void close(){
        graphics.endClipping();GL11.glColor4f(1,1,1,1);org.lwjgl.opengl.GL14.glBlendFuncSeparate(src,dst,sa,da);
        if(!blend)GL11.glDisable(GL11.GL_BLEND);if(depth)GL11.glEnable(GL11.GL_DEPTH_TEST);if(light)GL11.glEnable(GL11.GL_LIGHTING);if(!texture)GL11.glDisable(GL11.GL_TEXTURE_2D);
    }
}
