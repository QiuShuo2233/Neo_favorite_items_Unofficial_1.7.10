package mycraft.yuyears.neofavoriteitems.legacy;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.C10PacketCreativeInventoryAction;

// Catalog picks have no source inventory slot. Never grant a blanket creative-write exemption.
public final class CreativePick implements IMessage {
    private int key;
    private ItemStack stack;
    public CreativePick(){}
    CreativePick(int key,ItemStack stack){this.key=key;this.stack=stack;}
    public void toBytes(ByteBuf buf){buf.writeByte(key);ByteBufUtils.writeItemStack(buf,stack);}
    public void fromBytes(ByteBuf buf){key=buf.readUnsignedByte();stack=ByteBufUtils.readItemStack(buf);}
    private static final ThreadLocal<C10PacketCreativeInventoryAction> PICK=new ThreadLocal<>();
    static boolean approved(Object packet){return PICK.get()==packet;}
    public static final class Receive implements IMessageHandler<CreativePick,IMessage>{
        public IMessage onMessage(CreativePick pick,MessageContext ctx){
            NetHandlerPlayServer h=ctx.getServerHandler();
            Entry.schedule(()->pick.apply(h));return null;
        }
    }
    private void apply(NetHandlerPlayServer h){
        EntityPlayerMP p=h.field_147369_b;
        if(p==null||p.field_71135_a!=h||!h.func_147362_b().func_150724_d())return;
        ServerLocks state=ServerLocks.state(h);
        if(key>=9||!p.field_71075_bZ.field_75098_d||p.field_71070_bA!=p.field_71069_bz||
           !Stacks.empty(p.field_71071_by.func_70445_o())||Stacks.empty(stack)||stack.field_77994_a>stack.func_77976_d()||
           state==null||!state.locked(key)||state.guard()&&state.policy.block(Rules.local(),key,null,ClickType.SWAP,key,null,state.remote)){
            p.func_71120_a(p.field_71070_bA);return;
        }
        C10PacketCreativeInventoryAction packet=new C10PacketCreativeInventoryAction(36+key,stack);
        PICK.set(packet);
        try{h.func_147344_a(packet);}finally{PICK.remove();p.func_71120_a(p.field_71069_bz);}
    }
}
