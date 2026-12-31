package mycraft.yuyears.neofavoriteitems.legacy;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.world.*;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.inventory.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.play.client.*;
import io.netty.buffer.*;
import java.util.Arrays;
import mycraft.yuyears.neofavoriteitems.ServerConfigAccess;

@Mod(modid="nfi_test",name="Isolated NFI checks",version="1",dependencies="required-after:neo_favorite_items")
public class Smoke {
    int frame;
    boolean ranInputs;
    @Mod.EventHandler public void init(FMLInitializationEvent event) {
        FMLCommonHandler.instance().bus().register(this);
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) throws Exception {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.func_71410_x();
        if (frame==0 && mc.field_71462_r==null) return;
        mc.field_71474_y.field_82881_y=false;
        if (frame==0) System.out.println("NFI_PROBE menu " + mc.field_71462_r.getClass().getName());
        if (frame>38 && mc.field_71462_r instanceof net.minecraft.client.gui.GuiIngameMenu) mc.func_147108_a(null);
        frame++;
        if(System.getProperty("probe.multiplayer")!=null) {online(mc);return;}
        if (frame==8) {
            if (Nfi.lock.func_151463_i()!=56 || Nfi.bypass.func_151463_i()!=15 || ClickGuard.active.settings.func_151463_i()!=66) throw new AssertionError("keys");
            mc.func_147108_a(new NeoFavoriteItemsConfigScreen((GuiScreen)null));
            System.out.println("NFI_PROBE screen");
        }
        if(Boolean.getBoolean("probe.interact") && frame>8) {ui(mc);return;}
        if (frame>=12 && frame<=28 && frame%4==0) {
            NeoFavoriteItemsConfigScreen gui=(NeoFavoriteItemsConfigScreen)mc.field_71462_r;
            java.lang.reflect.Field tab=gui.getClass().getDeclaredField("configPage");
            tab.setAccessible(true);
            Object page=tab.getType().getEnumConstants()[frame/4-3];
            tab.set(gui,page);
            gui.func_73866_w_();
            System.out.println("NFI_PROBE "+page);
        }
        if (frame>=15 && frame<=31 && frame%4==3 && Boolean.getBoolean("probe.screens")) {
            net.minecraft.util.ScreenShotHelper.func_148260_a(new java.io.File("."),mc.field_71443_c,mc.field_71440_d,mc.func_147110_a());
        }
        if (frame==38) {
            if (!Transfer.hasMerge()) {
                System.err.println("NFI_PROBE missing merge");
                finish(mc);
                return;
            }
            if (Boolean.getBoolean("probe.uiOnly")) { finish(mc); return; }
            mc.func_147108_a(null);
            mc.func_71371_a("NFITest"+System.currentTimeMillis(),"NFI Test",
                new WorldSettings(42L, WorldSettings.func_77161_a(0),false,false,WorldType.field_77138_c));
        }
        if (frame<=38 || mc.field_71439_g==null) return;
        if (frame>1700) throw new AssertionError("Timed out stage "+stage);
        if (stage==0 && mc.field_71439_g.field_70173_aa>30) {
            stage=1;
            Entry.schedule(()->{
                EntityPlayerMP player=player();
                for(int i=0;i<40;i++) player.field_71071_by.func_70299_a(i,null);
                player.field_71071_by.func_70299_a(0,stack(8));
                player.field_71071_by.func_70299_a(1,stack(3));
                player.func_71120_a(player.field_71070_bA);
                stage=2;
            });
        }
        if(stage==2 && ItemStack.func_77989_b(mc.field_71439_g.field_71071_by.func_70301_a(0),stack(8))
                && ItemStack.func_77989_b(mc.field_71439_g.field_71071_by.func_70301_a(1),stack(3))) {
            stage=3;
            mc.func_147108_a(new GuiInventory(mc.field_71439_g));
            if(!ran102&&Boolean.getBoolean("probe.follow")){
                ran102=true;
                mc.field_71439_g.func_71053_j();
                Entry.schedule(()->{
                    EntityPlayerMP p=player();empty(p.field_71071_by);
                    p.field_71071_by.func_70299_a(1,stack(4));p.func_71120_a(p.field_71070_bA);
                });
                ClickGuard.active.set(1,true);next(47);return;
            }
            if(!ran102&&Boolean.getBoolean("probe.regress")){ran102=true;next(39);return;}
            if(!ranInputs&&Boolean.getBoolean("probe.clicks")){ranInputs=true;stage=20;started=frame;return;}
            if(ClickGuard.active.sorting.available()){
                ClickGuard.active.options.sync=true;
                ClickGuard.active.set(10,true);
                check((ClickGuard.active.favorites.mirrored&(1L<<10))!=0,"Bogo mirror");
            }
            ClickGuard.active.set(0,true);
            check(ClickGuard.active.favorites.locked(0),"client locked");
            check(Nfi.index(mc.field_71439_g.field_71070_bA.func_75139_a(36))==0,"player slot mapping");
            for(int mode:new int[]{0,1,2,4,5})
                check(ClickGuard.window(0,36,0,mode,mc.field_71439_g),"click mode "+mode);
            check(!ClickGuard.window(0,37,0,0,mc.field_71439_g),"free slot");
            check(ClickGuard.creative(null,36) && !ClickGuard.creative(null,37),"creative guard");
            check(ClickGuard.window(0,37,0,2,mc.field_71439_g),"number key destination");
            mc.field_71442_b.func_78753_a(0,36,0,0,mc.field_71439_g);
            check(mc.field_71439_g.field_71071_by.func_70445_o()==null,"real click blocked");
            check(mc.field_71439_g.field_71071_by.func_70301_a(0).field_77994_a==8,"click conserved");
            started=frame;
        }
        if(stage>=20) {
            try { if(stage>=39)regress(mc,frame-started);else clicks(mc,frame-started); }
            catch(Throwable ex){ex.printStackTrace();System.out.println("NFI_PROBE FAILED stage="+stage);done(mc);}
            return;
        }
        if(stage==3 && frame-started>25) {
            stage=4;
            Entry.schedule(()->{
                try { serverChecks(); stage=5; }
                catch(Throwable ex){ex.printStackTrace();System.out.println("NFI_PROBE FAILED stage="+stage);stage=-1;}
            });
        }
        if(stage==5) {
            check(mc.field_71439_g.field_71071_by.func_70301_a(0).field_77994_a==8,"client still locked");
            ClickGuard.active.set(10,false);
            ClickGuard.active.set(0,false);
            check(!ClickGuard.window(0,36,0,0,mc.field_71439_g),"unlocked");
            mc.func_147108_a(new GuiMainMenu());
            mc.func_71403_a(null);
            finish(mc);
        }
        if(stage==-1) {System.err.println("NFI_PROBE FAILED"); mc.func_147108_a(new GuiMainMenu());mc.func_71403_a(null);mc.func_71400_g();}
    }
    void online(Minecraft mc) {
        String mode=System.getProperty("probe.multiplayer");
        int slot=Integer.getInteger("probe.slot");
        boolean both=!"client".equals(mode);
        if(frame==10) {
            net.minecraft.client.multiplayer.ServerData server=new net.minecraft.client.multiplayer.ServerData("NFI","127.0.0.1:26531");
            mc.func_71351_a(server);
            cpw.mods.fml.client.FMLClientHandler.instance().setupServerList();
            cpw.mods.fml.client.FMLClientHandler.instance().connectToServer(new GuiMainMenu(),server);
        }
        if(frame>1600)throw new AssertionError("connection timeout "+mc.field_71462_r);
        if(mc.field_71439_g==null)return;
        int age=mc.field_71439_g.field_70173_aa;
        if(age<70)return;
        Nfi n=ClickGuard.active;
        if(stage==0) {
            System.out.println("NFI_PROBE connected "+mode+" remote="+Entry.remote+" rules="+ServerConfigAccess.state()+" bits="+n.favorites.bits);
            check(Nfi.online()==both,"handshake");
            if(both) {
                check(ServerConfigAccess.state()==ServerConfigAccess.State.DENIED,"non-op permissions");
                check(!ServerConfigAccess.submit(null),"no write");
            }
            if(mode.equals("restore")) {
                check(n.favorites.locked(slot),"saved locks");
                check(!ServerConfigAccess.rules().lockBehavior.allowBypassWithKey,"forced bypass off");
            }
            check(!n.favorites.locked(3-slot),"different user isolated");
            if(!n.favorites.locked(slot)) n.set(slot,true);
            check(n.favorites.locked(slot),"own lock");
            check(ClickGuard.window(0,36+slot,0,0,mc.field_71439_g),"empty locked");
            check(!ClickGuard.window(0,39,0,0,mc.field_71439_g),"free");
            System.out.println("NFI_PROBE synced "+slot+" bits="+n.favorites.bits);
            stage=1;
        }
        if(mode.equals("guard")){
            InventoryPlayer inv=mc.field_71439_g.field_71071_by;
            if(stage==1 && inv.func_70301_a(0)!=null) {
                check(inv.func_70301_a(0).field_77994_a==10,"received test stack");
                n.set(0,true);
                stage=2;started=frame;
            }
            if(stage==2 && frame-started>20){
                check(!ServerConfigAccess.rules().lockBehavior.allowBypassWithKey,"forced rule received");
                mc.func_147114_u().func_147297_a(new C07PacketPlayerDigging(4,0,0,0,0));
                mc.func_147114_u().func_147297_a(new C0EPacketClickWindow(0,36,0,0,stack(10),(short)2));
                stage=3;started=frame;
            }
            if(stage==3 && frame-started>25){
                check(inv.func_70301_a(0)!=null && inv.func_70301_a(0).field_77994_a==10 && inv.func_70445_o()==null,"server protected drop and pickup");
                n.set(0,false);stage=4;started=frame;
            }
            if(stage==4 && frame-started>20){
                mc.func_147114_u().func_147297_a(new C07PacketPlayerDigging(4,0,0,0,0));
                stage=5;started=frame;
            }
            if(stage==5 && frame-started>10){
                check(inv.func_70301_a(0).field_77994_a==9,"unlocked drop");
                System.out.println("NFI_PROBE dedicated blocked then allowed");
                stage=6;
            }
            if(stage!=6)return;
            stage=1;
        }
        if(!both && stage!=16){
            InventoryPlayer inv=mc.field_71439_g.field_71071_by;
            if(stage==1 && age>170 && count(inv.func_70301_a(0))==64 && count(inv.func_70301_a(1))==1){
                mc.func_147114_u().func_147297_a(new C08PacketPlayerBlockPlacement(1,5,0,1,inv.func_70301_a(0),0.5f,1,0.5f));
                stage=12;
            }
            if(stage==12 && mc.field_71462_r instanceof net.minecraft.client.gui.inventory.GuiChest){
                net.minecraft.client.gui.inventory.GuiContainer gui=(net.minecraft.client.gui.inventory.GuiContainer)mc.field_71462_r;
                Policy draft=new Policy();draft.from(Policy.client);draft.strict(true);
                Nfi.commitRules(draft,-1);
                check(Policy.client.strict(),"strict applied");
                Batch.enqueue(n,gui,find(gui.field_147002_h,0),false);
                started=age;stage=13;
            }
            if(stage==13&&age-started>15){
                net.minecraft.client.gui.inventory.GuiContainer gui=(net.minecraft.client.gui.inventory.GuiContainer)mc.field_71462_r;
                check(count(inv.func_70301_a(0))==64&&count(inv.func_70301_a(1))==1,"strict unchanged");
                Policy draft=new Policy();draft.from(Policy.client);draft.strict(false);Nfi.commitRules(draft,-1);
                check(!Policy.client.strict(),"smart applied");
                Batch.enqueue(n,gui,find(gui.field_147002_h,0),false);
                started=age;stage=14;
            }
            if(stage==14&&age-started>25){
                check(count(inv.func_70301_a(0))==0&&count(inv.func_70301_a(1))==1,"smart sent only unlocked");
                check(count(mc.field_71439_g.field_71070_bA.func_75139_a(0).func_75211_c())==64,"smart chest total");
                mc.field_71439_g.func_71053_j();
                System.out.println("NFI_PROBE client strict kept 64+1 smart moved 64 kept locked 1");
                stage=16;
            }
            if(stage!=16)return;
            stage=1;
        }
        if(stage==1 && age>(mode.equals("create")&&slot==1?1150:mode.equals("create")?410:120)){
            check(n.favorites.bits==(1L<<slot),"isolation");
            mc.field_71441_e.func_72882_A();
            mc.func_71403_a(null);
            mc.func_147108_a(new GuiMainMenu());
            stage=2;
            finish(mc);
        }
    }
    static volatile int stage;
    int started;
    static int checks;
    static void finish(Minecraft mc) {
        System.out.println("NFI_PROBE complete "+checks);
        mc.func_71400_g();
    }
    static void check(boolean condition,String label) {
        if(!condition) throw new AssertionError(label);
        ++checks;
    }
    static EntityPlayerMP player() {
        return (EntityPlayerMP)MinecraftServer.func_71276_C().func_71203_ab().field_72404_b.get(0);
    }
    static ItemStack stack(int count) {
        return new ItemStack(Items.field_151045_i,count);
    }
    static void serverChecks() {
        EntityPlayerMP p=player();
        InventoryPlayer inv=p.field_71071_by;
        ServerLocks state=ServerLocks.state(p.field_71135_a);
        check(state!=null && state.locked(0),"server synchronized");
        if(cpw.mods.fml.common.Loader.isModLoaded("bogosorter"))try{
            check((Boolean)Class.forName("com.cleanroommc.bogosorter.common.PinnedSlots").getMethod("isPinned",EntityPlayer.class,int.class).invoke(null,p,10),"Bogo server pin");
            System.out.println("NFI_PROBE Bogo pin OK");
        }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}
        check(!state.locked(1),"slot isolation");
        check(ServerLocks.packet(p.field_71135_a,new C10PacketCreativeInventoryAction(36,null)),"creative server lock");
        check(!ServerLocks.packet(p.field_71135_a,new C10PacketCreativeInventoryAction(37,null)),"creative free");
        java.util.List<Integer> candidates=new java.util.ArrayList<>(Arrays.asList(0,1));
        check(!InventoryHooks.refill(inv,2,candidates) && candidates.equals(Arrays.asList(1)),"refill skips protected");
        check(InventoryHooks.refill(inv,0,candidates),"refill protects destination");
        check(InventoryHooks.shortcut(Arrays.asList(p.field_71070_bA.func_75139_a(36),p.field_71070_bA.func_75139_a(37)),p,p.field_71070_bA).size()==1,"shortcut skips protected");
        check(state.policy.allow(0,Policy.Action.PICK),"pickup default");
        check(!state.policy.allow(0,Policy.Action.STACK),"manual stack default");
        check(state.policy.block(Rules.local(),0,p.field_71070_bA.func_75139_a(36),ClickType.PICKUP,0,stack(1),false),"manual stack denied");
        ItemStack incoming=stack(6);
        check(inv.func_70441_a(incoming) && incoming.field_77994_a==0 && inv.func_70301_a(0).field_77994_a==14,"normal pickup");
        state.policy.change(0,Policy.Action.PICK,2);
        incoming=stack(4);
        boolean moved=inv.func_70441_a(incoming);
        System.out.println("NFI_PROBE redirect "+moved+" left="+incoming+" first="+inv.func_70301_a(0)+" second="+inv.func_70301_a(1)+" guard="+state.guard()+" pick="+state.policy.allow(0,Policy.Action.PICK)+" choose="+InventoryHooks.choose(0,inv,stack(3),false)+" inv="+inv.getClass());
        check(moved && incoming.field_77994_a==0 && inv.func_70301_a(0).field_77994_a==14 && inv.func_70301_a(1).field_77994_a==7,"redirect pickup");
        int off=PlayerSlots.offhand(inv);
        if(off>=0) {
            check(off==36 && PlayerSlots.size(inv)==41,"Backhand slot");
            inv.func_70299_a(off,stack(2));
            state.bits|=1L<<off;
            state.policy.change(off,Policy.Action.PICK,2);
            incoming=stack(2);
            check(inv.func_70441_a(incoming) && incoming.field_77994_a==0 && inv.func_70301_a(off).field_77994_a==2 && inv.func_70301_a(1).field_77994_a==9,"offhand pickup");
            inv.func_70299_a(off,null);
            state.bits&=~(1L<<off);
            state.policy.reset(off);
            System.out.println("NFI_PROBE offhand OK");
        }
        for(int i=1;i<36;i++) inv.func_70299_a(i,stack(64));
        incoming=stack(5);
        check(!inv.func_70441_a(incoming) && incoming.field_77994_a==5 && inv.func_70301_a(0).field_77994_a==14,"full inventory conserved");
        inv.func_70299_a(1,stack(63));
        inv.func_70441_a(incoming);
        check(incoming.field_77994_a==4 && inv.func_70301_a(1).field_77994_a==64,"overflow conserved");
        for(int i=1;i<36;i++) inv.func_70299_a(i,null);
        inv.func_70299_a(0,stack(8));
        InventoryBasic box=new InventoryBasic("test",false,9);
        box.func_70299_a(0,stack(5));
        ContainerChest chest=new ContainerChest(inv,box);
        chest.func_82846_b(p,0);
        int transferred=0;
        for(int i=1;i<36;i++)if(!Stacks.empty(inv.func_70301_a(i)))transferred+=inv.func_70301_a(i).field_77994_a;
        System.out.println("NFI_PROBE shift result locked="+inv.func_70301_a(0)+" box="+box.func_70301_a(0)+" free="+transferred+" skip="+InventoryHooks.skip(chest.func_75139_a(36),stack(5)));
        check(inv.func_70301_a(0).field_77994_a==8 && Stacks.empty(box.func_70301_a(0)) && transferred==5,"shift to free slot");
        for(int i=1;i<36;i++)inv.func_70299_a(i,null);
        p.field_71135_a.func_147345_a(new C07PacketPlayerDigging(4,0,0,0,0));
        check(inv.func_70301_a(0).field_77994_a==8,"server drop guard");
        for(int i=0;i<40;i++) {
            Policy policy=new Policy();
            for(Policy.Action action:Policy.Action.values()) {
                if(action.label.isEmpty())continue;
                boolean initial=policy.allow(i,action);
                policy.change(i,action,initial?2:1);
                check(policy.allow(i,action)!=initial,"slot rule");
                check(policy.allow((i+1)%40,action)==initial,"global unchanged");
            }
            Policy copy=new Policy();
            copy.from(policy);
            check(copy.same(policy),"roundtrip");
            copy.reset(i);
            check(copy.same(new Policy()),"reset");
        }
        tools(p,state);
        try {verifyMods(p,state);}catch(Exception ex){throw new RuntimeException(ex);}
        if(!cpw.mods.fml.common.Loader.isModLoaded("bogosorter"))death(p,state);
        System.out.println("NFI_PROBE server checks "+checks);
    }

    static void tools(EntityPlayerMP p,ServerLocks state){
        InventoryPlayer inv=p.field_71071_by;
        ItemStack held=inv.func_70301_a(0);
        state.policy.reset(0);
        check(new Policy().tier==0 && state.policy.match==0 && state.policy.bypass==0,"defaults");
        Policy memory=new Policy();
        memory.change(0,Policy.Action.MEMORY,1);
        memory.remembers(0,held);
        check(memory.accepts(0,null,stack(1),Rules.local()),"identity independent of count");
        ItemStack named=stack(1).func_151001_c("NFI Test");
        check(!memory.accepts(0,null,named,Rules.local()),"strict memory NBT");
        ItemStack tool=new ItemStack(Items.field_151046_w,1);
        inv.func_70299_a(0,tool);
        state.policy.tier=1;
        tool.func_96631_a(1,new java.util.Random(42));
        check(tool.func_77952_i()==1,"normal durability");
        net.minecraft.nbt.NBTTagCompound tag=new net.minecraft.nbt.NBTTagCompound();
        tag.func_74778_a("key","value");
        tool.func_77982_d(tag);
        check(tool.func_77978_p()==tag,"allowed data");
        inv.func_70299_a(0,held);
        System.out.println("NFI_PROBE use and memory OK");
        if(cpw.mods.fml.common.Loader.isModLoaded("bogosorter"))try {
            Class<?> slotGroup=Class.forName("com.cleanroommc.bogosorter.common.sort.SlotGroup");
            Class<?> sort=Class.forName("com.cleanroommc.bogosorter.common.sort.SortHandler");
            Container c=p.field_71070_bA;
            Object handler=sort.getConstructors()[0].newInstance(p,c,new java.util.ArrayList<>(),new java.util.ArrayList<>(),
                Class.forName("it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap").newInstance());
            Object group=slotGroup.getConstructor(java.util.List.class,int.class).newInstance(Arrays.asList(c.func_75139_a(36),c.func_75139_a(37)),2);
            java.util.List<?> out=(java.util.List<?>)sort.getMethod("getSortableSlots",slotGroup).invoke(handler,group);
            check(out.size()==1 && out.get(0)==c.func_75139_a(37),"Bogo actual filter");
            System.out.println("NFI_PROBE Bogo sort OK");
        }catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}
    }

    static void death(EntityPlayerMP p,ServerLocks state){
        InventoryPlayer inv=p.field_71071_by;
        check(Vault.death==0 && !DeathGuard.conflict,"death defaults");
        float hp=p.func_110143_aJ();
        p.func_70606_j(0);
        check(DeathGuard.droppable(inv.func_70301_a(0),inv)!=null,"death default pass");
        Vault.death=2;
        ItemStack held=inv.func_70301_a(0);
        inv.func_70299_a(1,stack(1));
        inv.func_70436_m();
        check(inv.func_70301_a(0)==held && inv.func_70301_a(1)==null,"dropAllItems retains only protected");
        EntityPlayerMP next=new EntityPlayerMP(MinecraftServer.func_71276_C(),p.func_71121_q(),p.func_146103_bH(),
            new net.minecraft.server.management.ItemInWorldManager(p.field_70170_p));
        new DeathGuard().clonePlayer(new net.minecraftforge.event.entity.player.PlayerEvent.Clone(next,p,true));
        check(next.field_71071_by.func_70301_a(0)==held && inv.func_70301_a(0)==null,"single transfer on clone");
        next.field_71071_by.func_70299_a(0,null);
        inv.func_70299_a(0,held);
        p.func_70606_j(hp);
        Vault.death=0;
        System.out.println("NFI_PROBE death transfer OK");
    }
    static void verifyMods(EntityPlayerMP p,ServerLocks f) throws Exception {
        InventoryPlayer inv=p.field_71071_by;
        ItemStack held=inv.func_70301_a(0);
        java.lang.reflect.Method pull=net.minecraft.tileentity.TileEntityHopper.class.getDeclaredMethod("func_145890_b",IInventory.class,ItemStack.class,int.class,int.class);
        pull.setAccessible(true);
        check(!(Boolean)pull.invoke(null,inv,held,0,1),"automation blocked");
        f.policy.change(0,Policy.Action.EXTRACT,1);
        check((Boolean)pull.invoke(null,inv,held,0,1),"automation allowed");
        f.policy.reset(0);
        if(!cpw.mods.fml.common.Loader.isModLoaded("bogosorter"))return;
        java.lang.reflect.Method top=Class.forName("forestry.storage.PickupHandlerStorage").getDeclaredMethod("topOffPlayerInventory",EntityPlayer.class,ItemStack.class);
        top.setAccessible(true);
        inv.func_70299_a(1,stack(3));
        f.policy.change(0,Policy.Action.PICK,2);
        ItemStack extra=stack(5);
        top.invoke(null,p,extra);
        check(extra.field_77994_a==0 && held.field_77994_a==8 && inv.func_70301_a(1).field_77994_a==8,"Forestry skip");
        f.policy.reset(0);
        inv.func_70299_a(1,null);
        System.out.println("NFI_PROBE Forestry OK");
        ItemStack power=((ItemStack)Class.forName("ic2.core.Ic2Items").getField("chargedReBattery").get(null)).func_77946_l();
        Object manager=Class.forName("ic2.api.item.ElectricItem").getField("manager").get(null);
        java.lang.reflect.Method drain=manager.getClass().getMethod("discharge",ItemStack.class,double.class,int.class,boolean.class,boolean.class,boolean.class);
        power.field_77994_a=1;
        java.lang.reflect.Method charge=manager.getClass().getMethod("charge",ItemStack.class,double.class,int.class,boolean.class,boolean.class);
        charge.invoke(manager,power,500.0,99,true,false);
        double baseline=(Double)drain.invoke(manager,power,5.0,99,true,true,true);
        System.out.println("NFI_PROBE IC2 sample="+power+" available="+baseline+" charge="+manager.getClass().getMethod("getCharge",ItemStack.class).invoke(manager,power));
        inv.func_70299_a(12,power);f.bits|=1L<<12;
        double ext=(Double)drain.invoke(manager,power,5.0,99,true,true,true);
        double use=(Double)drain.invoke(manager,power,5.0,99,true,false,true);
        System.out.println("NFI_PROBE IC2 external="+ext+" active="+use);
        boolean batteryWorks=baseline>0 && ext==baseline && use>0;
        f.bits&=~(1L<<12);inv.func_70299_a(12,null);
        Class<?> bar=Class.forName("appeng.container.slot.SlotPlayerHotBar");
        Class<?> row=Class.forName("appeng.container.slot.SlotPlayerInv");
        Class<?>[] signature={IInventory.class,int.class,int.class,int.class};
        Slot hot=(Slot)bar.getConstructor(signature).newInstance(inv,0,0,0);
        Slot free=(Slot)bar.getConstructor(signature).newInstance(inv,1,0,0);
        Slot main=(Slot)row.getConstructor(signature).newInstance(inv,9,0,0);
        check(Transfer.aePlayer(hot)&&Transfer.aePlayer(main)&&Batch.inGroup(hot,free)&&!Batch.inGroup(hot,main),"AE2 groups");
        check(ServerLocks.index(p,p.field_71070_bA,hot)==0,"AE2 mapping");
        Container old=p.field_71070_bA;
        AeTest test=new AeTest(hot,free,main);
        Class<?> action=Class.forName("appeng.helpers.InventoryAction");
        p.field_71070_bA=test;
        inv.func_70299_a(1,stack(2));inv.func_70299_a(9,stack(4));
        check(ServerLocks.ae(test,p,action.getField("MOVE_REGION").get(null),0) && test.moved==2,"AE2 region filters protected and other rows");
        p.field_71070_bA=old;
        inv.func_70299_a(1,null);inv.func_70299_a(9,null);
        System.out.println("NFI_PROBE AE2 group OK");
        String a="com.darkona.adventurebackpack.";
        ItemStack parent=new ItemStack((net.minecraft.item.Item)Class.forName(a+"init.ModItems").getField("adventureBackpack").get(null));
        inv.func_70299_a(0,parent);
        Object bag=Class.forName(a+"inventory.InventoryBackpack").getConstructor(ItemStack.class).newInstance(parent);
        Object source=Class.forName(a+"common.Constants$Source").getField("HOLDING").get(null);
        Container c=(Container)Class.forName(a+"inventory.ContainerBackpack").getConstructors()[0].newInstance(p,bag,source);
        Slot target=null;
        for(Slot slot:PlayerSlots.slots(c))if(BagBridge.index(c,slot)>=BagBridge.FIRST){target=slot;break;}
        check(target!=null,"backpack map");
        Class<?> pins=Class.forName("com.cleanroommc.bogosorter.common.PinnedSlots");
        java.lang.reflect.Method toggle=pins.getMethod("toggleBackpack",EntityPlayer.class,Container.class,Class.forName("com.cleanroommc.bogosorter.mixins.early.minecraft.SlotAccessor"));
        int id=ServerLocks.index(p,c,target);
        toggle.invoke(null,p,c,target);
        check(f.protects(id,f.bagLocks(p,c)),"physical bag pin");
        toggle.invoke(null,p,c,target);
        check(!f.protects(id,f.bagLocks(p,c)),"physical bag release");
        inv.func_70299_a(0,held);
        System.out.println("NFI_PROBE AdventureBackpack OK");
        check(batteryWorks,"IC2 discharge");
        String pack="de.eydamos.backpack.inventory.container.";
        Class<?> advanced=Class.forName(pack+"ContainerAdvanced");
        Class<?> boundaries=Class.forName(pack+"Boundaries");
        InventoryBasic contents=new InventoryBasic("NFI isolated bag",false,9);
        Container advancedBag=(Container)advanced.getConstructor(IInventory.class).newInstance(contents);
        java.lang.reflect.Method bound=advanced.getMethod("addBoundary",boundaries);
        bound.invoke(advancedBag,boundaries.getField("BACKPACK").get(null));
        for(int i=0;i<9;i++)advanced.getMethod("addSlot",Slot.class).invoke(advancedBag,new Slot(contents,i,0,0));
        bound.invoke(advancedBag,boundaries.getField("BACKPACK_END").get(null));
        check(BagBridge.index(advancedBag,advancedBag.func_75139_a(0))==128 &&
            BagBridge.index(advancedBag,advancedBag.func_75139_a(8))==136,"Backpack boundaries");
        System.out.println("NFI_PROBE Backpack boundaries OK");
        IInventory jewels=(IInventory)Class.forName("baubles.api.BaublesApi").getMethod("getBaubles",EntityPlayer.class).invoke(null,p);
        Slot jewel=(Slot)Class.forName("baubles.common.container.SlotBauble").getConstructor(IInventory.class,String.class,int.class,int.class,int.class).newInstance(jewels,"ring",0,0,0);
        check(PlayerSlots.resolve(jewel,inv)==96 && PlayerSlots.bit(96)!=0 && PlayerSlots.bit(96)!=PlayerSlots.bit(0),"Baubles mapping");
        System.out.println("NFI_PROBE Baubles OK");
        net.minecraftforge.fluids.ItemFluidContainer tank=new net.minecraftforge.fluids.ItemFluidContainer(0,1000);
        ItemStack cell=new ItemStack(tank);
        inv.func_70299_a(12,cell);
        f.bits|=1L<<12;
        net.minecraftforge.fluids.FluidStack water=new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER,250);
        check(tank.fill(cell,water,true)==250,"fluid allowed");
        check(tank.drain(cell,500,true).amount==250,"fluid conserved");
        inv.func_70299_a(12,null);f.bits&=~(1L<<12);
        System.out.println("NFI_PROBE Forge fluid OK");
    }
    static class AeTest extends Container{
        int moved;
        AeTest(Slot... slots){for(Slot s:slots)func_75146_a(s);}
        public boolean func_75145_c(EntityPlayer p){return true;}
        public ItemStack func_82846_b(EntityPlayer p,int index){moved|=1<<index;return null;}
    }

    static Object prop(Object o,String name)throws Exception{
        java.lang.reflect.Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);
    }
    void ui(Minecraft mc)throws Exception {
        NeoFavoriteItemsConfigScreen gui=(NeoFavoriteItemsConfigScreen)mc.field_71462_r;
        int w=gui.field_146294_l,h=gui.field_146295_m;
        if(frame==10) {
            System.out.println("NFI_PROBE ui "+w+"x"+h);
            check(mycraft.yuyears.neofavoriteitems.PlatformFavoriteSupport.getCustomTextureManager().loadedCount()>0,"custom texture");
            check(prop(gui,"theme").toString().equals("DEFAULT"),"pink");
            check(gui.mouseClicked(w/2,135,0),"theme left");
            check(prop(gui,"theme").toString().equals("DARK"),"dark");
        }
        if(frame==15){
            check(gui.mouseClicked(w/2,135,0),"theme left 2");
            check(prop(gui,"theme").toString().equals("BLUE"),"blue");
        }
        if(frame==20){
            check(gui.mouseClicked(w/2,135,1),"theme reverse");
            check(prop(gui,"theme").toString().equals("DARK"),"dark reverse");
            check(gui.mouseClicked(w/2,135,1),"theme reverse 2");
            check(prop(gui,"theme").toString().equals("DEFAULT"),"pink reverse");
        }
        if(frame>=24 && frame<144) {
            int index=(frame-24)/30, offset=(frame-24)%30;
            if(offset==0){
                int inset=((int)prop(gui,"contentWidth")-52)/8;
                check(gui.mouseClicked(w/2+(index*2-3)*inset,65,0),"tab "+index);
                check(((Enum<?>)prop(gui,"profileTab")).ordinal()==index,"profile "+index);
                if(index>0)check(gui.mouseClicked(w/2-110,135,0),"preview cycle");
                check(((Enum<?>)prop(gui,"previewMode")).ordinal()==index,"preview "+index);
            }
            if(offset%6==2){
                java.lang.reflect.Method add=gui.getClass().getDeclaredMethod("addLayer");add.setAccessible(true);
                add.invoke(gui);
            }
            if(offset==29){
                java.util.Map<?,?> layers=(java.util.Map<?,?>)prop(gui,"layerDrafts");
                check(((java.util.List<?>)layers.get(prop(gui,"profileTab"))).size()==4,"cap per state");
            }
        }
        if(frame==146) {
            check(gui.mouseClicked(w/2+25,h-20,0),"apply");
            check(mc.field_71462_r==gui,"stay on apply");
        }
        if(frame==152) {
            check(gui.mouseClicked(w/2-35,h-20,0),"reload");
            java.util.Map<?,?> layers=(java.util.Map<?,?>)prop(gui,"layerDrafts");
            for(Object items:layers.values())check(((java.util.List<?>)items).size()==4,"persistent layers");
            System.out.println("NFI_PROBE ui OK");
            finish(mc);
        }
        if(frame==13||frame==18||frame==145)
            net.minecraft.util.ScreenShotHelper.func_148260_a(new java.io.File("."),mc.field_71443_c,mc.field_71440_d,mc.func_147110_a());
    }

    static int field(Object o,String name)throws Exception{
        java.lang.reflect.Field f=net.minecraft.client.gui.inventory.GuiContainer.class.getDeclaredField(name);
        f.setAccessible(true);return f.getInt(o);
    }
    static void queue(Minecraft mc,Slot slot,int button,boolean pressed)throws Exception{
        GuiScreen g=mc.field_71462_r;
        int x=field(g,"field_147003_i")+slot.field_75223_e+8;
        int y=field(g,"field_147009_r")+slot.field_75221_f+8;
        Class<?> mouse=Class.forName("org.lwjglx.input.Mouse");
        for(String name:new String[]{"latestX","latestY","x","y"}){
            java.lang.reflect.Field f=mouse.getDeclaredField(name);f.setAccessible(true);
            f.setInt(null,name.toUpperCase(java.util.Locale.ROOT).endsWith("X")?x*mc.field_71443_c/g.field_146294_l:(g.field_146295_m-y-1)*mc.field_71440_d/g.field_146295_m);
        }
        if(g.getClass().getName().startsWith("appeng.")){
            // AE caches its virtual slot on render, before it processes the next mouse event.
            Object before=g.getClass().getMethod("getVirtualMESlotUnderMouse").invoke(g);
            g.func_73863_a(x,y,0f);
            Object after=g.getClass().getMethod("getVirtualMESlotUnderMouse").invoke(g);
            System.out.println("NFI_HOVER virtual="+(before!=null)+" -> "+(after!=null)+" slot="+slot.getClass().getName());
        }
        if((g instanceof GuiInventory&&stage==47)||g.getClass().getSimpleName().equals("GuiContainerWrapper")||g instanceof net.minecraft.client.gui.inventory.GuiChest||g.getClass().getSimpleName().equals("GuiMEPortableCell")){
            Class.forName("com.cleanroommc.modularui.screen.ClientScreenHandler").getMethod("onFrameUpdate").invoke(null);
            g.func_73863_a(x,y,0f);
            java.lang.reflect.Field hover=net.minecraft.client.gui.inventory.GuiContainer.class.getDeclaredField("field_147006_u");
            hover.setAccessible(true);Slot hovered=(Slot)hover.get(g);
            System.out.println("NFI_HIT hover="+(hovered==null?-1:hovered.field_75222_d)+" want="+slot.field_75222_d);
            java.lang.reflect.Field buttons=mouse.getDeclaredField("sdlMouseButtonFlags");buttons.setAccessible(true);
            buttons.setInt(null,pressed?(button==0?1:4):0);
        }
        mouse.getMethod("addButtonEvent",int.class,boolean.class).invoke(null,button,pressed);
        g.func_146269_k();
        System.out.println("NFI_INPUT "+g.getClass().getSimpleName()+" "+x+","+y+" button="+button+" down="+pressed+" alt="+Nfi.held(Nfi.lock)+" bits="+ClickGuard.active.favorites.bits+" slot="+slot.func_75211_c()+" cursor="+mc.field_71439_g.field_71071_by.func_70445_o());
    }
    static int count(ItemStack s){return s==null?0:s.field_77994_a;}
    static long lastPress;
    static void press(Minecraft mc,Slot s,int b,int slot,int cursor)throws Exception{
        // During GTNH startup lag, the game may process ten ticks in <250 ms.
        // Keep these single-click assertions outside Minecraft's double-click interval.
        long remaining=325-(System.nanoTime()-lastPress)/1000000;
        if(remaining>0)Thread.sleep(remaining);
        queue(mc,s,b,true);queue(mc,s,b,false);lastPress=System.nanoTime();
        check(count(s.func_75211_c())==slot&&count(mc.field_71439_g.field_71071_by.func_70445_o())==cursor,
            "input "+mc.field_71462_r.getClass()+" id="+s.field_75222_d+" expected "+slot+"/"+cursor);
    }
    static Slot find(Container c,int index){
        for(Slot s:PlayerSlots.slots(c))if(Nfi.index(s)==index)return s;
        throw new AssertionError("no slot "+index+" in "+c);
    }
    static final String GC="micdoodle8.mods.galacticraft.core.";
    static Object equipment()throws Exception{
        IInventory inv=(IInventory)Class.forName(GC+"inventory.InventoryExtended").getConstructor().newInstance();
        inv.func_70299_a(0,new ItemStack((net.minecraft.item.Item)Class.forName(GC+"items.GCItems").getField("oxMask").get(null)));
        return inv;
    }
    void space(Minecraft mc)throws Exception{
        Object inv=equipment();
        GuiScreen gui=(GuiScreen)Class.forName(GC+"client.gui.container.GuiExtendedInventory")
            .getConstructor(EntityPlayer.class,inv.getClass()).newInstance(mc.field_71439_g,inv);
        mc.func_147108_a(gui);
        Container c=mc.field_71439_g.field_71070_bA;c.field_75152_c=78;
        for(int i=0;i<10;i++)check(Nfi.index(c.func_75139_a(40+i))==118+i,"GC index "+i);
        Entry.schedule(()->{
            try{
                EntityPlayerMP p=player();
                Container server=(Container)Class.forName(GC+"inventory.ContainerExtendedInventory")
                    .getConstructor(EntityPlayer.class,inv.getClass()).newInstance(p,equipment());
                server.field_75152_c=78;p.field_71070_bA=server;
                for(int i=0;i<10;i++)check(ServerLocks.index(p,server,server.func_75139_a(40+i))==118+i,"GC server index "+i);
            }catch(Exception ex){throw new RuntimeException(ex);}
        });
    }
    void terminal(Minecraft mc)throws Exception{
        Object part=Class.forName("appeng.parts.reporting.PartTerminal").getConstructor(ItemStack.class).newInstance(stack(1));
        GuiScreen gui=(GuiScreen)Class.forName("appeng.client.gui.implementations.GuiMEMonitorable")
            .getConstructor(InventoryPlayer.class,Class.forName("appeng.api.storage.ITerminalHost")).newInstance(mc.field_71439_g.field_71071_by,part);
        mc.func_147108_a(gui);
        final int window=stage==28?79:80;
        Container c=mc.field_71439_g.field_71070_bA;c.field_75152_c=window;
        // Match the terminal's player slot IDs, without creating a powered ME network.
        int n=find(c,1).field_75222_d+1;
        Slot[] slots=new Slot[n];
        for(int i=0;i<n;i++){
            int k=Nfi.index(c.func_75139_a(i));
            slots[i]=new Slot(player().field_71071_by,k<0?35:k,0,0);
        }
        Entry.schedule(()->{Container server=new AeTest(slots);server.field_75152_c=window;player().field_71070_bA=server;});
    }
    void next(int step){stage=step;started=frame;}
    void done(Minecraft mc){
        mc.func_147108_a(new GuiMainMenu());mc.func_71403_a(null);finish(mc);
    }
    long deadline;
    boolean awaiting(boolean ready,String operation) {
        if(ready){deadline=0;return false;}
        long now=System.nanoTime();
        if(deadline==0)deadline=now+15000000000L;
        if(now>=deadline)throw new AssertionError(operation+" stage="+stage+" serverWindow="+player().field_71070_bA.field_75152_c+" cursor="+player().field_71071_by.func_70445_o());
        ++started;
        return true;
    }
    void clicks(Minecraft mc,int t)throws Exception{
        Nfi n=ClickGuard.active;
        // A client GUI close, an FML task and the server's C0D handler are asynchronous.
        // Never attach a new test container until the previous close has reached the server.
        if(t==4&&(stage==24||stage==26||stage==28||stage==30||stage==31||stage==32||stage==33)){
            EntityPlayerMP p=player();
            if(p.field_71070_bA!=p.field_71069_bz
                    || p.field_71075_bZ.field_75098_d!=mc.field_71439_g.field_71075_bZ.field_75098_d){
                started++;return;
            }
        }
        if(stage==30||stage==31){
            if(t==8)Entry.schedule(()->{InventoryBasic inv=new InventoryBasic("Test",true,27);inv.func_70299_a(0,stack(3));player().func_71007_a(inv);});
            if(t==18)next(stage==30?21:23);
            return;
        }
        if(stage==24){
            if(t==8)mc.func_147108_a(new net.minecraft.client.gui.inventory.GuiContainerCreative(mc.field_71439_g));
            if(t==13)next(25);
            return;
        }
        if(stage==26){
            if(t==6)space(mc);
            if(t==13)next(27);
            return;
        }
        if(stage==33){
            if(t==20){
                check(mc.field_71439_g.field_71071_by.func_70445_o()==null && !n.favorites.any(),"clean before policy checks");
                stage=0;
            }
            return;
        }
        if(stage==28||stage==32){
            if(t==6)terminal(mc);
            if(t==16){
                check(player().field_71070_bA.field_75152_c==(stage==28?79:80),"terminal server not attached");
                next(stage==28?29:34);
            }
            return;
        }
        if(t<10)return;
        Container c=mc.field_71439_g.field_71070_bA;
        if(stage==27){
            Slot mask=find(c,118);
            if(t==10)press(mc,mask,0,0,1);
            if(t==19)press(mc,mask,0,1,0);
            if(t==25){
                for(int i=118;i<128;i++)n.set(i,true);
                check(n.favorites.bits==0&&n.favorites.gear==1023,"gear isolation");
                check(Vault.read(Vault.local(n.favorites.scope())).gear==1023,"gear persistence");
            }
            if(t==29){
                // Clear hover tooltips for the equipment screenshot, inside the test window.
                Class<?> mouse=Class.forName("org.lwjglx.input.Mouse");
                for(String key:new String[]{"latestX","x","latestY","y"}){
                    java.lang.reflect.Field value=mouse.getDeclaredField(key);
                    value.setAccessible(true);value.setInt(null,28);
                }
            }
            if(t==32)net.minecraft.util.ScreenShotHelper.func_148260_a(new java.io.File("."),mc.field_71443_c,mc.field_71440_d,mc.func_147110_a());
            if(t==33){
                check(ServerLocks.state(player().field_71135_a).gear==1023,"gear sync");
                press(mc,mask,1,1,0);
                check(ClickGuard.window(78,40,0,1,mc.field_71439_g),"gear shift");
                check(ClickGuard.window(78,40,0,2,mc.field_71439_g),"gear swap");
                check(ClickGuard.window(78,40,1,4,mc.field_71439_g),"gear throw");
                check(!ClickGuard.window(78,27,0,1,mc.field_71439_g),"gear unrelated shift");
            }
            if(t==40)press(mc,find(c,0),1,4,4);
            if(t==49)press(mc,find(c,0),0,8,0);
            if(t==56){
                for(int i=118;i<128;i++)n.set(i,false);
                check(Vault.read(Vault.local(n.favorites.scope())).gear==0,"gear unlock persistence");
            }
            if(t==63)press(mc,mask,0,0,1);
            if(t==72)press(mc,mask,0,1,0);
            if(t==79){
                check(count(player().field_71070_bA.func_75139_a(40).func_75211_c())==1,"mask server");
                System.out.println("NFI_PROBE Galacticraft 10 slots + oxygen mask PASS");
                mc.field_71439_g.func_71053_j();next(28);
            }
            return;
        }
        boolean chest=stage==21||stage==23;
        boolean creative=stage==25;
        if(chest)check(c instanceof ContainerChest,"chest open");
        if(creative)check(mc.field_71462_r instanceof net.minecraft.client.gui.inventory.GuiContainerCreative,"creative open");
        Slot slot=find(c,0);
        if(!creative && (t==16||t==26||t==36||t==46)){
            int expected=t==16?8:t==36?4:0;
            InventoryPlayer other=player().field_71071_by;
            if(awaiting(player().field_71070_bA.field_75152_c==c.field_75152_c
                && count(other.func_70445_o())==expected && count(other.func_70301_a(0))==8-expected,"inventory sync"))return;
        }
        if(t==10)press(mc,slot,0,0,8);
        if(t==16&&!creative)check(count(player().field_71071_by.func_70445_o())==8,"server pickup "+stage+" window="+c.field_75152_c+"/"+player().field_71070_bA.field_75152_c+" cursor="+player().field_71071_by.func_70445_o());
        if(t==20)press(mc,slot,0,8,0);
        if(t==30)press(mc,slot,1,4,4);
        if(t==36&&!creative)check(count(player().field_71071_by.func_70445_o())==4,"server split "+stage);
        if(t==40)press(mc,slot,0,8,0);
        if(t==47)n.set(0,true);
        if(t==53)press(mc,slot,0,8,0);
        if(t==60)press(mc,chest?c.func_75139_a(0):find(c,1),0,0,3);
        if(t==69)press(mc,chest?c.func_75139_a(0):find(c,1),0,3,0);
        if(t==77){
            if(awaiting(count(player().field_71071_by.func_70301_a(0))==8&&player().field_71071_by.func_70445_o()==null,"final restore"))return;
            n.set(0,false);
            check(count(player().field_71071_by.func_70301_a(0))==8&&player().field_71071_by.func_70445_o()==null,"server restore "+stage);
            System.out.println("NFI_PROBE Input "+stage+" "+mc.field_71462_r.getClass().getSimpleName()+" pickup split restore lock adjacent PASS");
            mc.field_71439_g.func_71053_j();
            if(stage==20||stage==25){
                next(stage==20?30:31);
            }else if(stage==21){
                Entry.schedule(()->player().func_71033_a(WorldSettings.func_77161_a(1)));
                next(24);
            }else if(stage==23&&n.sorting.available()){
                Entry.schedule(()->player().func_71033_a(WorldSettings.func_77161_a(0)));
                next(26);
            }else if(stage==29){
                Entry.schedule(()->player().func_71033_a(WorldSettings.func_77161_a(1)));
                next(32);
            }else{
                Entry.schedule(()->player().func_71033_a(WorldSettings.func_77161_a(0)));
                next(33);
            }
        }
    }
    volatile boolean ran102;
    static volatile int issues;
    static void fail102(Throwable ex){
        ++issues;System.err.println("NFI_102 FAIL stage="+stage+" "+ex);ex.printStackTrace();
    }
    static Slot owned(EntityPlayer p,Container c,int k){
        for(Slot slot:PlayerSlots.slots(c))if(ServerLocks.index(p,c,slot)==k)return slot;
        throw new AssertionError("no player slot "+k+" in "+c.getClass());
    }
    static void all(EntityPlayerMP p,Container c,Slot s,boolean same)throws Exception{
        String b="com.cleanroommc.bogosorter.";
        Class<?> view=Class.forName(b+"mixins.early.minecraft.SlotAccessor");
        Class.forName(b+"ShortcutHandler").getMethod("moveAllItems",EntityPlayer.class,Container.class,view,boolean.class).invoke(null,p,c,s,same);
    }
    static void empty(InventoryPlayer inv){
        for(int i=0;i<36;i++)inv.func_70299_a(i,null);
        inv.func_70437_b(null);
    }
    static void bottom(EntityPlayerMP p,ServerLocks f)throws Exception{
        InventoryPlayer inv=p.field_71071_by;
        empty(inv);inv.func_70299_a(10,stack(7));inv.func_70299_a(11,stack(3));
        check(inv.func_70298_a(10,1)==null&&inv.func_70304_b(10)==null&&count(inv.func_70301_a(10))==7,"raw remove");
        check(count(inv.func_70298_a(11,1))==1&&count(inv.func_70301_a(11))==2,"raw free");
        check(!inv.func_94041_b(10,stack(2))&&inv.func_94041_b(11,stack(2)),"validity");
        f.policy.change(10,Policy.Action.EXTRACT,1);
        try{check(count(inv.func_70298_a(10,1))==1&&count(inv.func_70301_a(10))==6,"explicit extraction");}
        finally{f.policy.reset(10);}
        System.out.println("NFI_120 inventory PASS");
        for(String root:new String[]{"com.gtnewhorizons.modularui.api.forge","com.cleanroommc.modularui.utils.item"}){
            empty(inv);inv.func_70299_a(10,stack(7));
            Class<?> w=Class.forName(root+".InvWrapper");
            Object wrapper=w.getConstructor(IInventory.class).newInstance(inv);
            java.lang.reflect.Method put=w.getMethod("insertItem",int.class,ItemStack.class,boolean.class);
            java.lang.reflect.Method take=w.getMethod("extractItem",int.class,int.class,boolean.class);
            java.lang.reflect.Method set=w.getMethod("setStackInSlot",int.class,ItemStack.class);
            for(boolean sim:new boolean[]{true,false}){
                check(count((ItemStack)put.invoke(wrapper,10,stack(5),sim))==5,"wrapper remainder");
                check(take.invoke(wrapper,10,2,sim)==null,"wrapper denied");
                check(put.invoke(wrapper,11,stack(5),sim)==null&&count(inv.func_70301_a(11))==(sim?0:5),"wrapper insert");
            }
            set.invoke(wrapper,10,null);set.invoke(wrapper,10,stack(14));
            check(count(inv.func_70301_a(10))==7,"wrapper write");
            check(count((ItemStack)take.invoke(wrapper,11,2,false))==2&&count(inv.func_70301_a(11))==3,"wrapper take");
            System.out.println("NFI_120 wrapper PASS "+root);
        }
        empty(inv);inv.func_70299_a(10,stack(7));
        Container c=p.field_71070_bA;
        Slot lock=owned(p,c,10),free=owned(p,c,11);
        Class<?> api=Class.forName("com.cleanroommc.bogosorter.BogoSortAPI");
        java.lang.reflect.Method insert=api.getMethod("insert",Container.class,java.util.List.class,ItemStack.class);
        java.lang.reflect.Method single=api.getMethod("insert",Container.class,java.util.List.class,ItemStack.class,boolean.class);
        java.util.List<Slot> only=Arrays.asList(lock);
        check(count((ItemStack)insert.invoke(null,c,only,stack(5)))==5,"locked remainder");
        check(count((ItemStack)single.invoke(null,c,only,stack(5),false))==5,"locked merge");
        check(count((ItemStack)single.invoke(null,c,only,stack(5),true))==5,"locked empty");
        check(count((ItemStack)insert.invoke(null,c,null,stack(5)))==5,"nullable targets");
        java.util.List<Slot> both=Arrays.asList(lock,free);
        check(insert.invoke(null,c,both,stack(5))==null&&count(inv.func_70301_a(10))==7&&count(inv.func_70301_a(11))==5&&both.size()==2,"free target");
        System.out.println("NFI_120 Bogo insert PASS");
    }
    static volatile boolean verifiedMachine;
    static void collectMachine(EntityPlayerMP p)throws Exception{
        Container c=p.field_71070_bA;
        InventoryPlayer inv=p.field_71071_by;
        Slot dst=null;
        for(Slot s:PlayerSlots.slots(c))if(ServerLocks.index(p,c,s)<0&&!s.func_75216_d()&&s.func_75214_a(stack(1))&&s.func_82869_a(p)){dst=s;break;}
        check(dst!=null,"GT input "+c);
        try{
            check(Transfer.collectable(c),"GT collect route "+c);
            inv.func_70299_a(10,stack(1));inv.func_70299_a(9,stack(30));inv.func_70437_b(stack(1));
            dst.func_75215_d(stack(32));
            int click=owned(p,c,12).field_75222_d;
            InventoryOperation.click(c,click,0,6,p);
            check(count(inv.func_70445_o())==63&&count(inv.func_70301_a(10))==1&&!dst.func_75216_d(),"GT split "+inv.func_70445_o()+" target "+dst.func_75211_c()+" free "+inv.func_70301_a(9));
            System.out.println("NFI_131 GT 1+63 PASS "+c.getClass());
        }finally{
            inv.func_70437_b(null);inv.func_70299_a(10,stack(7));inv.func_70299_a(9,stack(2));dst.func_75215_d(null);p.func_71120_a(c);
        }
    }
    static void extra(EntityPlayerMP p,ServerLocks f)throws Exception{
        Class.forName("binnie.core.craftgui.minecraft.control.ControlSlot");
        InventoryPlayer inv=p.field_71071_by;
        long saved=f.bits;
        Container prev=p.field_71070_bA;
        try{
            Container small=new Container(){public boolean func_75145_c(EntityPlayer who){return true;}};
            for(int i=0;i<38;i++)small.field_75151_b.add(new Slot(inv,i%36,0,0));
            p.field_71070_bA=small;
            Class<?> pkt=Class.forName("codechicken.lib.packet.PacketCustom"),handler=Class.forName("codechicken.nei.NEISPH");
            java.lang.reflect.Method set=handler.getDeclaredMethod("setInventorySlot",EntityPlayerMP.class,pkt);set.setAccessible(true);
            Object data=pkt.getConstructor(ByteBuf.class).newInstance(Unpooled.buffer().writeByte(1).writeBoolean(true).writeShort(39).writeShort(-1));
            set.invoke(handler.getConstructor().newInstance(),p,data);
            check(!ServerLocks.invalidNEI(p,-999,true)&&!ServerLocks.invalidNEI(p,37,true),"NEI valid");
            System.out.println("NFI_131 NEI 39/38 PASS");
            p.field_71070_bA=prev;
            ItemStack helmet=new ItemStack(Items.field_151026_S);
            int dst=inv.field_70462_a.length+3-((net.minecraft.item.ItemArmor)helmet.func_77973_b()).field_77881_a;
            inv.func_70299_a(inv.field_70461_c,helmet);
            f.bits=1L<<dst;
            for(int i=0;i<2;i++){
                net.minecraftforge.event.entity.player.PlayerInteractEvent e=new net.minecraftforge.event.entity.player.PlayerInteractEvent(p,net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_AIR,0,0,0,-1,p.field_70170_p);
                new UseGuard().interact(e);
                check(e.isCanceled()==(i==0),"armor "+dst+" "+i);
                helmet.func_77973_b().func_77659_a(helmet,p.field_70170_p,p);
                check(count(inv.func_70301_a(dst))==i&&count(helmet)==1-i,"actual armor "+dst+" "+i);f.bits=0;
                inv.func_70299_a(dst,null);
            }
            System.out.println("NFI_131 armor PASS "+dst);
        }finally{p.field_71070_bA=prev;f.bits=saved;empty(inv);}
    }
    public static class Crate extends ContainerChest {
        Crate(InventoryPlayer inv){super(inv,new InventoryBasic("crate",true,27));}
        public ItemStack func_75144_a(int i,int b,int m,EntityPlayer p){if(i==-55)return null;return super.func_75144_a(i,b,m,p);}
        public ItemStack func_82846_b(EntityPlayer p,int i){return super.func_82846_b(p,i);}
        protected boolean func_75135_a(ItemStack s,int a,int b,boolean r){return super.func_75135_a(s,a,b,r);}
    }
    public static class Unsafe extends Crate {
        Unsafe(InventoryPlayer inv){super(inv);}
        public ItemStack func_75144_a(int i,int b,int m,EntityPlayer p){return super.func_75144_a(i,b,0,p);}
        public ItemStack func_82846_b(EntityPlayer p,int i){return super.func_82846_b(p,0);}
    }
    static void repro(EntityPlayerMP p,ServerLocks f,int mode)throws Exception{
        InventoryPlayer inv=p.field_71071_by;
        Container prev=p.field_71070_bA;
        long saved=f.bits;
        empty(inv);
        try{
            Container c;
            if(mode==4){
                Container bad=new Unsafe(inv);
                check(!Transfer.collectable(bad)&&!Transfer.filtered(bad,owned(p,bad,10),f.policy),"unsafe wrapper");
                c=new Crate(inv);
            }else if(mode==0)c=new ContainerChest(inv,new InventoryBasic("131",true,27));
            else if(mode==1)c=(Container)Class.forName("ganymedes01.etfuturum.inventory.ContainerChestGeneric").getConstructor(IInventory.class,IInventory.class).newInstance(inv,new InventoryBasic("silver",true,72));
            else if(mode==2){
                Class<?> tile=Class.forName("com.glodblock.github.common.tile.TileIngredientBuffer");
                Object buffer=tile.getConstructor().newInstance();
                ((net.minecraft.tileentity.TileEntity)buffer).func_145834_a(p.field_70170_p);
                c=(Container)Class.forName("com.glodblock.github.client.gui.container.ContainerIngredientBuffer").getConstructor(InventoryPlayer.class,tile).newInstance(inv,buffer);
            }else{
                c=(Container)Class.forName("baubles.common.container.ContainerPlayerExpanded").getConstructor(InventoryPlayer.class,boolean.class,EntityPlayer.class).newInstance(inv,true,p);
                p.field_71070_bA=c;
                java.util.List<Slot> rings=new java.util.ArrayList<>();
                for(Slot s:PlayerSlots.slots(c))if(s.getClass().getName().endsWith("SlotBauble")&&s.getClass().getMethod("getSlotType").invoke(s).toString().toLowerCase().contains("ring"))rings.add(s);
                check(rings.size()>=2,"ring count "+rings.size());
                int first=ServerLocks.index(p,c,rings.get(0)),second=ServerLocks.index(p,c,rings.get(1));
                f.bits=PlayerSlots.bit(first);
                check(first>=96&&second>=96&&first!=second&&f.locked(first)&&!f.locked(second),"rings "+first+"/"+second);
                ItemStack ring=null;
                for(Object o:(Iterable<?>)net.minecraft.item.Item.field_150901_e){
                    if(!o.getClass().getSimpleName().toLowerCase().contains("ring")||!Class.forName("baubles.api.IBauble").isInstance(o))continue;
                    ItemStack value=new ItemStack((net.minecraft.item.Item)o);
                    if(rings.get(0).func_75214_a(value)&&rings.get(1).func_75214_a(value)){ring=value;break;}
                }
                check(ring!=null,"ring fixture");
                for(int n=0;n<2;n++){
                    f.bits=PlayerSlots.bit(n==0?first:second);
                    inv.func_70299_a(11,ring.func_77946_l());
                    check(Transfer.filtered(c,rings.get(n),f.policy),"ring route");
                    InventoryOperation.click(c,owned(p,c,11).field_75222_d,0,1,p);
                    check(!rings.get(n).func_75216_d()&&rings.get(1-n).func_75216_d()&&inv.func_70301_a(11)==null,"ring shift "+n+" "+ring);
                    rings.get(1-n).func_75215_d(null);
                }
                System.out.println("NFI_131 rings "+first+"/"+second+" PASS");return;
            }
            p.field_71070_bA=c;
            Slot target=null;
            for(Slot s:PlayerSlots.slots(c))if(ServerLocks.index(p,c,s)<0&&s.func_75214_a(stack(1))&&s.func_82869_a(p)){
                target=s;break;
            }
            check(target!=null,"no target "+mode);
            int id=target.field_75222_d;
            if(mode==0){
                f.bits=1;f.policy.change(0,Policy.Action.SWAP,1);
                inv.func_70299_a(0,stack(16));target.func_75215_d(new ItemStack(Items.field_151042_j,32));
                InventoryOperation.click(c,id,0,2,p);
                check(count(target.func_75211_c())==16&&count(inv.func_70301_a(0))==32,"exchange");
                System.out.println("NFI_131 chest swap PASS");empty(inv);
                f.policy.reset(0);
            }
            f.bits=1L<<10;
            inv.func_70299_a(10,stack(1));inv.func_70299_a(11,stack(31));target.func_75215_d(stack(32));
            check(Transfer.collectable(c),"collect route "+c);
            check(Transfer.filtered(c,owned(p,c,10),f.policy),"shift route "+c);
            inv.func_70437_b(stack(1));inv.func_70299_a(11,stack(30));
            InventoryOperation.click(c,owned(p,c,12).field_75222_d,0,6,p);
            check(count(inv.func_70445_o())==63&&count(inv.func_70301_a(10))==1,"collect "+mode+" "+inv.func_70445_o());
            inv.func_70437_b(null);target.func_75215_d(stack(32));
            InventoryOperation.click(c,id,0,1,p);
            int total=0;for(int i=0;i<36;i++)total+=count(inv.func_70301_a(i));
            check(total==33&&count(target.func_75211_c())==0&&count(inv.func_70301_a(10))==1,"shift "+mode+" "+total);
            System.out.println("NFI_131 "+c.getClass().getSimpleName()+" double 63 shift 32 PASS");
        }finally{f.bits=saved;p.field_71070_bA=prev;inv.func_70437_b(null);empty(inv);}
    }
    static void cases(EntityPlayerMP p)throws Exception{
        InventoryPlayer inv=p.field_71071_by;
        ServerLocks f=ServerLocks.state(p.field_71135_a);
        check(f!=null&&f.locked(10)&&!f.locked(9),"burst synced");
        f.policy.tier=1;
        try{extra(p,f);}catch(Throwable e){fail102(e);}
        for(int k=0;k<5;k++)try{repro(p,f,k);}catch(Throwable e){fail102(e);}
        try{bottom(p,f);}catch(Throwable ex){fail102(ex);}
        try{
            empty(inv);
            inv.func_70299_a(10,stack(7));inv.func_70299_a(1,new ItemStack(Items.field_151046_w,1));
            Class<?> swap=Class.forName("com.cleanroommc.bogosorter.common.network.CHotbarSwap");
            java.lang.reflect.Method exec=swap.getMethod("executeServer",net.minecraft.network.NetHandlerPlayServer.class);
            for(int[] pair:new int[][]{{1,10},{10,1},{1,9}}){
                inv.func_70299_a(9,stack(3));
                exec.invoke(swap.getConstructor(int.class,int.class).newInstance(pair[0],pair[1]),p.field_71135_a);
                check(count(inv.func_70301_a(10))==7&&count(inv.func_70301_a(1))==(pair[1]==9?3:1),"swap protected endpoints");
            }
            System.out.println("NFI_110 Bogo hotbar PASS");
        }catch(Throwable ex){fail102(ex);}
        try{
            for(boolean mainFirst:new boolean[]{true,false}){
                empty(inv);
                for(int i=0;i<36;i++)inv.func_70299_a(i,stack(64));
                inv.func_70299_a(10,stack(7));inv.func_70299_a(11,stack(62));
                Object view=Class.forName("appeng.util.inv.AdaptorPlayerInventory").getConstructor(IInventory.class,boolean.class).newInstance(inv,mainFirst);
                Class<?> type=Class.forName("appeng.util.inv.AdaptorIInventory");
                Object adapter=type.getConstructor(IInventory.class).newInstance(view);
                for(String action:new String[]{"simulateAdd","addItems","simulateAdd","addItems"}){
                    int old=count(inv.func_70301_a(11));
                    ItemStack rest=(ItemStack)type.getMethod(action,ItemStack.class).invoke(adapter,stack(5));
                    check(count(rest)==5-(64-old)&&count(inv.func_70301_a(10))==7,"AE capacity "+mainFirst+action+" "+rest);
                    check(count(inv.func_70301_a(11))==(action.equals("simulateAdd")?old:64),"AE mutation");
                }
                empty(inv);inv.func_70299_a(10,stack(7));inv.func_70299_a(11,stack(3));
                for(String action:new String[]{"simulateRemove","removeItems"}){
                    java.lang.reflect.Method remove=type.getMethod(action,int.class,ItemStack.class,Class.forName("appeng.util.inv.IInventoryDestination"));
                    ItemStack removed=(ItemStack)remove.invoke(adapter,5,stack(1),null);
                    check(count(removed)==3&&count(inv.func_70301_a(10))==7,"AE outbound "+action+" "+removed);
                    check(count(inv.func_70301_a(11))==(action.equals("simulateRemove")?3:0),"AE extracted");
                }
                System.out.println("NFI_120 AE outbound PASS mainFirst="+mainFirst);
            }
            System.out.println("NFI_110 AE inbound PASS");
            Class<?> mode=Class.forName("appeng.api.config.Actionable");
            for(String name:new String[]{"appeng.core.sync.packets.PacketNEIRecipe","net.p455w0rd.wirelesscraftingterminal.core.sync.packets.PacketNEIRecipe"}){
                Class<?> packet=Class.forName(name);
                Object request=packet.getConstructor(net.minecraft.nbt.NBTTagCompound.class).newInstance(new net.minecraft.nbt.NBTTagCompound());
                java.lang.reflect.Method take=packet.getDeclaredMethod("extractItemFromPlayerInventory",EntityPlayer.class,mode,ItemStack.class);
                take.setAccessible(true);
                for(int tier=0;tier<2;tier++){
                    f.policy.tier=tier;
                    empty(inv);inv.func_70299_a(10,stack(7));
                    Object real=mode.getField("MODULATE").get(null);
                    check(take.invoke(request,p,real,stack(1))==null&&count(inv.func_70301_a(10))==7,"CRAFT protected");
                    inv.func_70299_a(11,stack(1));
                    check(count((ItemStack)take.invoke(request,p,real,stack(1)))==1&&count(inv.func_70301_a(10))==7&&count(inv.func_70301_a(11))==0,"CRAFT unlocked");
                    f.policy.change(10,Policy.Action.CRAFT,1);
                    try{check(count((ItemStack)take.invoke(request,p,real,stack(1)))==1&&count(inv.func_70301_a(10))==6,"CRAFT explicit "+name+" tier="+tier+" left="+inv.func_70301_a(10));}
                    finally{f.policy.reset(10);}
                    if(tier==1)check(inv.func_70298_a(10,1)==null&&count(inv.func_70301_a(10))==6,"CRAFT permission leaked");
                }
                System.out.println("NFI_130 recipe source PASS "+name);
            }
        }catch(Throwable ex){fail102(ex);}
        check(InventoryHooks.shortcut(null,p,p.field_71070_bA)==null,"nullable target");
        System.out.println("NFI_102 burst and null list PASS");
        Container old=p.field_71070_bA;
        try{
            for(boolean same:new boolean[]{true,false}){
                empty(inv);inv.func_70299_a(9,stack(2));inv.func_70299_a(10,stack(7));inv.func_70299_a(11,new ItemStack(Items.field_151046_w,1));
                InventoryBasic box=new InventoryBasic("Chest",true,27);
                ContainerChest c=new ContainerChest(inv,box);
                p.field_71070_bA=c;
                all(p,c,owned(p,c,9),same);
                System.out.println("NFI_102 chest same="+same+" left="+inv.func_70301_a(9)+" lock="+inv.func_70301_a(10)+" diff="+inv.func_70301_a(11)+" dest="+box.func_70301_a(0));
                check(inv.func_70301_a(9)==null&&count(inv.func_70301_a(10))==7&&count(inv.func_70301_a(11))==(same?1:0),"Bogo source");
                check(count(box.func_70301_a(0))==2,"Bogo total");
                all(p,c,c.func_75139_a(0),same);
                check(box.func_70301_a(0)==null&&count(inv.func_70301_a(10))==7,"Bogo inbound");
            }
            System.out.println("NFI_102 Bogo both directions all/same PASS");
        }catch(Throwable ex){fail102(ex);}finally{p.field_71070_bA=old;}
        try{
            empty(inv);
            inv.func_70299_a(10,stack(7));
            Container alt=(Container)Class.forName("de.eydamos.backpack.inventory.container.ContainerAdvanced").getConstructor().newInstance();
            p.field_71070_bA=alt;
            for(int i=10;i<=11;i++)alt.getClass().getMethod("addSlot",Slot.class).invoke(alt,new Slot(inv,i,0,0));
            java.lang.reflect.Method merge=alt.getClass().getDeclaredMethod("func_75135_a",ItemStack.class,int.class,int.class,boolean.class);
            merge.setAccessible(true);
            ItemStack cargo=stack(5);
            check(Transfer.filtered(alt,alt.func_75139_a(0),f.policy),"second bag route");
            merge.invoke(alt,cargo,0,2,false);
            check(count(inv.func_70301_a(10))==7&&count(inv.func_70301_a(11))==5&&count(cargo)==0,"second bag conservation");
            System.out.println("NFI_102 Backpack custom merge PASS");
        }catch(Throwable ex){fail102(ex);}finally{p.field_71070_bA=old;}
        try{
            empty(inv);
            for(int i=0;i<80;i++)all(p,old,owned(p,old,9),false);
            System.out.println("NFI_102 no target 80 PASS");
        }catch(Throwable ex){fail102(ex);}
        try{
            net.minecraft.item.Item item=null;
            for(Object o:(Iterable<?>)(Object)net.minecraft.item.Item.field_150901_e)
                if(o.getClass().getSimpleName().equals("ItemIchorPouch"))item=(net.minecraft.item.Item)o;
            check(item!=null,"pouch item");
            for(int b=0;b<2;b++){
                empty(inv);
                ItemStack pouch=new ItemStack(item);inv.func_70299_a(0,pouch);
                inv.func_70299_a(10,stack(7));
                Container c=(Container)Class.forName("thaumic.tinkerer.common.block.tile.container.kami.ContainerIchorPouch")
                    .getConstructor(EntityPlayer.class,ItemStack.class).newInstance(p,pouch);
                p.field_71070_bA=c;
                Slot src=c.func_75139_a(0);
                src.func_75215_d(stack(5));
                check(Transfer.filtered(c,owned(p,c,10),f.policy),"routed "+c);
                check(!ServerLocks.packet(p.field_71135_a,new C0EPacketClickWindow(c.field_75152_c,0,b,1,null,(short)1)),"pouch allowed");
                c.func_75144_a(0,b,1,p);
                int total=0;
                for(int i=1;i<36;i++)total+=count(inv.func_70301_a(i));
                System.out.println("NFI_102 pouch "+b+" lock="+inv.func_70301_a(10)+" total="+total+" src="+src.func_75211_c());
                check(count(inv.func_70301_a(10))==7&&total==12&&src.func_75211_c()==null,"pouch transfer");
            }
            System.out.println("NFI_102 IchorPouch Shift left/right PASS");
        }catch(Throwable ex){fail102(ex);}finally{p.field_71070_bA=old;}
        try{
            empty(inv);
            Class<?> bar=Class.forName("appeng.container.slot.SlotPlayerInv");
            Slot[] slots=new Slot[3];
            for(int i=0;i<3;i++){
                slots[i]=(Slot)bar.getConstructor(IInventory.class,int.class,int.class,int.class).newInstance(inv,i+9,0,0);
                inv.func_70299_a(i+9,i==2?new ItemStack(Items.field_151046_w,1):stack(7));
            }
            AeRegion c=new AeRegion(slots);p.field_71070_bA=c;
            all(p,c,slots[0],true);check(c.moved==1,"AE same "+c.moved);
            c.moved=0;all(p,c,slots[0],false);check(c.moved==5,"AE group "+c.moved);
            Class<?> pins=Class.forName("com.cleanroommc.bogosorter.common.PinnedSlots");
            java.lang.reflect.Method toggle=pins.getMethod("toggle",EntityPlayer.class,int.class);
            toggle.invoke(null,p,11);
            try{
                c.moved=0;all(p,c,slots[0],false);check(c.moved==1,"preserve player pin "+c.moved);
            }finally{toggle.invoke(null,p,11);}
            System.out.println("NFI_110 AE user pin PASS");
            System.out.println("NFI_102 AE Bogo all/same PASS");
        }catch(Throwable ex){fail102(ex);}finally{p.field_71070_bA=old;}
        empty(inv);inv.func_70299_a(10,stack(7));inv.func_70299_a(9,stack(2));
        p.func_71120_a(old);
    }
    public static class AeRegion extends AeTest{
        public static final boolean nfi151$region=true;
        AeRegion(Slot[] s){super(s);}
    }
    int gx,gy,gz;
    void install(EntityPlayerMP p,boolean bus)throws Exception{
        World w=p.field_70170_p;
        gx=(int)Math.floor(p.field_70165_t)+(bus?2:-2);gy=(int)Math.floor(p.field_70163_u);gz=(int)Math.floor(p.field_70161_v);
        Class<?> list=Class.forName("gregtech.api.enums.ItemList");
        Object it=list.getField(bus?"Hatch_Input_Bus_IV":"Machine_LV_Electrolyzer").get(null);
        ItemStack machine=(ItemStack)list.getMethod("get",long.class,Object[].class).invoke(it,1L,new Object[0]);
        w.func_147465_d(gx,gy-1,gz,net.minecraft.init.Blocks.field_150348_b,0,3);
        check(machine.func_77943_a(p,w,gx,gy-1,gz,1,0.5f,1,0.5f),"machine placement "+machine);
        System.out.println("NFI_102 placed "+w.func_147439_a(gx,gy,gz));
    }
    static void modified(Minecraft mc,Slot s,int key,int b)throws Exception{
        Class<?> k=Class.forName("org.lwjglx.input.Keyboard");
        java.lang.reflect.Field f=k.getDeclaredField("sdlKeyPressedArray");f.setAccessible(true);
        Object original=f.get(null);
        java.nio.ByteBuffer keys=java.nio.ByteBuffer.allocate(1024);
        java.lang.reflect.Method code=Class.forName("org.lwjglx.input.KeyCodes").getDeclaredMethod("lwjglToSdlScancode",int.class);code.setAccessible(true);
        keys.put((Integer)code.invoke(null,key),(byte)1);
        f.set(null,keys);
        try{queue(mc,s,b,true);queue(mc,s,b,false);}
        finally{f.set(null,original);}
    }
    static void portable(EntityPlayerMP p)throws Exception{
        InventoryPlayer inv=p.field_71071_by;
        empty(inv);
        net.minecraft.item.Item item=null;
        for(Object o:(Iterable<?>)(Object)net.minecraft.item.Item.field_150901_e)
            if(o.getClass().getSimpleName().equals("ToolPortableCell"))item=(net.minecraft.item.Item)o;
        check(item!=null,"cell item");
        ItemStack cell=new ItemStack(item);
        item.getClass().getMethod("injectAEPower",ItemStack.class,double.class).invoke(item,cell,100000.0);
        check(inv.field_70461_c!=1,"held cell index");
        inv.func_70299_a(1,stack(4));
        inv.func_70299_a(inv.field_70461_c,cell);
        inv.func_70299_a(9,stack(2));inv.func_70299_a(10,stack(7));inv.func_70299_a(11,new ItemStack(Items.field_151046_w,1));
        p.func_71120_a(p.field_71070_bA);
        System.out.println("NFI_102 charged "+cell+" "+item.getClass().getMethod("getAECurrentPower",ItemStack.class).invoke(item,cell));
    }
    static long stored(EntityPlayerMP p)throws Exception{
        InventoryPlayer inv=p.field_71071_by;
        ItemStack cell=inv.func_70301_a(inv.field_70461_c);
        Object viewer=cell.func_77973_b().getClass().getMethod("getGuiObject",ItemStack.class,World.class,EntityPlayer.class,int.class,int.class,int.class)
            .invoke(cell.func_77973_b(),cell,p.field_70170_p,p,inv.field_70461_c,0,0);
        long sum=0;
        for(Object o:(Iterable<?>)viewer.getClass().getMethod("getStorageList").invoke(viewer))
            sum+=(Long)Class.forName("appeng.api.storage.data.IAEStack").getMethod("getStackSize").invoke(o);
        return sum;
    }
    void portableTest(Minecraft mc,int t)throws Exception{
        if(t==8 && awaiting(player().field_71070_bA==player().field_71069_bz&&mc.field_71439_g.field_71070_bA==mc.field_71439_g.field_71069_bz,"machine closed "+mc.field_71462_r+" "+player().field_71070_bA))return;
        if(t==10)Entry.schedule(()->{try{portable(player());}catch(Throwable ex){fail102(ex);}});
        if(t==26){
            InventoryPlayer inv=mc.field_71439_g.field_71071_by;
            ItemStack cell=inv.func_70301_a(inv.field_70461_c);
            if(awaiting(cell!=null&&cell.func_77973_b().getClass().getSimpleName().equals("ToolPortableCell")
                &&count(inv.func_70301_a(11))==1,"cell inventory sync"))return;
            mc.field_71442_b.func_78769_a(mc.field_71439_g,mc.field_71441_e,cell);
        }
        if(t==55||t==83||t==110){
            Container c=mc.field_71439_g.field_71070_bA;
            InventoryPlayer inv=mc.field_71439_g.field_71071_by;
            if(t==55 && awaiting(c.getClass().getSimpleName().equals("ContainerMEPortableCell"),"AE window "+c+" GUI "+mc.field_71462_r+" server "+player().field_71070_bA))return;
            System.out.println("NFI_102 terminal "+t+" "+c.getClass().getName()+" "+inv.func_70301_a(9)+" "+inv.func_70301_a(10)+" "+inv.func_70301_a(11)+" cell="+stored(player()));
            check(c.getClass().getSimpleName().equals("ContainerMEPortableCell"),"open AE");
            if(t==55)modified(mc,find(c,9),57,1);
            if(t==83){
                check(inv.func_70301_a(9)==null&&count(inv.func_70301_a(10))==7&&count(inv.func_70301_a(11))==1&&stored(player())==2,"AE right total");
                modified(mc,find(c,11),57,0);
            }
            if(t==110){
                check(inv.func_70301_a(9)==null&&count(inv.func_70301_a(10))==7&&inv.func_70301_a(11)==null&&stored(player())==3,"AE left total");
                check(count(player().field_71071_by.func_70301_a(10))==7,"AE lock server");
                System.out.println("NFI_102 charged AE2 Space left/right PASS");
                ClickGuard.active.set(10,false);ClickGuard.active.set(1,true);
            }
        }
        if(t==127){
            ServerLocks state=ServerLocks.state(player().field_71135_a);
            if(awaiting(state.locked(1)&&!state.locked(10),"lock handover"))return;
            modified(mc,find(mc.field_71439_g.field_71070_bA,10),57,0);
        }
        if(t==155){
            if(awaiting(stored(player())==10&&mc.field_71439_g.field_71071_by.func_70301_a(10)==null,"AE cross group "+stored(player())))return;
            System.out.println("NFI_102 AE other row cell="+stored(player()));
            for(InventoryPlayer inv:new InventoryPlayer[]{player().field_71071_by,mc.field_71439_g.field_71071_by}){
                check(inv.func_70445_o()==null&&count(inv.func_70301_a(1))==4,"AE hotbar and cursor");
                check(stored(player())==10&&inv.func_70301_a(10)==null,"AE other row "+inv.func_70301_a(10));
            }
            System.out.println("NFI_110 AE cross group PASS");
            mc.field_71439_g.func_71053_j();next(47);
        }
    }
    void draft130(Minecraft mc)throws Exception{
        Policy initial=new Policy();initial.from(Policy.client);
        NeoFavoriteItemsConfigScreen gui=new NeoFavoriteItemsConfigScreen(10);
        mc.func_147108_a(gui);
        Class<?> type=gui.getClass();
        java.lang.reflect.Method scope=type.getDeclaredMethod("switchScope",int.class);
        java.lang.reflect.Method mark=type.getDeclaredMethod("markPolicy"),apply=type.getDeclaredMethod("applyDraft");
        scope.setAccessible(true);mark.setAccessible(true);apply.setAccessible(true);
        Policy draft=(Policy)prop(gui,"protection");
        scope.invoke(gui,-1);
        draft.change(-1,Policy.Action.SWAP,1);mark.invoke(gui);
        scope.invoke(gui,10);
        check(draft.allow(10,Policy.Action.SWAP),"inherits draft");
        draft.change(10,Policy.Action.SWAP,2);mark.invoke(gui);
        Policy.client.change(11,Policy.Action.DROP,1);
        apply.invoke(gui);
        check(Policy.client.allow(-1,Policy.Action.SWAP)&&!Policy.client.allow(10,Policy.Action.SWAP)&&Policy.client.allow(11,Policy.Action.DROP),"merged scopes");
        check(Vault.read(Vault.local(ClickGuard.active.favorites.scope())).policy.same(Policy.client),"merged on disk");
        draft.change(10,Policy.Action.DROP,1);mark.invoke(gui);
        mc.func_147108_a(null);
        check(!Policy.client.allow(10,Policy.Action.DROP),"discard after apply");
        Nfi.commit(initial);
        System.out.println("NFI_130 merged scopes PASS");
    }
    void regress(Minecraft mc,int t)throws Exception{
        Nfi n=ClickGuard.active;
        if(stage==39){
            if(t==2){draft130(mc);mc.func_147108_a(new GuiInventory(mc.field_71439_g));}
            if(t==6){
                if(awaiting(ServerLocks.state(player().field_71135_a)!=null,"initial sync"))return;
                java.lang.reflect.Field revision=Nfi.class.getDeclaredField("revision");revision.setAccessible(true);
                // Simulate a missing message, using the normal transport and server reply.
                revision.setLong(n,revision.getLong(n)+1);
                n.set(11,true);
            }
            if(t==18){
                ServerLocks state=ServerLocks.state(player().field_71135_a);
                if(awaiting(!n.favorites.locked(11)&&!state.locked(11)&&((Long)prop(n,"revision"))==state.revision,"repair"))return;
                check(!n.favorites.locked(10),"baseline");
                System.out.println("NFI_120 resync PASS");
                next(40);
            }
            return;
        }
        if(stage==40){
            if(t==5){
                HudPositions.live.begin(mc.field_71439_g.field_71071_by.field_70462_a,320,240);
                new net.minecraft.client.renderer.entity.RenderItem().func_82406_b(mc.field_71466_p,mc.func_110434_K(),
                    mc.field_71439_g.field_71071_by.func_70301_a(0),51,112);
                HudPositions.live.finish();
                check(HudPositions.live.x(0)==51&&HudPositions.live.y(0)==112,"HUD render hook");
                System.out.println("NFI_120 HUD PASS");
                Slot s=find(mc.field_71439_g.field_71070_bA,10);
                net.minecraft.client.gui.inventory.GuiContainer g=(net.minecraft.client.gui.inventory.GuiContainer)mc.field_71462_r;
                int x=field(g,"field_147003_i")+s.field_75223_e+8,y=field(g,"field_147009_r")+s.field_75221_f+8;
                Class<?> type=Class.forName(Nfi.class.getName()+"$Input");
                java.lang.reflect.Constructor<?> ctor=type.getDeclaredConstructor();ctor.setAccessible(true);
                for(int i=0;i<81;i++){
                    for(boolean down:new boolean[]{true,false})n.pointer((cpw.mods.fml.common.eventhandler.Event)ctor.newInstance(),g,x,y,0,down,true,false,false,false);
                    check(n.favorites.locked(10)==(i%2==0),"rapid toggle "+i);
                }
                mc.field_71439_g.func_71053_j();
            }
            if(t==22){
                if(awaiting(ServerLocks.state(player().field_71135_a).locked(10),"burst ack"))return;
                next(41);
                Entry.schedule(()->{try{cases(player());}catch(Throwable ex){fail102(ex);}next(45);});
            }
            return;
        }
        if(stage==46){portableTest(mc,t);return;}
        if(stage==47){
            Container c=mc.field_71439_g.field_71070_bA;
            InventoryPlayer inv=mc.field_71439_g.field_71071_by;
            ServerLocks state=ServerLocks.state(player().field_71135_a);
            if(t==8||t==17||t==24||t==32||t==42||t==52||t==62||t==74){
                InventoryPlayer server=player().field_71071_by;
                if(deadline==0)System.out.println("NFI_110 follow "+t+" bits="+state.bits+"/"+n.favorites.bits+
                    " client 1/2/10/12/cursor="+inv.func_70301_a(1)+" "+inv.func_70301_a(2)+" "+inv.func_70301_a(10)+" "+inv.func_70301_a(12)+" "+inv.func_70445_o()+
                    " server="+server.func_70301_a(1)+" "+server.func_70301_a(2)+" "+server.func_70301_a(10)+" "+server.func_70301_a(12)+" "+server.func_70445_o());
            }
            if(t==8){
                if(awaiting(player().field_71070_bA==player().field_71069_bz&&c==mc.field_71439_g.field_71069_bz,"AE closed"))return;
                mc.func_147108_a(new GuiInventory(mc.field_71439_g));
                check(Rules.local().slotBehavior.moveBehavior.name().equals("STAY_AT_POSITION"),"default fixed");
                Rules.local().slotBehavior.moveBehavior=mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior.FOLLOW_ITEM;
                Policy.client.change(1,Policy.Action.LEFT,1);
                Policy.client.change(1,Policy.Action.RIGHT,1);
                Policy.client.change(1,Policy.Action.SWAP,1);
                Policy.client.change(1,Policy.Action.SHIFT,1);
                Policy.client.change(1,Policy.Action.MEMORY,1);
                Policy.client.remembers(1,inv.func_70301_a(1));
                n.sync();
            }
            if(t==17){
                if(awaiting(state.policy.allow(1,Policy.Action.LEFT),"follow config"))return;
                // After a Bogo shortcut the next ordinary GUI event restores canTakeStack.
                // Exercise that event instead of issuing a raw click with stale key state.
                if(n.sorting.available()){
                    press(mc,find(c,1),1,2,2);
                    check(find(c,1).func_82869_a(mc.field_71439_g),"Bogo ordinary input restored");
                }else mc.field_71442_b.func_78753_a(0,37,1,0,mc.field_71439_g);
            }
            if(t==24){
                if(awaiting(count(player().field_71071_by.func_70445_o())==2&&count(inv.func_70445_o())==2,"split cursor"))return;
                check(count(inv.func_70301_a(1))==2&&state.locked(1)&&n.favorites.locked(1),"split stays");
                mc.field_71442_b.func_78753_a(0,12,0,0,mc.field_71439_g);
            }
            if(t==32){
                if(awaiting(count(inv.func_70301_a(12))==2&&count(player().field_71071_by.func_70301_a(12))==2,"split placed"))return;
                mc.field_71442_b.func_78753_a(0,37,0,0,mc.field_71439_g);
            }
            if(t==42){
                if(awaiting(!state.locked(1)&&!n.favorites.locked(1)&&count(inv.func_70445_o())==2,"cursor follow "+state.bits+" "+n.favorites.bits))return;
                java.lang.reflect.Field pending=FavoriteMove.class.getDeclaredField("carried");
                pending.setAccessible(true);
                java.util.Map<?,?> marks=(java.util.Map<?,?>)pending.get(null);
                check(marks.containsKey(player())&&!marks.containsKey(mc.field_71439_g),"cursor side isolation");
                FavoriteMove.clear(mc.field_71439_g);
                check(marks.containsKey(player()),"predicted client clear");
                System.out.println("NFI_120 cursor isolation PASS sharedEntityId="+player().equals(mc.field_71439_g));
                mc.field_71442_b.func_78753_a(0,10,0,0,mc.field_71439_g);
            }
            if(t==52){
                if(awaiting(state.locked(10)&&n.favorites.locked(10)&&count(inv.func_70301_a(10))==2&&inv.func_70445_o()==null,"replace follow"))return;
                check(find(c,10).func_82869_a(mc.field_71439_g),"swap source accessible");
                check(Policy.client.memory[10]!=null&&state.policy.allow(10,Policy.Action.SWAP),"follow settings");
                mc.field_71442_b.func_78753_a(0,10,2,2,mc.field_71439_g);
            }
            if(t==62){

                if(awaiting(state.locked(2)&&n.favorites.locked(2)&&!state.locked(10)&&count(inv.func_70301_a(2))==2&&count(player().field_71071_by.func_70301_a(2))==2&&inv.func_70301_a(10)==null,"swap follow"))return;
                mc.field_71442_b.func_78753_a(0,38,0,1,mc.field_71439_g);
            }
            if(t==74){
                if(awaiting(state.locked(12)&&n.favorites.locked(12)&&count(inv.func_70301_a(12))==4,"shift follow "+state.bits))return;
                check(!state.locked(2)&&count(inv.func_70301_a(12))==4&&count(player().field_71071_by.func_70301_a(12))==4
                    &&inv.func_70445_o()==null&&player().field_71071_by.func_70445_o()==null&&state.policy.memory[12]!=null,"shift conservation");
                Rules.local().slotBehavior.moveBehavior=mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior.STAY_AT_POSITION;
                n.set(12,false);
                mc.field_71439_g.func_71053_j();
                System.out.println("NFI_110 follow PASS");
                if(Boolean.getBoolean("probe.follow")){done(mc);return;}
                next(44);
            }
            return;
        }
        if(stage==41)return;
        if(stage==45){
            if(t==8)Entry.schedule(()->{
                EntityPlayerMP p=player();p.field_71071_by.func_70299_a(11,new ItemStack(Items.field_151046_w,1));
                p.func_71007_a(new InventoryBasic("Test",true,27));
            });
            if(t==30||t==50||t==70){
                System.out.println("NFI_102 chest key "+t+" inv9="+mc.field_71439_g.field_71071_by.func_70301_a(9)+" inv11="+mc.field_71439_g.field_71071_by.func_70301_a(11)+" dest="+mc.field_71439_g.field_71070_bA.func_75139_a(0).func_75211_c());
                try{
                    Container current=mc.field_71439_g.field_71070_bA;
                    check(current instanceof ContainerChest,"real chest");
                    if(t==30)modified(mc,find(current,9),57,1);
                    if(t==50){
                        check(count(find(current,10).func_75211_c())==7&&find(current,9).func_75211_c()==null&&count(find(current,11).func_75211_c())==1&&count(current.func_75139_a(0).func_75211_c())==2,"space right");
                        modified(mc,find(current,11),57,0);
                    }
                    if(t==70){
                        check(count(find(current,10).func_75211_c())==7&&find(current,11).func_75211_c()==null&&count(current.func_75139_a(1).func_75211_c())==1,"space left");
                        System.out.println("NFI_102 real Space left/right PASS");
                    }
                }catch(Throwable ex){fail102(ex);}
            }
            if(t==78)mc.field_71439_g.func_71053_j();
            if(t==88)Entry.schedule(()->{
                EntityPlayerMP p=player();empty(p.field_71071_by);p.field_71071_by.func_70299_a(9,stack(2));p.field_71071_by.func_70299_a(10,stack(7));
                p.func_71120_a(p.field_71070_bA);next(Boolean.getBoolean("probe.binnie")?48:42);
            });
            return;
        }
        if(stage==48){
            if(t==6)Entry.schedule(()->{
                try{
                    EntityPlayerMP p=player();World w=p.field_70170_p;
                    gx=(int)Math.floor(p.field_70165_t);gy=(int)Math.floor(p.field_70163_u);gz=(int)Math.floor(p.field_70161_v)+2;
                    Class<?> k=Class.forName("binnie.core.machines.storage.Compartment");
                    java.lang.reflect.Method get=k.getDeclaredMethod("get",int.class);get.setAccessible(true);
                    ItemStack box=(ItemStack)get.invoke(k.getEnumConstants()[5],1);
                    w.func_147465_d(gx,gy-1,gz,net.minecraft.init.Blocks.field_150348_b,0,3);
                    check(box.func_77943_a(p,w,gx,gy-1,gz,1,0.5f,1,0.5f),"place "+box);
                }catch(Throwable e){fail102(e);}
            });
            if(t==28)Entry.schedule(()->{
                EntityPlayerMP p=player();World w=p.field_70170_p;
                System.out.println("NFI_131 Binnie open "+w.func_147439_a(gx,gy,gz).func_149727_a(w,gx,gy,gz,p,1,.5f,1,.5f));
            });
            if(t==67){
                System.out.println("NFI_131 Binnie GUI "+mc.field_71462_r+" locked="+n.favorites.locked(10));
                net.minecraft.util.ScreenShotHelper.func_148260_a(new java.io.File("."),mc.field_71443_c,mc.field_71440_d,mc.func_147110_a());
            }
            if(t==78)mc.field_71439_g.func_71053_j();
            if(t==93){if(awaiting(player().field_71070_bA==player().field_71069_bz,"binnie closed"))return;next(42);}
            return;
        }
        if(stage==42||stage==43){
            boolean bus=stage==42;
            if(t==6)Entry.schedule(()->{try{install(player(),bus);}catch(Throwable ex){fail102(ex);}});
            if(t==40)Entry.schedule(()->{
                EntityPlayerMP p=player();World w=p.field_70170_p;
                boolean opened=w.func_147439_a(gx,gy,gz).func_149727_a(w,gx,gy,gz,p,1,0.5f,1,0.5f);
                System.out.println("NFI_102 opening "+opened+" "+p.field_71070_bA.getClass());
            });
            if(t==68){
                Container c=mc.field_71439_g.field_71070_bA;
                if(awaiting(c!=mc.field_71439_g.field_71069_bz&&mc.field_71462_r instanceof net.minecraft.client.gui.inventory.GuiContainer
                    &&player().field_71070_bA.field_75152_c==c.field_75152_c,"machine open both ends"))return;
                try{
                    System.out.println("NFI_102 machine="+bus+" gui="+mc.field_71462_r+" container="+c+" n="+c.field_75151_b.size());
                    check(c!=mc.field_71439_g.field_71069_bz,"open machine");
                    int mapped=0;
                    for(Slot s:PlayerSlots.slots(c)){
                        if(Nfi.index(s)>=0)mapped++;
                        if(s.field_75222_d==c.field_75151_b.size()-2)
                            System.out.println("NFI_102 slot "+s.getClass()+" handler="+s.getClass().getMethod("getItemHandler").invoke(s)+" id="+s.getSlotIndex()+" index="+Nfi.index(s)+" xy="+s.field_75223_e+","+s.field_75221_f);
                    }
                    check(mapped==36,"machine mapped "+mapped);
                    Slot lock=find(c,10),free=find(c,9);
                    for(int mode:new int[]{0,1,2,4,5}){
                        check(ClickGuard.window(c.field_75152_c,lock.field_75222_d,0,mode,mc.field_71439_g),"machine lock "+mode);
                        check(!ClickGuard.window(c.field_75152_c,free.field_75222_d,0,mode,mc.field_71439_g),"machine free "+mode);
                    }
                    check(Transfer.filtered(c,lock,Policy.client),"machine routing");
                    check(InventoryHooks.destinations(Arrays.asList(lock,free),stack(2)).size()==1,"machine skip");
                    EntityPlayerMP p=player();
                    check(ServerLocks.index(p,p.field_71070_bA,p.field_71070_bA.func_75139_a(lock.field_75222_d))==10,"server machine lock");
                    net.minecraft.util.ScreenShotHelper.func_148260_a(new java.io.File("."),mc.field_71443_c,mc.field_71440_d,mc.func_147110_a());
                    press(mc,lock,0,7,0);
                    modified(mc,free,56,0);check(n.favorites.locked(9),"machine alt lock");
                    modified(mc,free,56,0);check(!n.favorites.locked(9),"machine alt unlock");
                }catch(Throwable ex){fail102(ex);}
            }
            if(t==82||t==96){
                Container c=mc.field_71439_g.field_71070_bA;
                Slot free=find(c,9);
                ServerLocks ack=ServerLocks.state(player().field_71135_a);
                if(awaiting(ack!=null&&ack.locked(10)&&!ack.locked(9)&&player().field_71070_bA.field_75152_c==c.field_75152_c
                    &&count(player().field_71071_by.func_70445_o())==(t==82?0:2),"machine lock and cursor before "+t))return;
                System.out.println("NFI_102 pre click "+t+" canTake="+free.func_82869_a(mc.field_71439_g)+" cursor="+mc.field_71439_g.field_71071_by.func_70445_o()+" server="+player().field_71071_by.func_70445_o());
                queue(mc,free,0,true);queue(mc,free,0,false);
            }
            if(t==90||t==104){
                Container c=mc.field_71439_g.field_71070_bA;
                int want=t==90?2:0;
                try{
                    check(count(find(c,10).func_75211_c())==7&&count(player().field_71071_by.func_70301_a(10))==7,"machine lock unchanged");
                    InventoryPlayer client=mc.field_71439_g.field_71071_by,server=player().field_71071_by;
                    if(awaiting(count(client.func_70445_o())==want&&count(server.func_70445_o())==want&&
                        count(client.func_70301_a(9))==2-want&&count(server.func_70301_a(9))==2-want,
                        "machine transfer "+want+" client="+client.func_70445_o()+" server="+server.func_70445_o()))return;
                    check(count(server.func_70301_a(9))+count(server.func_70445_o())==2,"machine conservation");
                    System.out.println("NFI_110 machine "+(bus?"bus":"electrolyzer")+" confirmed cursor="+want+" free="+(2-want)+" locked=7");
                    if(t==104)System.out.println("NFI_102 "+(bus?"IV Input Bus":"LV Electrolyzer")+" PASS");
                }catch(Throwable ex){fail102(ex);}
            }
            if(t==106){
                verifiedMachine=false;
                Entry.schedule(()->{try{collectMachine(player());}catch(Throwable e){fail102(e);}finally{verifiedMachine=true;}});
            }
            if(t==112){if(awaiting(verifiedMachine,"machine double"))return;mc.field_71439_g.func_71053_j();next(bus?43:46);}
            return;
        }
        if(stage==44&&t==10){
            n.set(10,false);
            System.out.println("NFI_102 RESULT errors="+issues);
            if(issues!=0){done(mc);return;}
            stage=0;
        }
    }

}
