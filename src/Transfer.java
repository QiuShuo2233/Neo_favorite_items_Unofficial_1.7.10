package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
final class Transfer {
    private static final boolean MERGE=hasMerge();
    static boolean aePlayer(Slot s){
        if(s==null)return false;
        String name=s.getClass().getName();
        return name.equals("appeng.container.slot.SlotPlayerInv")||name.equals("appeng.container.slot.SlotPlayerHotBar");
    }
    static boolean hasMerge(){
        try {
            Container.class.getDeclaredField("nfi15$merge");
            return true;
        } catch (NoSuchFieldException absent) {
            try {
                Class.forName("cofh.lib.util.helpers.InventoryHelper", false, Transfer.class.getClassLoader())
                    .getDeclaredField("nfi$filtered");
                return true;
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                return false;
            }
        }
    }
    private static boolean forwards(Class<?> type,String field){
        try{return type.getDeclaredField(field).isSynthetic();}
        catch(NoSuchFieldException absent){return false;}
    }
    static boolean collectable(Container c){
        return MERGE&&COLLECT.get(c.getClass());
    }
    private static final ClassValue<Boolean> COLLECT=new ClassValue<Boolean>(){
        protected Boolean computeValue(Class<?> type){
            try{
                Class<?> owner=type.getMethod("func_75144_a",int.class,int.class,int.class,net.minecraft.entity.player.EntityPlayer.class).getDeclaringClass();
                while(forwards(owner,"nfi$forwardClick"))
                    owner=owner.getSuperclass().getMethod("func_75144_a",int.class,int.class,int.class,net.minecraft.entity.player.EntityPlayer.class).getDeclaringClass();
                return owner==Container.class||owner.getName().equals("appeng.container.AEBaseContainer")||
                    owner.getName().equals("com.cleanroommc.modularui.screen.ModularContainer")||
                    owner.getName().equals("com.gtnewhorizons.modularui.common.internal.wrapper.ModularUIContainer");
            }catch(ReflectiveOperationException|LinkageError e){return false;}
        }
    };
    static boolean baubleRoute(Container c,int target){
        return target>=96&&target<118&&c.getClass().getName().equals("baubles.common.container.ContainerPlayerExpanded")&&ROUTED.get(c.getClass());
    }
    private static final ClassValue<Boolean> ROUTED=new ClassValue<Boolean>() {
        protected Boolean computeValue(Class<?> type){
            try{
                Class<?> source=type.getMethod("func_82846_b",net.minecraft.entity.player.EntityPlayer.class,int.class).getDeclaringClass();
                while(forwards(source,"nfi$forwardShift"))
                    source=source.getSuperclass().getMethod("func_82846_b",net.minecraft.entity.player.EntityPlayer.class,int.class).getDeclaringClass();
                if(source.getName().equals("com.cleanroommc.modularui.screen.ModularContainer") ||
                    source.getName().equals("com.gtnewhorizons.modularui.common.internal.wrapper.ModularUIContainer")){
                    source.getDeclaredField("nfi$destinations");return true;
                }
                while(forwards(source,"nfi$forwardShift"))
                    source=source.getSuperclass().getMethod("func_82846_b",net.minecraft.entity.player.EntityPlayer.class,int.class).getDeclaringClass();
                if(source.getName().equals("appeng.container.AEBaseContainer")){
                    source.getDeclaredField("nfi$aeDestinations");return true;
                }
                if(source!=ContainerPlayer.class && source!=ContainerChest.class && source!=ContainerHopper.class &&
                    source!=ContainerDispenser.class && source!=ContainerFurnace.class && source!=ContainerWorkbench.class &&
                    source!=ContainerBrewingStand.class)source.getDeclaredField("nfi$standardTransfer");
                for(Class<?> k=type;k!=null && k!=Container.class;k=k.getSuperclass()){
                    try{k.getDeclaredMethod("func_75135_a",ItemStack.class,int.class,int.class,boolean.class);}
                    catch(NoSuchMethodException inherited){continue;}
                    if(forwards(k,"nfi$forwardMerge"))continue;
                    if(k.getName().equals("ganymedes01.etfuturum.inventory.ContainerChestGeneric"))return MERGE;
                    k.getDeclaredField("nfi$customMerge");return true;
                }
                return MERGE;
            }catch(ReflectiveOperationException|LinkageError e){return false;}
        }
    };
    static boolean filtered(Container c,Slot slot,Policy p){
        return ROUTED.get(c.getClass()) && (PlayerSlots.owner(slot)!=null ||
            slot.getClass().getName().equals("baubles.common.container.SlotBauble")&&baubleRoute(c,96));
    }
    static boolean hits(Container c,int src,int target,Slot dst,ItemStack stack,ClickType type){
            if(Stacks.empty(stack))return false;
            if(type==ClickType.QUICK_MOVE){
                if(!dst.func_75214_a(stack))return false;
                // Galacticraft quick-equips compatible gear into empty slots only.
                if(PlayerSlots.gearBit(target)!=0)
                    return src>=0 && src<36 && !Stacks.empty(stack) && !dst.func_75216_d() && dst.func_75214_a(stack);
                if(c instanceof ContainerPlayer){
                    // Vanilla shifts between the hotbar and the main rows, or equips armor.
                    if(src>=0 && src<36 && target<36 && (src<9)==(target<9))return false;
                    if(target>=36 && !dst.func_75214_a(stack))return false;
                }else{
                    if(src>=0 && (src<41)==(target<41))return false;
                    if(target>=36 && target<41)return false;
                }
            }
            ItemStack there=dst.func_75211_c();
            if(Stacks.empty(there)){
                if(type==ClickType.QUICK_MOVE)return true;
            }else if((Stacks.empty(stack) || Stacks.compatible(there,stack)) &&
                (type==ClickType.PICKUP_ALL || there.field_77994_a<Math.min(there.func_77976_d(),dst.func_75219_a())))return true;
        return false;
    }
}
