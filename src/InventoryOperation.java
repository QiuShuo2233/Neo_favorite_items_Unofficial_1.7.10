package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;

/** Keep the initiating operation across nested container and inventory calls. */
public final class InventoryOperation {
    private static final ThreadLocal<InventoryOperation> CURRENT=new ThreadLocal<>();
    private final InventoryPlayer inventory;
    private final ClickType type;

    private final int source,partner;
    private InventoryOperation(EntityPlayer player,Container menu,int id,int button,ClickType type){
        this.inventory=player.field_71071_by;
        this.type=type;
        this.source=id<0||id>=menu.field_75151_b.size()?-1:PlayerSlots.resolve(menu.func_75139_a(id),inventory);
        this.partner=type==ClickType.SWAP&&button>=0&&button<9?button:-1;
    }

    public static ItemStack click(Container menu,int id,int button,int mode,EntityPlayer player){
        InventoryOperation previous=CURRENT.get();
        ClickType type=ClickType.forMode(mode);
        FavoriteMove move=previous==null?FavoriteMove.before(player,type):null;
        CURRENT.set(new InventoryOperation(player,menu,id,button,type));
        ItemStack result;
        try{
            if(type==ClickType.SWAP&&exchange(menu,id,button,player))result=null;
            else result=menu.func_75144_a(id,button,mode,player);
        }finally{
            if(previous==null)CURRENT.remove();else CURRENT.set(previous);
        }
        if(move!=null)move.after(player);
        return result;
    }

    // Vanilla ejects an occupied hotbar stack into a third slot for external inventories.
    // Only exchange a real storage slot, never virtual slots or crafting results.
    private static boolean exchange(Container menu,int id,int key,EntityPlayer player){
        if(key<0||key>=9||id<0||id>=menu.field_75151_b.size())return false;
        InventoryPlayer inv=player.field_71071_by;
        if(!Stacks.empty(inv.func_70445_o())||InventoryHooks.policy(inv,key)==null)return false;
        if(!(player instanceof EntityPlayerMP)&&!Batch.paired())return false;
        Slot slot=menu.func_75139_a(id);
        if(slot==null||slot.field_75224_c==inv||slot.getClass()!=Slot.class)return false;
        ItemStack old=inv.func_70301_a(key),next=slot.func_75211_c();
        if(Stacks.empty(old)||Stacks.empty(next)||!slot.func_82869_a(player)||!slot.func_75214_a(old)||
            old.field_77994_a>Math.min(slot.func_75219_a(),old.func_77976_d())||
            next.field_77994_a>Math.min(inv.func_70297_j_(),next.func_77976_d()))return false;
        slot.func_75215_d(old);
        inv.func_70299_a(key,next);
        slot.func_82870_a(player,next);
        return true;
    }

    static boolean lockedAccessory(Slot slot){
        InventoryOperation op=CURRENT.get();
        if(op==null||op.type!=ClickType.QUICK_MOVE)return false;
        EntityPlayer p=op.inventory.field_70458_d;
        return InventoryHooks.protectedSlot(p,p.field_71070_bA,slot);
    }

    static boolean shift(InventoryPlayer inv){
        InventoryOperation op=CURRENT.get();
        return op!=null&&op.inventory==inv&&op.type==ClickType.QUICK_MOVE;
    }

    // Only the endpoints already authorized by the surrounding click inherit permission.
    private static boolean authorized(InventoryPlayer inv,int index,Policy rule){
        InventoryOperation op=CURRENT.get();
        if(op==null||op.inventory!=inv)return false;
        if(op.type==ClickType.PICKUP_ALL)return rule.allow(index,Policy.Action.DOUBLE);
        if(op.type==ClickType.QUICK_CRAFT)return rule.allow(index,Policy.Action.DRAG);
        return op.source==index||op.partner==index;
    }

    public static boolean denyTake(IInventory owner,int index){
        if(!(owner instanceof InventoryPlayer))return false;
        InventoryPlayer inv=(InventoryPlayer)owner;
        Policy p=InventoryHooks.policy(inv,index);
        if(p==null||authorized(inv,index,p))return false;
        if(shift(inv))return !p.allow(index,Policy.Action.SHIFT);
        return p.tier>0&&!p.allow(index,Policy.Action.EXTRACT);
    }
    // The adapter calls back into InventoryPlayer after selecting a candidate.
    // Carry only that exact recipe source through the second permission check.
    private static final ThreadLocal<RecipeTake> RECIPE=new ThreadLocal<>();
    private static final class RecipeTake {
        final IInventory owner;
        final int index;
        RecipeTake(IInventory owner,int index){this.owner=owner;this.index=index;}
    }
    public static ItemStack aeRemove(IInventory view,int slot,int amount,Object adapter){
        if(!recipes.containsKey(adapter))return view.func_70298_a(slot,amount);
        IInventory owner=view;
        int index=slot;
        if(view instanceof View){
            View mapped=(View)view;
            if(mapped.nfiMainFirst())index=(slot+9)%36;
            owner=mapped.nfiOwner();
        }
        if(!(owner instanceof InventoryPlayer))return view.func_70298_a(slot,amount);
        Policy p=InventoryHooks.policy((InventoryPlayer)owner,index);
        if(p!=null&&!p.allow(index,Policy.Action.CRAFT))return null;
        RecipeTake previous=RECIPE.get();
        RECIPE.set(new RecipeTake(owner,index));
        try{return view.func_70298_a(slot,amount);}
        finally{if(previous==null)RECIPE.remove();else RECIPE.set(previous);}
    }
    public static boolean denyRawTake(InventoryPlayer inv,int index){
        RecipeTake source=RECIPE.get();
        if(source!=null&&source.owner==inv&&source.index==index)return false;
        // Vanilla also consumes the held item through this method. Held actions
        // have their own drop/use guards. External wrappers still check every index.
        if(!(inv.field_70458_d instanceof EntityPlayerMP)||!inv.field_70458_d.func_70089_S()||
            index==inv.field_70461_c||index==PlayerSlots.offhand(inv))return false;
        return denyTake(inv,index);
    }
    public static boolean denyPut(IInventory owner,int index,ItemStack incoming){
        if(!(owner instanceof InventoryPlayer)||Stacks.empty(incoming))return false;
        InventoryPlayer inv=(InventoryPlayer)owner;
        Policy p=InventoryHooks.policy(inv,index);
        return p!=null&&!authorized(inv,index,p)&&!InventoryHooks.transfer(inv,index,incoming);
    }
    public static boolean denyWrite(IInventory owner,int index,ItemStack next){
        if(!(owner instanceof InventoryPlayer))return false;
        InventoryPlayer inv=(InventoryPlayer)owner;
        // Never block a server inventory update applied to a client wrapper.
        if(!(inv.field_70458_d instanceof EntityPlayerMP)||InventoryHooks.policy(inv,index)==null)return false;
        ItemStack old=inv.func_70301_a(index);
        if(old==next||ItemStack.func_77989_b(old,next))return false;
        boolean same=Stacks.compatible(old,next);
        boolean removing=!Stacks.empty(old)&&(!same||next.field_77994_a<old.field_77994_a);
        boolean adding=!Stacks.empty(next)&&(!same||next.field_77994_a>old.field_77994_a);
        return removing&&denyTake(inv,index)||adding&&denyPut(inv,index,next);
    }

    public interface View {
        IInventory nfiOwner();
        boolean nfiMainFirst();
    }
    // AE creates a fresh adapter per recipe request. Ordinary transfers stay independent.
    private static final java.util.Map<Object,Boolean> recipes=new com.google.common.collect.MapMaker().weakKeys().makeMap();
    public static void recipeView(Object adapter){
        if(adapter!=null)recipes.put(adapter,Boolean.TRUE);
    }
    public static boolean recipeSource(net.minecraft.inventory.Slot slot,net.minecraft.entity.player.EntityPlayer player){
        if(!slot.func_82869_a(player))return false;
        InventoryPlayer inv=PlayerSlots.owner(slot);
        if(inv==null||inv!=player.field_71071_by)return true;
        int index=PlayerSlots.resolve(slot,inv);
        Policy p=InventoryHooks.policy(inv,index);
        return p==null||p.allow(index,Policy.Action.CRAFT);
    }
    public static boolean aeTake(IInventory view,int index,Object adapter){
        if(view instanceof View){
            View mapped=(View)view;
            if(mapped.nfiMainFirst())index=(index+9)%36;
            view=mapped.nfiOwner();
        }
        if(view instanceof InventoryPlayer&&recipes.containsKey(adapter)){
            Policy p=InventoryHooks.policy((InventoryPlayer)view,index);
            return p!=null&&!p.allow(index,Policy.Action.CRAFT);
        }
        return denyTake(view,index);
    }

    // AE uses the same validity query for simulation and insertion. The optional
    // main-first wrapper reorders 9..35,0..8 without changing the player's indices.
    public static boolean aeValid(boolean valid,IInventory owner,boolean mainFirst,int slot,ItemStack in){
        if(!valid || !(owner instanceof InventoryPlayer) || slot<0 || slot>=36)return valid;
        int index=mainFirst?(slot+9)%36:slot;
        return InventoryHooks.transfer((InventoryPlayer)owner,index,in);
    }
}
