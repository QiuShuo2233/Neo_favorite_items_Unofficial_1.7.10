package mycraft.yuyears.neofavoriteitems.legacy;
import java.nio.file.*;
import java.lang.reflect.Method;
public class Upgrade130 {
    public static void main(String[] args)throws Exception {
        Path path=Paths.get(args[1]);
        if(args[0].equals("read")){
            ServerLocks s=Vault.read(path);
            if(s==null||s.bits!=8||s.gear!=Integer.parseInt(args[2])||s.policy.tier!=1||
                s.policy.mode(3,Policy.Action.SWAP)!=1||s.policy.mode(3,Policy.Action.PICK)!=2||
                !s.policy.allow(-1,Policy.Action.STACK)||s.policy.mode(3,Policy.Action.values()[20])!=0||
                !s.policy.allow(3,Policy.Action.MEMORY)||s.policy.delay!=750)throw new AssertionError(path);
            System.out.println("read PASS "+path.getFileName()+" gear="+s.gear);return;
        }
        Policy old=new Policy();old.tier=2;old.delay=750;
        old.change(-1,Policy.Action.STACK,1);
        old.change(3,Policy.Action.SWAP,1);old.change(3,Policy.Action.PICK,2);
        old.change(3,Policy.Action.MEMORY,1);old.change(3,Policy.Action.values()[20],2);
        if(args[2].equals("0"))Vault.write(path,8,old);
        else{
            Method write=Vault.class.getDeclaredMethod("write",Path.class,long.class,Policy.class,int.class);
            write.setAccessible(true);write.invoke(null,path,8L,old,1023);
        }
        System.out.println("write "+Vault.class.getProtectionDomain().getCodeSource().getLocation());
    }
}

