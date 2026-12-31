package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.*;

/** Retain the original object through vanilla dropAllItems, never recreate from a saved copy. */
public final class DeathGuard {
    private static final Map<InventoryPlayer,Long> retained=Collections.synchronizedMap(new WeakHashMap<InventoryPlayer,Long>());
    static boolean conflict;
    // Forge entity data keeps a mask (never a second stack) on a dead player across logout.
    private static net.minecraft.nbt.NBTTagCompound marker(EntityPlayer player){
        try{return (net.minecraft.nbt.NBTTagCompound)player.getClass().getMethod("getEntityData").invoke(player);}
        catch(ReflectiveOperationException|RuntimeException ex){return null;}
    }
    static void init(){
        for(cpw.mods.fml.common.ModContainer mod:Loader.instance().getModList()){
            String name=mod.getModId().toLowerCase(Locale.ROOT);
            if(name.contains("grave")||name.contains("tomb")||name.contains("corpse")||name.equals("tconstructinventory")||name.equals("inventorypets"))conflict=true;
        }
        if(conflict)System.err.println("[NFI] Death inventory integration present. Deferring drops to installed mods.");
    }
    public static ItemStack droppable(ItemStack stack, InventoryPlayer inventory) {
        return skip(Stacks.empty(stack), inventory, stack) ? null : stack;
    }
    private static boolean skip(boolean empty,InventoryPlayer inv,ItemStack s){
        if(empty||Vault.death!=2||conflict||!(inv.field_70458_d instanceof EntityPlayerMP))return empty;
        EntityPlayerMP p=(EntityPlayerMP)inv.field_70458_d;
        if(p.func_110143_aJ()>0||p.field_70170_p.func_82736_K().func_82766_b("keepInventory"))return false;
        ServerLocks f=ServerLocks.state(p.field_71135_a);
        if(f==null)return false;
        for(int i=0;i<PlayerSlots.size(inv);i++)if(f.locked(i)&&inv.func_70301_a(i)==s){
            net.minecraft.nbt.NBTTagCompound mark=marker(p);
            if(mark==null)return false;
            long mask=retained.getOrDefault(inv,0L)|(1L<<i);
            mark.func_74772_a("nfi15Retained",mask);retained.put(inv,mask);return true;
        }
        return false;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void clonePlayer(PlayerEvent.Clone e){
        if(!e.wasDeath||!(e.entityPlayer instanceof EntityPlayerMP))return;
        FavoriteMove.clear(e.original);
        EntityPlayer dst=e.entityPlayer;
        InventoryPlayer old=e.original.field_71071_by, next=dst.field_71071_by;
        Long kept=retained.remove(old);
        net.minecraft.nbt.NBTTagCompound mark=marker(e.original);
        if(mark!=null){
            if(kept==null)kept=mark.func_74763_f("nfi15Retained");
            mark.func_82580_o("nfi15Retained");
        }
        if(kept==null||old==next)return;
        for(int i=0;i<Math.min(PlayerSlots.size(old),PlayerSlots.size(next));i++)if((kept&(1L<<i))!=0){
            ItemStack s=old.func_70301_a(i);
            if(Stacks.empty(s))continue;
            ItemStack there=next.func_70301_a(i);
            old.func_70299_a(i,null);
            if(Stacks.empty(there))next.func_70299_a(i,s);
            else if(there!=s)dst.func_71019_a(s,false);
        }
    }
}
