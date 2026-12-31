package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.ByteBuf;
import java.util.*;
import net.minecraft.network.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.*;
import net.minecraft.network.play.server.*;
import cpw.mods.fml.common.network.simpleimpl.*;

// Session data is assigned to the sending connection only, never a client-provided player ID.
public final class ServerLocks implements IMessage {
    private static final Map<NetHandlerPlayServer,ServerLocks> states=Collections.synchronizedMap(new WeakHashMap<>());
    long bits; int gear; Policy policy=new Policy(); boolean remote;
    int flags;
    long revision,repairFor=-1;
    static void repair(NetHandlerPlayServer h,ServerLocks prev,long request){
        // Reply with the authoritative baseline, even if the requester is several revisions ahead.
        ServerLocks result=new ServerLocks();
        if(prev!=null){
            result.revision=prev.revision;result.bits=prev.bits;result.gear=prev.gear;
            result.flags=prev.flags;result.policy.from(prev.policy);
        }
        result.repairFor=request;
        Entry.network.sendTo(result,h.field_147369_b);
    }
    
    static void accept(NetHandlerPlayServer h,ServerLocks data){
        if(h.field_147369_b.field_71135_a!=h||!h.func_147362_b().func_150724_d())return;
        data.repairFor=-1;
        long requested=data.bits;
        ServerLocks prev=state(h);
        data.remote=!h.func_147362_b().func_150731_c();
        java.nio.file.Path file=Vault.server(h);
        if(prev==null){
            if(!Vault.persistent)Vault.clientOnly(h);
            ServerLocks saved=Vault.read(file);
            if(saved!=null){
                data.policy=saved.policy;data.bits=saved.bits;data.gear=saved.gear;data.flags=3;
                data.revision=System.currentTimeMillis();
                states.put(h,data);Entry.network.sendTo(data,h.field_147369_b);return;
            }
        }else if(data.revision!=prev.revision+1){
            Audit.log("同步版本冲突 · 重新下发",true);repair(h,prev,data.revision);return;
        }
        
        {
            // Validate only changed entries; a player may always unlock their own slot.
            for(long changed=(data.bits&~(prev==null?0L:prev.bits))&((1L<<PlayerSlots.size(h.field_147369_b.field_71071_by))-1);changed!=0;changed&=changed-1){
                int i=Long.numberOfTrailingZeros(changed);
                if((Rules.local().general.autoUnlockEmptySlots||!Rules.local().general.lockEmptySlots)
                    &&Stacks.empty(h.field_147369_b.field_71071_by.func_70301_a(i)))data.bits&=~(1L<<i);
            }
        }
        states.put(h,data);
        if(data.bits!=requested)Entry.network.sendTo(data,h.field_147369_b);
        if(prev==null||prev.bits!=data.bits||prev.gear!=data.gear||!prev.policy.same(data.policy))Vault.write(file,data.bits,data.policy,data.gear);
    }
    public static final class Client implements IMessageHandler<ServerLocks,IMessage>{
        public IMessage onMessage(ServerLocks m,MessageContext ctx){Nfi.restore(m,ctx);return null;}
    }
    public ServerLocks(){}
    ServerLocks(long b,int options){bits=b;flags=options;}
    public void toBytes(ByteBuf b){
        b.writeLong(bits).writeByte(flags).writeLong(revision);
        policy.write(b);b.writeShort(gear);
        if(repairFor>=0)b.writeLong(repairFor);
    }
    public void fromBytes(ByteBuf b){
        if(b.readableBytes()>4096)throw new IllegalArgumentException("size");
        bits=b.readLong()&Long.MAX_VALUE;
        flags=b.readUnsignedByte()&3;
        revision=b.readLong();
        policy.read(b);
        if(b.readableBytes()==2||b.readableBytes()==10){
            gear=b.readUnsignedShort()&PlayerSlots.GEAR_MASK;
            if(b.readableBytes()==8)repairFor=b.readLong();
        }
        if(b.isReadable())throw new IllegalArgumentException("trailing");
    }
    public static final class Receive implements IMessageHandler<ServerLocks,IMessage>{
        public IMessage onMessage(ServerLocks data,MessageContext ctx){
            NetHandlerPlayServer h=ctx.getServerHandler();
            Entry.schedule(()->{
                accept(h,data);
            });
            return null;
        }
    }
    static ServerLocks state(NetHandlerPlayServer h){return states.get(h);}
    boolean locked(int i){return (bits&PlayerSlots.bit(i))!=0 || (gear&PlayerSlots.gearBit(i))!=0;}
    boolean guard(){return flags!=0||!Rules.local().lockBehavior.allowBypassWithKey;}
    
    private static Slot get(Container c,int id){return id>=0 && id<c.field_75151_b.size()?c.func_75139_a(id):null;}
    int[] bagLocks(EntityPlayer p,Container c){
        return policy.handy ? BagBridge.pins(p,c) : null;
    }
    static int index(EntityPlayer p,Container c,Slot s){
        if(s==null)return -1;
        int i=s.getSlotIndex();
        if(i<0)return -1;
        int resolved=PlayerSlots.resolve(s,p.field_71071_by);
        return resolved>=0 ? resolved : BagBridge.index(c,s);
    }
    boolean protects(int i,int[] mask){return locked(i) || BagBridge.locked(mask,i);}
    private boolean blocked(EntityPlayerMP p,Container c,Slot s,int button,ClickType type){
        if(!guard())return false;
        int[] mask=bagLocks(p,c);
        int src=index(p,c,s);
        if(type==ClickType.PICKUP_ALL&&Transfer.collectable(c))return false;
        if(protects(src,mask)&&src>=PlayerSlots.GEAR)return true;
        if(protects(src,mask)&&policy.block(Rules.local(),src,s,type,button,p.field_71071_by.func_70445_o(),remote))return true;
        if(!guard())return false;
        if(type==ClickType.SWAP && button>=0 && button<9 && locked(button)&&policy.block(Rules.local(),button,null,type,button,null,remote))return true;
        if(type!=ClickType.PICKUP_ALL && type!=ClickType.QUICK_MOVE)return false;
        ItemStack stack=type==ClickType.PICKUP_ALL?p.field_71071_by.func_70445_o():
            s==null?null:s.func_75211_c();
        for(Slot dst:PlayerSlots.slots(c)){
            int target=index(p,c,dst);
            if(!protects(target,mask))continue;
            if(type==ClickType.PICKUP_ALL&&!policy.block(Rules.local(),target,dst,type,button,stack,remote))continue;
            if(type==ClickType.QUICK_MOVE&&Transfer.filtered(c,dst,policy))continue;
            if(type==ClickType.QUICK_MOVE&&policy.allow(target,Policy.Action.SHIFT)&&policy.accepts(target,dst.func_75211_c(),stack,Rules.local()))continue;
            if(Transfer.hits(c,src,target,dst,stack,type))return true;
        }
        return false;
    }
    private static final Set<NetHandlerPlayServer> corrections=Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<NetHandlerPlayServer,Boolean>());
    static boolean correct(EntityPlayerMP p){
        corrections.add(p.field_71135_a);
        return true;
    }
    static void flushCorrections(){
        for(NetHandlerPlayServer h:corrections){
            if(!corrections.remove(h))continue;
            EntityPlayerMP p=h.field_147369_b;
            ServerLocks state=state(h);
            if(state==null||p.field_71135_a!=h||!h.func_147362_b().func_150724_d())continue;
            p.func_71120_a(p.field_71070_bA);
            if(p.field_71070_bA!=p.field_71069_bz)p.func_71120_a(p.field_71069_bz);
            Entry.network.sendTo(state,p);
        }
    }
    static void disconnect(NetHandlerPlayServer h){if(h==null)return;corrections.remove(h);states.remove(h);}
    static void stop(){corrections.clear();states.clear();}
    private static boolean refresh(EntityPlayerMP p){
        p.func_71120_a(p.field_71070_bA);
        return true;
    }
    public static boolean invalidNEI(EntityPlayerMP player,int slot,boolean window){
        if(slot==-999)return false;
        Container c=player.field_71070_bA;
        if(slot>=0&&slot<(window?c.field_75151_b.size():player.field_71071_by.func_70302_i_()))return false;
        player.func_71120_a(c);
        return true;
    }
    public static boolean packet(NetHandlerPlayServer h,Object packet){
        ServerLocks f=state(h);
        if(f==null || !f.guard() || f.bits==0 && f.gear==0 && (!f.policy.handy || !BagBridge.container(h.field_147369_b.field_71070_bA)))return false;
        EntityPlayerMP p=h.field_147369_b;
        if(p.field_71135_a!=h)return false;
        if(packet instanceof C10PacketCreativeInventoryAction){
            if(CreativePick.approved(packet))return false;
            int id=((C10PacketCreativeInventoryAction)packet).func_149627_c();
            Slot s=get(p.field_71069_bz,id);
            if(Rules.local().lockBehavior.preventClick && f.guard() && f.locked(index(p,p.field_71069_bz,s))){
                h.func_147359_a(new S2FPacketSetSlot(0,id,s.func_75211_c()));
                return true;
            }
        }else if(packet instanceof C0EPacketClickWindow){
            C0EPacketClickWindow w=(C0EPacketClickWindow)packet;
            Container c=p.field_71070_bA;
            if(w.func_149548_c()==c.field_75152_c && f.blocked(p,c,get(c,w.func_149544_d()),w.func_149543_e(),ClickType.forMode(w.func_149542_h()))){
                Audit.log("拒绝 "+ClickType.forMode(w.func_149542_h())+" #"+w.func_149544_d()+" "+c.getClass().getName(),false);h.func_147359_a(new S32PacketConfirmTransaction(c.field_75152_c,w.func_149547_f(),false));
                return correct(p);
            }
            // Creative routes protected actions without prediction. Vanilla suppresses
            // the initiating player's slot deltas on a successful C0E transaction.
            if(c==p.field_71069_bz && w.func_149548_c()==0 && p.field_71075_bZ.field_75098_d &&
               (w.func_149542_h()==2 || w.func_149542_h()==4))correct(p);
        } else if (packet instanceof C07PacketPlayerDigging) {
            int action = ((C07PacketPlayerDigging)packet).func_149506_g();
            int held = p.field_71071_by.field_70461_c;
            if ((action == 3 || action == 4) && f.locked(held) &&
                f.policy.denies(held, action == 3 ? Policy.Action.THROW : Policy.Action.DROP,
                    Rules.local().lockBehavior.preventDrop, f.remote)) return correct(p);
        }
        return false;
    }
    public static boolean blockHotbar(NetHandlerPlayServer h,int first,int second){
        ServerLocks f=state(h);
        if(f==null||!f.guard())return false;
        boolean enforce=Rules.local().lockBehavior.preventSwap;
        return (f.locked(first)&&f.policy.denies(first,Policy.Action.SWAP,enforce,f.remote))
            || (f.locked(second)&&f.policy.denies(second,Policy.Action.SWAP,enforce,f.remote));
    }
    public static boolean swapOffhand(EntityPlayerMP player) {
        ServerLocks locks = state(player.field_71135_a);
        if (locks == null || !locks.guard()) return false;
        InventoryPlayer inventory = player.field_71071_by;
        int offhand = PlayerSlots.offhand(inventory);
        int main = inventory.field_70461_c;
        boolean mandatory = Rules.local().lockBehavior.preventSwap;
        return offhand >= 0 && ((locks.locked(main) &&
            locks.policy.denies(main, Policy.Action.OFF, mandatory, locks.remote)) ||
            (locks.locked(offhand) && locks.policy.denies(offhand, Policy.Action.OFF, mandatory, locks.remote)));
    }

    // Bogo may consume the key before AE sees MOVE_REGION. Route it through
    // the same AE player group, never through ME virtual or crafting slots.
    public static boolean aeShortcut(EntityPlayer player,Container c,Object view,boolean same){
        if(!(player instanceof EntityPlayerMP)||!(view instanceof Slot)||!Transfer.aePlayer((Slot)view))return false;
        EntityPlayerMP p=(EntityPlayerMP)player;
        ServerLocks f=state(p.field_71135_a);
        Slot s=(Slot)view;
        if(f==null||!f.guard()||p.field_71070_bA!=c||get(c,s.field_75222_d)!=s)return false;
        try{c.getClass().getField("nfi151$region");}
        catch(ReflectiveOperationException absent){return false;}
        return aeGroup(c,p,f,s,same,true);
    }
    public static boolean ae(Container c,EntityPlayerMP p,Object action,int id){
        ServerLocks f=state(p.field_71135_a);
        if(f==null || !f.guard() || f.bits==0 || p.field_71070_bA!=c)return false;
        Slot s=get(c,id);
        if(s==null)return false;
        if(action instanceof Enum && ((Enum<?>)action).name().equals("MOVE_REGION")&&Transfer.aePlayer(s)){
            return aeGroup(c,p,f,s,false,false);
        }
        return f.locked(index(p,c,s))&&correct(p);
    }
    // GTNH AE also respects the player's own pins, independent of NFI mirroring.
    private static final class PlayerPins {
        private static final java.lang.reflect.Method CHECK=lookup();
        private static java.lang.reflect.Method lookup(){
            try{
                return Class.forName("com.cleanroommc.bogosorter.common.PinnedSlots")
                    .getMethod("isPinned",EntityPlayer.class,int.class);
            }catch(ReflectiveOperationException|LinkageError absent){return null;}
        }
        static boolean pinned(EntityPlayer p,int index){
            if(CHECK==null || index<9 || index>=36)return false;
            try{return Boolean.TRUE.equals(CHECK.invoke(null,p,index));}
            catch(ReflectiveOperationException|LinkageError unavailable){return true;}
        }
    }
    private static boolean aeGroup(Container c,EntityPlayerMP p,ServerLocks f,Slot s,boolean same,boolean bogo){
            ItemStack sample=s.func_75211_c();
            if(same&&Stacks.empty(sample))return true;
            if(same)sample=sample.func_77946_l();
            boolean protectedGroup=false;
            List<Slot> free=new ArrayList<>();
            for(Slot other:PlayerSlots.slots(c))if(other.getClass()==s.getClass()){
                int i=index(p,c,other);
                if(i<0||i>=36)return refresh(p);
                if(f.locked(i))protectedGroup=true;else if(!PlayerPins.pinned(p,i))free.add(other);
            }
            // Only native MOVE_REGION can fall through. Bogo has no ME inventory
            // destination, even when all the locks are in the other player group.
            if(!protectedGroup && !bogo)return false;
            // AE MOVE_REGION calls transferStackInSlot once for each slot of this exact class.
            for(Slot other:free){
                if(p.field_71070_bA!=c||state(p.field_71135_a)!=f||get(c,other.field_75222_d)!=other)break;
                if(other.func_75216_d() && (!same||other.func_75211_c().func_77969_a(sample)))
                    c.func_82846_b(p,other.field_75222_d);
            }
            return refresh(p);
    }
}
