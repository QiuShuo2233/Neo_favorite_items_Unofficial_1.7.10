package mycraft.yuyears.neofavoriteitems.legacy;

import mycraft.yuyears.neofavoriteitems.*;
import net.minecraft.inventory.*;
import net.minecraft.entity.player.EntityPlayerMP;
import cpw.mods.fml.common.network.simpleimpl.*;
import io.netty.buffer.ByteBuf;

public class Rules implements IMessage {
    ServerRulesSnapshot snapshot;
    boolean edit;
    boolean supergiant;
    // A query has no snapshot, so old servers ignore its edit byte.
    // Only opt-in queries receive an extra capability byte in the reply.
    private static final int QUERY=2;
    int death=Vault.death;
    boolean persist=Vault.persistent;
    public Rules(){}
    Rules(ServerRulesSnapshot s,boolean e){snapshot=s;edit=e;}
    public void toBytes(ByteBuf b){
        b.writeByte(snapshot==null?QUERY:(edit?1:0)).writeBoolean(persist).writeByte(death);
        if(snapshot!=null){
            snapshot.write(b);
            if(supergiant)b.writeByte(1);
        }
    }
    public void fromBytes(ByteBuf b){
        int size=b.readableBytes();
        if(size!=3&&size!=16&&size!=17)throw new IllegalArgumentException();
        int header=b.readUnsignedByte();
        edit=header==1;
        persist=b.readBoolean();
        death=b.readUnsignedByte();
        if(death>2)throw new IllegalArgumentException();
        if(size>3)snapshot=ServerRulesSnapshot.read(b);
        supergiant=size==3?header==QUERY:size==17&&b.readUnsignedByte()==1;
    }
    static NeoFavoriteItemsConfig local(){return ConfigManager.getInstance().getConfig();}
    static boolean protect(NeoFavoriteItemsConfig c,ClickType t,Slot s){
        NeoFavoriteItemsConfig.LockBehavior r=c.lockBehavior;
        if(t==ClickType.THROW)return r.preventDrop;
        if(t==ClickType.SWAP)return r.preventSwap;

        if(t==ClickType.QUICK_MOVE)return r.preventShiftClick||r.preventQuickMove;
        if(t==ClickType.QUICK_CRAFT)return r.preventDrag;
        return r.preventClick;
    }
    static void reply(EntityPlayerMP p,boolean query){
        Rules response=new Rules(ServerRulesSnapshot.from(local()),p.func_70003_b(2,"gamemode"));
        response.supergiant=query&&supergiantInstalled();
        Entry.network.sendTo(response,p);
    }
    private static boolean supergiantInstalled(){
        if(!cpw.mods.fml.common.Loader.isModLoaded("ae2"))return false;
        try{
            Class.forName("ae2.container.AEBaseContainer",false,Rules.class.getClassLoader()).getDeclaredField("nfi151$region");
            return true;
        }catch(ReflectiveOperationException|LinkageError ex){return false;}
    }
    public static class Receive implements IMessageHandler<Rules,IMessage>{
        public IMessage onMessage(Rules m,MessageContext ctx){
            EntityPlayerMP p=ctx.getServerHandler().field_147369_b;
            Entry.schedule(()->{
                if(p.field_71135_a!=ctx.getServerHandler()||!p.field_71135_a.func_147362_b().func_150724_d())return;
                if(m.snapshot!=null && p.func_70003_b(2,"gamemode")){
                    Vault.storage(m.persist);Vault.death=m.death;Vault.saveSettings();m.snapshot.applyTo(local());
                    ConfigManager.getInstance().saveServerConfig();
                    for(Object target:net.minecraft.server.MinecraftServer.func_71276_C().func_71203_ab().field_72404_b){
                        EntityPlayerMP other=(EntityPlayerMP)target;
                        if(ServerLocks.state(other.field_71135_a)!=null)reply(other,false);
                    }
                }else reply(p,m.snapshot==null&&m.supergiant);
            });
            return null;
        }
    }
    public static class Client implements IMessageHandler<Rules,IMessage>{
        public IMessage onMessage(Rules m,MessageContext ctx){
            Nfi.receive(m,ctx);
            return null;
        }
    }
}
