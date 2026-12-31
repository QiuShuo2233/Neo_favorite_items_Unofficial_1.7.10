package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraftforge.event.entity.player.*;
import cpw.mods.fml.common.eventhandler.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

public final class UseGuard {
    public static boolean extract(net.minecraft.inventory.IInventory inventory,ItemStack stack,int index){
        if(!(inventory instanceof InventoryPlayer))return false;
        Policy rules=InventoryHooks.policy((InventoryPlayer)inventory,index);
        return rules!=null && rules.tier>0 && !rules.allow(index,EXTRACT);
    }
    public static boolean blockedArmor(ItemStack stack,EntityPlayer player){
        if(Stacks.empty(stack)||!(stack.func_77973_b() instanceof ItemArmor))return false;
        int kind=((ItemArmor)stack.func_77973_b()).field_77881_a;
        if(kind<0||kind>3||player.field_71069_bz==null||player.field_71069_bz.field_75151_b.size()<9)return false;
        InventoryPlayer inv=player.field_71071_by;
        // Backhand extends the main inventory. Resolve the actual armor slot, not a fixed offset.
        int destination=PlayerSlots.resolve(player.field_71069_bz.func_75139_a(5+kind),inv);
        Policy p=InventoryHooks.policy(inv,destination);
        return p!=null&&Stacks.empty(inv.func_70301_a(destination))&&
            !p.accepts(destination,null,stack,p==Policy.client?mycraft.yuyears.neofavoriteitems.ServerConfigAccess.rules():Rules.local());
    }
    private static boolean denied(EntityPlayer player, Policy.Action action) {
        InventoryPlayer inventory = player.field_71071_by;
        int index = inventory.field_70461_c;
        Policy policy = InventoryHooks.policy(inventory, index);
        return policy != null && !policy.allow(index, action);
    }
    @SubscribeEvent public void attack(AttackEntityEvent event) {
        if (denied(event.entityPlayer, ATTACK)) event.setCanceled(true);
    }
    @SubscribeEvent public void interact(PlayerInteractEvent event) {
        EntityPlayer player = event.entityPlayer;
        if (event.action == PlayerInteractEvent.Action.LEFT_CLICK_BLOCK) {
            if (denied(player, BREAK)) event.setCanceled(true);
            return;
        }
        ItemStack stack = player.func_71045_bC();
        if (Stacks.empty(stack)) return;
        if(event.action==PlayerInteractEvent.Action.RIGHT_CLICK_AIR&&blockedArmor(stack,player)){
            event.useItem=Event.Result.DENY;event.setCanceled(true);return;
        }
        EnumAction action = stack.func_77975_n();
        boolean drink = action == EnumAction.drink;
        Policy.Action rule = action == EnumAction.eat || drink ? FOOD :
            stack.func_77973_b() instanceof ItemBlock ? PLACE : USE;
        if (denied(player, rule) || (drink || stack.func_77973_b() instanceof ItemBucket) && denied(player, CONVERT)) {
            event.useItem = Event.Result.DENY;
            if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR) event.setCanceled(true);
        }
    }
    @SubscribeEvent public void consume(PlayerUseItemEvent.Start event) {
        EnumAction action = event.item.func_77975_n();
        if ((action == EnumAction.drink || action == EnumAction.eat) && denied(event.entityPlayer, FOOD)
                || action == EnumAction.drink && denied(event.entityPlayer, CONVERT)) event.setCanceled(true);
    }
}
