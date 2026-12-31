package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;

public final class ClickGuard {
    static Nfi active;
    public static boolean capturingMouse(){return active!=null && active.capturingMouse();}
    static Policy local(net.minecraft.entity.player.InventoryPlayer inv,int i){
        Minecraft m=Minecraft.func_71410_x();
        return active!=null&&m!=null&&m.field_71439_g==inv.field_70458_d&&active.favorites.locked(i)&&!Nfi.bypassHeld()?Policy.client:null;
    }
    private static boolean warned;
    private static boolean ready(Minecraft m){
        return active!=null && m.func_152345_ab() && m.field_71439_g!=null &&
            !Nfi.bypassHeld();
    }
    public static boolean creative(ItemStack stack,int id){
        Minecraft m=Minecraft.func_71410_x();
        if(id>=0&&(id==creativeSource||id==creativePartner))return true;
        if(active==null || m.field_71439_g==null || !m.func_152345_ab())return false;
        active.sync();
        if(!ready(m)||!Nfi.rules().lockBehavior.preventClick)return false;
        Container c=m.field_71439_g.field_71069_bz;
        if(id<0 || id>=c.field_75151_b.size())return false;
        return active.favorites.locked(Nfi.index(c.func_75139_a(id)));
    }
    public static boolean window(int window,int id,int button,int mode,EntityPlayer p){
        ClickType type=ClickType.forMode(mode);
        Minecraft m=Minecraft.func_71410_x();
        if(active!=null && m.func_152345_ab())active.sync();
        if(p!=m.field_71439_g || !ready(m))return false;
        Container c=p.field_71070_bA;
        if(c==null || c.field_75152_c!=window)return false;
        GuiContainer g=m.field_71462_r instanceof GuiContainer?(GuiContainer)m.field_71462_r:null;
        return veto(g!=null && g.field_147002_h==c?g:null,c,null,id,button,type);
    }
    public static boolean gui(GuiContainer g,Slot slot,int id,int button,int mode){
        ClickType type=ClickType.forMode(mode);
        Minecraft m=Minecraft.func_71410_x();
        if(g!=m.field_71462_r || !ready(m))return false;
        // Creative trash sends one sendSlotPacket per slot. Filter those individually.
        if(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative && slot!=null &&
           type==ClickType.QUICK_MOVE && Nfi.index(slot)<0)return false;
        if(veto(g,g.field_147002_h,slot,id,button,type))return true;
        return g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative && creativeAction(m,slot,button,type);
    }
    private static int creativeSource=-1,creativePartner=-1;
    // Replace separate creative writes with one checked inventory click.
    private static boolean creativeAction(Minecraft mc,Slot slot,int button,ClickType type){
        boolean swap=type==ClickType.SWAP&&button>=0&&button<9;
        if(!swap&&!(type==ClickType.THROW&&(button==0||button==1)))return false;
        int index=Nfi.index(slot);
        if(index<0&&swap&&slot!=null&&active.favorites.locked(button)&&slot.func_75216_d()&&
            slot.field_75224_c instanceof InventoryBasic&&Stacks.empty(mc.field_71439_g.field_71071_by.func_70445_o())){
            ItemStack copy=slot.func_75211_c().func_77946_l();
            copy.field_77994_a=copy.func_77976_d();
            active.sync();
            if(Batch.paired())Entry.network.sendToServer(new CreativePick(button,copy));
            else{
                creativePartner=36+button;
                try{
                    mc.field_71439_g.field_71071_by.func_70299_a(button,copy);
                    mc.field_71442_b.func_78761_a(copy,creativePartner);
                }finally{creativePartner=-1;}
            }
            return true;
        }
        if(index<0||index>=41||(!active.favorites.locked(index)&&!(swap&&active.favorites.locked(button))))return false;
        EntityPlayer player=mc.field_71439_g;
        Container menu=player.field_71069_bz;
        if(menu.field_75152_c!=0||!player.field_71075_bZ.field_75098_d)return false;
        int source=-1;
        for(Slot candidate:PlayerSlots.slots(menu))
            if(Nfi.index(candidate)==index){source=candidate.field_75222_d;break;}
        if(source<0||!Stacks.empty(player.field_71071_by.func_70445_o())||swap&&index==button)return true;
        active.sync();
        short tx=menu.func_75136_a(player.field_71071_by);
        ItemStack result=null;
        if(!Batch.paired()){
            creativeSource=source;creativePartner=swap?36+button:-1;
            try{
                result=InventoryOperation.click(menu,source,button,type.ordinal(),player);
                menu.func_75142_b();
            }finally{creativeSource=creativePartner=-1;}
        }
        mc.func_147114_u().func_147297_a(new net.minecraft.network.play.client.C0EPacketClickWindow(
            0,source,button,type.ordinal(),result,tx));
        return true;
    }
    private static boolean veto(GuiContainer g,Container c,Slot s,int id,int button,ClickType type){
        try{
            if(s==null && id>=0 && id<c.field_75151_b.size())s=c.func_75139_a(id);
            if(!blocks(active,c,s,button,type,g!=null && Keyboard.isKeyDown(Keyboard.KEY_SPACE)))return false;
            Audit.log(type+" #"+id+" · "+c.getClass().getName(),false);active.deny(null);
            return true;
        }catch(RuntimeException|LinkageError ex){
            Audit.log("适配异常 "+c.getClass().getName(),true,ex);if(!warned){warned=true;Nfi.LOG.warn("Unsupported container click",ex);}
            return true;
        }
    }
    static boolean protectedSlot(Slot s){
        return active!=null&&!Nfi.bypassHeld()&&active.favorites.locked(Nfi.index(s));
    }
    public static boolean bogoPacket(Object packet){
        if(active==null||packet==null||Batch.paired()||Nfi.bypassHeld())return false;
        String type=packet.getClass().getSimpleName();
        if(!type.equals("CSort")&&!type.equals("CShortcut")&&!type.equals("CHotbarSwap"))return false;
        Favorites f=active.favorites;
        if(!f.any())return false;
        // Sorting the external side of a vanilla chest cannot touch the player inventory.
        if(type.equals("CSort")&&Minecraft.func_71410_x().field_71439_g!=null){
            Container c=Minecraft.func_71410_x().field_71439_g.field_71070_bA;
            if(c.getClass()==ContainerChest.class)try{
                java.lang.reflect.Field h=packet.getClass().getDeclaredField("hover");h.setAccessible(true);
                int i=h.getInt(packet);
                if(i>=0&&i<c.field_75151_b.size()&&c.func_75139_a(i).field_75224_c==((ContainerChest)c).func_85151_d())return false;
            }catch(ReflectiveOperationException ignored){}
        }
        Audit.log("单端无法拆分 BogoSorter "+type,false);return true;
    }
    static boolean collect(int i,Slot s,ItemStack in){
        return active==null||Nfi.bypassHeld()||!active.favorites.locked(i)||
            !Policy.client.block(Nfi.rules(),i,s,ClickType.PICKUP_ALL,0,in,Nfi.online());
    }
    static boolean region(Nfi n,Container c,Slot s){
        if(s==null || !n.favorites.any())return false;
        boolean aePlayer=Batch.playerSlot(c,s);
        for(Slot candidate:PlayerSlots.slots(c)){
            if(aePlayer && !Batch.inGroup(s,candidate))continue;
            if(n.favorites.locked(Nfi.index(candidate)))return true;
        }
        return false;
    }
    static boolean blocks(Nfi n,Container c,Slot s,int button,ClickType type,boolean space){
        Favorites f=n.favorites;
        if(!f.any())return false;
        int src=Nfi.index(s);
        Minecraft mc=Minecraft.func_71410_x();
        
        if(type==ClickType.PICKUP_ALL&&Batch.paired()&&Transfer.collectable(c))return false;
        if(space&&Batch.playerSlot(c,s)&&type==ClickType.PICKUP&&button==0&&Batch.nativeRegion(c)
            &&mc.field_71462_r instanceof GuiContainer&&Batch.enabled((GuiContainer)mc.field_71462_r))return false;
        if(src>=PlayerSlots.GEAR&&f.locked(src))return true;
        if(f.locked(src)&&Policy.client.block(Nfi.rules(),src,s,type,button,mc.field_71439_g.field_71071_by.func_70445_o(),!mc.func_71387_A()&&Entry.remote))return true;
        if(type==ClickType.SWAP&&button>=0&&button<9&&f.locked(button)&&Policy.client.block(Nfi.rules(),button,null,type,button,null,Entry.remote&&!mc.func_71387_A()))return true;
        if(space && !Batch.paired() && !Batch.sending && type!=ClickType.QUICK_MOVE && region(n,c,s))return true;
        if(type!=ClickType.PICKUP_ALL && type!=ClickType.QUICK_MOVE)return false;
        ItemStack stack=type==ClickType.PICKUP_ALL?
            Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70445_o():
            s==null?null:s.func_75211_c();
        // An indivisible transfer can fill an empty lock or merge into a partial stack.
        // Only consider the opposite inventory for a shift transfer.
        for(Slot dst:PlayerSlots.slots(c)){
            int target=Nfi.index(dst);
            if(!f.locked(target))continue;
            if(type==ClickType.PICKUP_ALL&&!Policy.client.block(Nfi.rules(),target,dst,type,button,stack,Nfi.online()))continue;
            if(type==ClickType.QUICK_MOVE&&(!mc.func_71387_A()&&!Entry.remote?false:Transfer.filtered(c,dst,Policy.client)))continue;
            if(type==ClickType.QUICK_MOVE&&Policy.client.allow(target,Policy.Action.SHIFT)&&Policy.client.accepts(target,dst.func_75211_c(),stack,Nfi.rules()))continue;
            if(Transfer.hits(c,src,target,dst,stack,type))return true;
        }
        return false;
    }
}
