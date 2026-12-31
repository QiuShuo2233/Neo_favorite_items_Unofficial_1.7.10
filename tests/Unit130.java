package mycraft.yuyears.neofavoriteitems.legacy;

import io.netty.buffer.*;
import java.nio.file.*;
import mycraft.yuyears.neofavoriteitems.render.HotbarSlotLayout;

/** Standalone checks; needs the same compile classpath as Smoke but no client or world. */
public final class Unit130 {
    static int count;
    static void expect(boolean value,String label){
        if(!value)throw new AssertionError(label);
        count++;
    }
    static LockDelta round(ServerLocks a,ServerLocks b,int bytes){
        LockDelta d=LockDelta.between(a,b);
        ByteBuf buf=Unpooled.buffer();
        try{
            d.toBytes(buf);
            expect(buf.readableBytes()==bytes,"delta length");
            LockDelta decoded=new LockDelta();
            decoded.fromBytes(buf);
            ServerLocks copy=decoded.apply(a);
            expect(copy.bits==b.bits&&copy.gear==b.gear&&copy.flags==b.flags&&copy.policy.same(b.policy),"round trip");
            expect(decoded.apply(copy)==null&&decoded.apply(null)==null,"duplicate or no baseline");
            return decoded;
        }finally{buf.release();}
    }
    static ServerLocks make(long bits,int flags,long version){
        ServerLocks s=new ServerLocks(bits,flags);s.revision=version;return s;
    }
    public static void main(String[] args)throws Exception{
        ServerLocks a=make(0,3,1),b=make(1L<<10,3,2);
        LockDelta lock=round(a,b,17);
        expect(lock.apply(make(0,3,0))==null,"gap");
        expect(lock.apply(make(0,3,5))==null,"stale");
        ServerLocks c=make(b.bits,0,3);
        round(b,c,10);
        ServerLocks d=make(b.bits,0,4);d.gear=513;
        round(c,d,11);
        d.policy.change(10,Policy.Action.DROP,1);
        d.policy.memory[10]=String.format("%064d",1);
        ServerLocks e=make(0,3,5);
        round(d,e,20);
        e.policy.change(-1,Policy.Action.LEFT,1);
        expect(LockDelta.between(d,e)==null,"policy needs snapshot");
        expect(LockDelta.between(null,e)==null,"initial snapshot");
        for(int flag:new int[]{0,8,255}){
            ByteBuf bad=Unpooled.buffer().writeLong(9).writeByte(flag).writeByte(7);
            try{new LockDelta().fromBytes(bad);throw new AssertionError("malformed");}
            catch(IllegalArgumentException|IndexOutOfBoundsException expected){count++;}
            finally{bad.release();}
        }
        Policy p=new Policy();
        p.change(-1,Policy.Action.SHIFT,2);p.change(10,Policy.Action.SHIFT,1);
        expect(!p.denies(10,Policy.Action.SHIFT,true,false),"slot beats global");
        expect(p.denies(10,Policy.Action.SHIFT,true,true),"server beats slot");
        expect(p.denies(11,Policy.Action.SHIFT,true,false),"other slot inherits");
        expect(p.tier==0,"compatibility default");
        for(Policy.Action action:Policy.Action.values()){
            if(action.label.isEmpty())continue;
            for(int mask=0;mask<8;mask++)for(int local=0;local<3;local++){
                boolean global=(mask&1)!=0,remote=(mask&2)!=0,base=(mask&4)!=0;
                p.change(-1,action,global?1:2);p.change(10,action,local);
                boolean allowed=local==0?global:local==1;
                expect(p.denies(10,action,base,remote)==(remote&&base||!allowed),"priority "+action);
                expect(p.allow(11,action)==global,"unrelated slot");
            }
        }
        Policy old=new Policy();old.tier=2;old.change(4,Policy.Action.RESERVED_20,2);
        old.change(4,Policy.Action.SWAP,1);old.change(4,Policy.Action.PICK,2);
        p.from(old);
        expect(p.tier==1&&p.mode(4,Policy.Action.RESERVED_20)==0&&p.allow(4,Policy.Action.SWAP)&&!p.allow(4,Policy.Action.PICK),"legacy");
        Path file=Files.createTempDirectory(Paths.get("work/130"),"records-").resolve("locks.bin");
        Vault.write(file,8,old,1023);
        ServerLocks original=Vault.read(file);
        expect(original.gear==1023&&original.bits==8&&original.policy.tier==1,"gear and tier migration");
        byte[] valid=Files.readAllBytes(file);
        Vault.write(file,9,p,0);
        expect(Vault.read(file).gear==0,"no gear tail");
        Files.write(file,new byte[]{1});
        expect(Vault.read(file).gear==1023&&java.util.Arrays.equals(Files.readAllBytes(file),valid),"backup recovery");
        Files.write(file,new byte[]{2});Files.write(Vault.bak(file),new byte[]{3});
        expect(Vault.read(file)==null,"damaged pair");
        Vault.write(file,11,p,0);
        expect(Files.size(file)==1&&Files.size(Vault.bak(file))==1,"no overwrite");
        Files.write(file,valid);
        expect(Vault.read(file).bits==8,"external repair");
        Vault.write(file,11,p,511);
        expect(Vault.read(file).bits==11&&Vault.read(file).gear==511,"resume after repair");
        for(int w:new int[]{320,640,1280}){
            int h=w/2;
            Object[] bar=new Object[9];bar[0]=new Object();bar[5]=new Object();
            HudPositions hud=new HudPositions();
            hud.begin(bar,w,h);
            int x=HotbarSlotLayout.x(w,0),y=HotbarSlotLayout.y(h);
            hud.record(new Object(),20,20);
            hud.record(bar[0],x+9,y-25);hud.record(bar[5],x+109,y-25);
            hud.finish();
            for(int i=0;i<9;i++)expect(hud.x(i)==x+20*i+9&&hud.y(i)==y-25,"translated hotbar");
            hud.begin(bar,w,h);hud.record(bar[0],5,10);hud.record(bar[0],30,40);hud.finish();
            expect(hud.x(0)==x&&hud.y(0)==y,"conflicting positions");
            hud.begin(bar,w,h);hud.record(bar[5],50,50);hud.finish();
            expect(hud.x(0)==x&&hud.x(5)==50,"single sample");
            bar[1]=bar[0];hud.begin(bar,w,h);hud.record(bar[1],10,10);hud.finish();
            expect(hud.x(0)==x&&hud.x(1)==x+20,"ambiguous identity");
        }
        System.out.println("NFI_130 unit PASS "+count+" delta bytes 10/11/17/20");
    }
}
