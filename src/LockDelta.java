package mycraft.yuyears.neofavoriteitems.legacy;

import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.NetHandlerPlayServer;

/** A change applies exactly once to its immediate predecessor on the same connection. */
public final class LockDelta implements IMessage {
    private static final int SLOTS=1, GEAR=2, FLAGS=4;
    private long revision, slots;
    private int fields;
    private int equipment, flags=-1;

    public LockDelta(){}
    static LockDelta between(ServerLocks before,ServerLocks after){
        if(before==null || after.revision!=before.revision+1)return null;
        LockDelta d=new LockDelta();
        if(before.bits!=after.bits){d.fields|=SLOTS;d.slots=after.bits;}
        if(before.gear!=after.gear){d.fields|=GEAR;d.equipment=after.gear;}
        if(before.flags!=after.flags){d.fields|=FLAGS;d.flags=after.flags;}
        if(d.fields==0)return null;
        if(!before.policy.same(after.policy)){
            Policy cleared=new Policy();
            cleared.from(before.policy);
            clearUnlocked(cleared,before.bits & ~after.bits);
            if(!cleared.same(after.policy))return null;
        }
        d.revision=after.revision;
        return d;
    }
    private static void clearUnlocked(Policy p,long removed){
        for(long m=removed&((1L<<41)-1);m!=0;m&=m-1)p.reset(Long.numberOfTrailingZeros(m));
    }
    public void toBytes(ByteBuf out){
        out.writeLong(revision).writeByte(fields);
        if((fields&SLOTS)!=0)out.writeLong(slots);
        if((fields&GEAR)!=0)out.writeShort(equipment);
        if(flags>=0)out.writeByte(flags);
    }
    public void fromBytes(ByteBuf in){
        if(in.readableBytes()<10||in.readableBytes()>20)throw new IllegalArgumentException("delta length");
        revision=in.readLong();
        fields=in.readUnsignedByte();
        slots=(fields&SLOTS)==0?0:in.readLong();
        equipment=(fields&GEAR)==0?0:in.readUnsignedShort();
        flags=(fields&FLAGS)==0?-1:in.readUnsignedByte();
        if(in.isReadable() || fields==0 || (fields&~7)!=0 || revision<=0 || slots<0 ||
            (equipment&~PlayerSlots.GEAR_MASK)!=0 || (flags!=-1&&flags!=0&&flags!=3))
            throw new IllegalArgumentException("invalid lock delta");
    }
    ServerLocks apply(ServerLocks prev){
        if(prev==null||revision!=prev.revision+1)return null;
        ServerLocks next=new ServerLocks((fields&SLOTS)==0?prev.bits:slots,flags<0?prev.flags:flags);
        next.gear=(fields&GEAR)==0?prev.gear:equipment;
        next.revision=revision;
        next.policy.from(prev.policy);
        clearUnlocked(next.policy,prev.bits&~next.bits);
        return next;
    }
    static void accept(NetHandlerPlayServer h,LockDelta change){
        if(h.field_147369_b.field_71135_a!=h||!h.func_147362_b().func_150724_d())return;
        ServerLocks prev=ServerLocks.state(h);
        ServerLocks next=change.apply(prev);
        if(next==null){
            ServerLocks.repair(h,prev,change.revision);
            return;
        }
        ServerLocks.accept(h,next);
    }
    public static final class Receive implements IMessageHandler<LockDelta,IMessage>{
        public IMessage onMessage(LockDelta d,MessageContext ctx){
            NetHandlerPlayServer h=ctx.getServerHandler();
            Entry.schedule(()->accept(h,d));
            return null;
        }
    }
}
