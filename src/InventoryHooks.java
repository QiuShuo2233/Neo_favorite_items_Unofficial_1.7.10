package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import java.util.*;
import static mycraft.yuyears.neofavoriteitems.legacy.Policy.Action.*;

/** Filter choices before vanilla takes ownership. Never manufacture a replacement stack. */
public final class InventoryHooks {
    static Policy policy(InventoryPlayer inv,int i){
        if(inv==null||i<0||i>=PlayerSlots.size(inv))return null;
        EntityPlayer p=inv.field_70458_d;
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).field_71135_a);
            return f!=null&&f.guard()&&f.locked(i)?f.policy:null;
        }
        return p!=null&&p.field_70170_p!=null&&p.field_70170_p.field_72995_K?ClickGuard.local(inv,i):null;
    }
    // Returning EMPTY here only skips this candidate. No inventory mutation,
    // no event cancellation and no change to the remaining ground stack.
    public static ItemStack topOffCandidate(InventoryPlayer inv,int i){
        ItemStack s=inv.func_70301_a(i);
        if(Stacks.empty(s))return s;
        Policy p=policy(inv,i);
        return p!=null&&!p.allow(i,PICK)?null:s;
    }
    static boolean accepts(InventoryPlayer inv,int i,ItemStack in,boolean pickup){
        Policy p=policy(inv,i);
        if(p==null)return true;
        return (!pickup||p.allow(i,PICK))&&p.accepts(i,inv.func_70301_a(i),in,
            p==Policy.client?mycraft.yuyears.neofavoriteitems.ServerConfigAccess.rules():Rules.local());
    }
    static boolean transfer(InventoryPlayer inv,int i,ItemStack in){
        Policy p=policy(inv,i);
        if(p==null)return true;
        boolean remote;
        if(inv.field_70458_d instanceof EntityPlayerMP){
            ServerLocks current=ServerLocks.state(((EntityPlayerMP)inv.field_70458_d).field_71135_a);
            if(current==null || current.policy!=p)return false;
            remote=current.remote;
        }else remote=Nfi.online();
        mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig rules=p==Policy.client
            ? mycraft.yuyears.neofavoriteitems.ServerConfigAccess.rules():Rules.local();
        return !p.denies(i,SHIFT,rules.lockBehavior.preventShiftClick||rules.lockBehavior.preventQuickMove,remote)
            && p.accepts(i,inv.func_70301_a(i),in,rules);
    }
    private static boolean candidate(InventoryPlayer inv,int i,ItemStack in){
        return InventoryOperation.shift(inv)?transfer(inv,i,in):accepts(inv,i,in,true);
    }
    public static int choose(int original,InventoryPlayer inv,ItemStack in,boolean empty){
        if(original<0||in==null||Stacks.empty(in)||candidate(inv,original,in))return original;
        return destination(inv,in,empty);
    }
    private static boolean partial(ItemStack old,ItemStack in,int limit){
        return !Stacks.empty(old)&&old.func_77985_e()&&old.field_77994_a<Math.min(old.func_77976_d(),limit)
            &&Stacks.compatible(old,in);
    }
    private static int destination(InventoryPlayer inv,ItemStack in,boolean empty){
        for(int i=0;i<36;i++){
            ItemStack old=inv.func_70301_a(i);
            if((empty?Stacks.empty(old):partial(old,in,inv.func_70297_j_()))&&candidate(inv,i,in))return i;
        }
        return -1;
    }
    public static boolean collect(Container c,ItemStack in,Slot s,EntityPlayer player){
        if(!c.func_94530_a(in,s))return false;
        int i=ServerLocks.index(player,c,s);
        if(i<0)return true;
        if(player instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)player).field_71135_a);
            return f==null||!f.guard()||!f.protects(i,f.bagLocks(player,c))||
                !f.policy.block(Rules.local(),i,s,ClickType.PICKUP_ALL,0,in,f.remote);
        }
        return !player.field_70170_p.field_72995_K||ClickGuard.collect(i,s,in);
    }
    public static boolean skip(Slot slot,ItemStack in){
        InventoryPlayer inv=PlayerSlots.owner(slot);
        if(inv==null)return slot!=null&&slot.getClass().getName().equals("baubles.common.container.SlotBauble")&&InventoryOperation.lockedAccessory(slot);
        return !transfer(inv,PlayerSlots.resolve(slot,inv),in);
    }
    static boolean protectedSlot(EntityPlayer p,Container c,Slot s){
        if(p instanceof EntityPlayerMP){
            ServerLocks f=ServerLocks.state(((EntityPlayerMP)p).field_71135_a);
            return f!=null&&f.guard()&&f.protects(ServerLocks.index(p,c,s),f.bagLocks(p,c));
        }
        return p!=null&&p.field_70170_p.field_72995_K&&ClickGuard.protectedSlot(s);
    }
    public static boolean blocked(EntityPlayer p,Container c,Object view){
        if(view==null)return true;
        try{
            Slot s;
            if(view instanceof Slot)s=(Slot)view;
            else{
                int id=(Integer)view.getClass().getMethod("getSlotNumber").invoke(view);
                if(id<0||id>=c.field_75151_b.size())return true;
                s=c.func_75139_a(id);
            }
            return s!=null&&protectedSlot(p,c,s);
        }catch(ReflectiveOperationException e){return true;}
    }
    public static List<?> shortcut(List<?> slots,EntityPlayer p,Container c){
        if(slots==null || slots.isEmpty())return slots;
        List<Object> free=new ArrayList<>();
        for(Object s:slots)if(!blocked(p,c,s))free.add(s);
        return free.size()==slots.size()?slots:free;
    }
    public static List<?> insertTargets(List<?> slots,ItemStack incoming){
        return slots==null?Collections.emptyList():destinations(slots,incoming);
    }
    public static List<?> destinations(List<?> slots,ItemStack incoming){
        if(slots==null)return null;
        List<Object> out=null;
        int i=0;
        for(Object o:slots){
            Slot candidate=o instanceof Slot?(Slot)o:null;
            if(candidate==null&&o!=null){
                try{Object real=o.getClass().getMethod("bogo$getRealSlot").invoke(o);
                    if(real instanceof Slot)candidate=(Slot)real;
                }catch(ReflectiveOperationException|LinkageError ignored){}
            }
            if(o==null || candidate!=null&&skip(candidate,incoming)){
                if(out==null)out=new ArrayList<Object>(slots.subList(0,i));
            }else if(out!=null)out.add(o);
            ++i;
        }
        return out==null?slots:out;
    }
    public static List<?> sortable(List<?> list){
        if(list==null)return null;
        ArrayList<Object> out=new ArrayList<>();
        for(Object o:list){
            Object v=o;
            if(!(v instanceof Slot)&&v!=null)try{v=o.getClass().getMethod("bogo$getRealSlot").invoke(o);}catch(Exception ignored){}
            if(v instanceof Slot){
                Slot s=(Slot)v;
                InventoryPlayer inventory=PlayerSlots.owner(s);
                if(inventory!=null){
                    int i=s.getSlotIndex();Policy p=policy(inventory,i);
                    if(p!=null&&!p.allow(i,SORT))continue;
                }
            }
            out.add(o);
        }
        return out.size()==list.size()?list:out;
    }
    public static boolean refill(InventoryPlayer inv,int target,List<Integer> candidates){
        Policy p=policy(inv,target);
        if(p!=null&&!p.allow(target,REFILL))return true;
        for(int k=candidates.size()-1;k>=0;k--){
            int i=candidates.get(k);p=policy(inv,i);
            if(p!=null&&!p.allow(i,REFILL))candidates.remove(k);
        }
        return candidates.isEmpty();
    }
}

