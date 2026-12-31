package mycraft.yuyears.neofavoriteitems.legacy;

import java.lang.reflect.Method;
import cpw.mods.fml.common.Loader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.inventory.Slot;

// The GTNH fork pins only the three main rows. Never remove a pre-existing manual pin.
final class Sorting {
    private Method read, toggle, send, packet;
    private boolean failed;
    private java.lang.reflect.Field window, pins;
    static GuiContainer bag(){
        Minecraft mc=Minecraft.func_71410_x();
        if(!Policy.client.handy || !(mc.field_71462_r instanceof GuiContainer) || mc.field_71439_g==null)return null;
        GuiContainer gui=(GuiContainer)mc.field_71462_r;
        return gui.field_147002_h==mc.field_71439_g.field_71070_bA && BagBridge.container(gui.field_147002_h) ? gui:null;
    }
    boolean bagLocked(int id){
        GuiContainer gui=bag();
        if(gui==null || !available())return false;
        try{
            if(window==null){
                Class<?> client=Class.forName("com.cleanroommc.bogosorter.client.PinnedSlotClient");
                pins=client.getDeclaredField("backpackMask");pins.setAccessible(true);
                window=client.getDeclaredField("backpackWindowId");window.setAccessible(true);
            }
            return window.getInt(null)==gui.field_147002_h.field_75152_c && BagBridge.locked((int[])pins.get(null),id);
        }catch(ReflectiveOperationException | RuntimeException | LinkageError e){return false;}
    }
    boolean available() { return !failed && Loader.isModLoaded("bogosorter"); }
    void change(Favorites state,int index,boolean mirror) {
        long flag = Favorites.mask(index);
        boolean owned = (state.mirrored & flag)!=0;
        boolean bag=index>=BagBridge.FIRST;
        if (!available() || (!bag && (index<9 || index>=36 || (!mirror && !owned)))) return;
        Minecraft mc=Minecraft.func_71410_x();
        if (!(mc.field_71462_r instanceof GuiContainer) || !bag && mc.func_71401_C()==null) return;
        GuiContainer gui=(GuiContainer)mc.field_71462_r;
        try {
            if(read==null) {
                String base="com.cleanroommc.bogosorter.";
                Class<?> client=Class.forName(base+"client.PinnedSlotClient");
                Class<?> accessor=Class.forName(base+"mixins.early.minecraft.SlotAccessor");
                String net=base+"common.network.";
                packet=Class.forName(net+"CPlayerPins").getMethod("toggle",int.class,int.class);
                send=Class.forName(net+"NetworkHandler").getMethod("sendToServer",Class.forName(net+"IPacket"));
                toggle=client.getMethod("toggle",GuiContainer.class,accessor);
                read=client.getDeclaredMethod("isPinned",GuiContainer.class,Slot.class);
                read.setAccessible(true);
            }
            for(Slot slot:PlayerSlots.slots(gui.field_147002_h)) {
                if(bag){
                    if(BagBridge.index(gui.field_147002_h,slot)!=index)continue;
                    Object request=packet.invoke(null,gui.field_147002_h.field_75152_c,slot.field_75222_d);
                    send.invoke(null,request);
                    toggle.invoke(null,gui,slot);
                    return;
                }
                if(slot.field_75224_c!=mc.field_71439_g.field_71071_by || slot.getSlotIndex()!=index) continue;
                boolean before=(Boolean)read.invoke(null,gui,slot);
                boolean after=state.locked(index);
                if(before!=after && (owned || after)) {
                    Object request=packet.invoke(null,gui.field_147002_h.field_75152_c,slot.field_75222_d);
                    send.invoke(null,request);
                    toggle.invoke(null,gui,slot);
                    if(after)state.mirrored|=flag;
                }
                if(!after)state.mirrored&=~flag;
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            failed=true;
            Nfi.LOG.warn("BogoSorter integration disabled. Local slot protection stays active.",e);
        }
    }
}
