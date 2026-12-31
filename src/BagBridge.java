package mycraft.yuyears.neofavoriteitems.legacy;

import cpw.mods.fml.common.Loader;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import java.lang.reflect.Method;

/** GTNH BogoSorter already owns persistent pins on each physical backpack.
 * Query that owner instead of assigning an identity to a copy of the ItemStack. */
public final class BagBridge {
    static final int FIRST=128;
    private static volatile boolean unavailable;
    private static Method index,mask;
    private static synchronized boolean init(){
        if(unavailable)return false;
        if(index!=null)return true;
        try {
            Class<?> pins=Class.forName("com.cleanroommc.bogosorter.common.PinnedSlots");
            Class<?> slot=Class.forName("com.cleanroommc.bogosorter.mixins.early.minecraft.SlotAccessor");
            mask=pins.getMethod("getBackpackMask",EntityPlayer.class,Container.class);
            index=pins.getMethod("getBackpackSlotIndex",Container.class,slot);
            return true;
        }catch(ReflectiveOperationException | LinkageError e){unavailable=true;return false;}
    }
    public static boolean enabled(){
        return Loader.isModLoaded("bogosorter") && (Loader.isModLoaded("Backpack") ||
            Loader.isModLoaded("adventurebackpack")) && init();
    }
    static boolean container(Container c){
        if(c==null || unavailable)return false;
        String type=c.getClass().getName();
        return type.startsWith("de.eydamos.backpack.inventory.container.") ||
               type.equals("com.darkona.adventurebackpack.inventory.ContainerBackpack");
    }
    static int index(Container c,Slot slot){
        if(slot==null || !container(c) || !init())return -1;
        try {
            int id=(Integer)index.invoke(null,c,slot);
            return id>=0 && id<c.field_75151_b.size()?FIRST+id:-1;
        } catch(ReflectiveOperationException | RuntimeException | LinkageError e){return -1;}
    }
    static int[] pins(EntityPlayer player,Container c){
        if(!container(c)||!init())return null;
        try {return (int[])mask.invoke(null,player,c);}
        catch(ReflectiveOperationException | RuntimeException | LinkageError e){return null;}
    }
    static boolean locked(int[] pins,int id){
        int slot=id-FIRST;
        return pins!=null && slot>=0 && (slot>>>5)<pins.length && (pins[slot>>>5]&(1<<(slot&31)))!=0;
    }
}
