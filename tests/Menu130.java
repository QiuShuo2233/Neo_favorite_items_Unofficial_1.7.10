package mycraft.yuyears.neofavoriteitems.legacy;
import appeng.api.AEApi;
import appeng.api.definitions.*;
import appeng.api.networking.*;
import appeng.api.networking.energy.IEnergyGrid;
import appeng.api.networking.crafting.ICraftingGrid;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.networking.security.PlayerSource;
import appeng.api.config.Actionable;
import appeng.api.storage.data.IAEItemStack;
import appeng.util.item.AEItemStack;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;


import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
import appeng.api.networking.crafting.*;
import net.p455w0rd.wirelesscraftingterminal.items.ItemWirelessCraftingTerminal;
import net.p455w0rd.wirelesscraftingterminal.core.sync.network.NetworkHandler;
import net.p455w0rd.wirelesscraftingterminal.core.sync.packets.PacketNEIRecipe;
@Mod(modid="nfi_menu130",name="NFI AE review",version="1")
public final class Menu130 {

    static int field(Object o,String name)throws Exception{
        java.lang.reflect.Field f=net.minecraft.client.gui.inventory.GuiContainer.class.getDeclaredField(name);
        f.setAccessible(true);return f.getInt(o);
    }
    static void toss(Minecraft mc,Slot slot,boolean all)throws Exception{
        net.minecraft.client.gui.GuiScreen g=mc.field_71462_r;
        int x=field(g,"field_147003_i")+slot.field_75223_e+8;
        int y=field(g,"field_147009_r")+slot.field_75221_f+8;
        Class<?> mouse=Class.forName("org.lwjglx.input.Mouse");
        for(String name:new String[]{"latestX","latestY","x","y"}){
            java.lang.reflect.Field f=mouse.getDeclaredField(name);f.setAccessible(true);
            f.setInt(null,name.toUpperCase(java.util.Locale.ROOT).endsWith("X")?x*mc.field_71443_c/g.field_146294_l:(g.field_146295_m-y-1)*mc.field_71440_d/g.field_146295_m);
        }

        g.func_73863_a(x,y,0f);
        java.lang.reflect.Field hover=net.minecraft.client.gui.inventory.GuiContainer.class.getDeclaredField("field_147006_u");
        hover.setAccessible(true);check(hover.get(g)==slot,"WCT hover "+slot.field_75222_d);
        Class<?> k=Class.forName("org.lwjglx.input.Keyboard");
        java.lang.reflect.Field f=k.getDeclaredField("sdlKeyPressedArray");f.setAccessible(true);
        Object original=f.get(null);
        java.nio.ByteBuffer keys=java.nio.ByteBuffer.allocate(1024);
        java.lang.reflect.Method code=Class.forName("org.lwjglx.input.KeyCodes").getDeclaredMethod("lwjglToSdlScancode",int.class);code.setAccessible(true);
        if(all)keys.put((Integer)code.invoke(null,29),(byte)1);
        f.set(null,keys);

        try{
            java.lang.reflect.Method key=net.minecraft.client.gui.GuiScreen.class.getDeclaredMethod("func_73869_a",char.class,int.class);
            key.setAccessible(true);key.invoke(g,'q',mc.field_71474_y.field_74316_C.func_151463_i());
        }finally{f.set(null,original);}
    }
    void dropTest(Minecraft mc,int tick)throws Exception{
        Container c=mc.field_71439_g.field_71070_bA;
        if(tick==660||tick==680||tick==700||tick==720){
            int index=tick<700?10:11;
            for(Slot slot:PlayerSlots.slots(c))if(Nfi.index(slot)==index){
                toss(mc,slot,tick==680||tick==720);return;
            }
            throw new AssertionError("missing WCT player slot "+index);
        }
        if(tick==675||tick==695||tick==715||tick==735){
            for(net.minecraft.entity.player.InventoryPlayer inv:new net.minecraft.entity.player.InventoryPlayer[]{mc.field_71439_g.field_71071_by,player().field_71071_by}){
                ItemStack a=inv.func_70301_a(10),b=inv.func_70301_a(11);
                check(a!=null&&a.field_77994_a==2&&a.func_77969_a(output)&&inv.func_70445_o()==null,"protected Q "+tick+" "+a);
                check((b==null?0:b.field_77994_a)==(tick==735?0:tick==715?2:3),"free Q "+tick+" "+b);
            }
            System.out.println("MENU130 Q check PASS "+tick);
            if(tick==735)stop=true;
        }
    }
    static int x,y,z;
    static IDefinitions defs;
    static void check(boolean value,String label){if(!value)throw new AssertionError(label);}
    static ItemStack stack(int n){return new ItemStack(net.minecraft.init.Items.field_151045_i,n);}
    static EntityPlayerMP player(){return (EntityPlayerMP)net.minecraft.server.MinecraftServer.func_71276_C().func_71203_ab().field_72404_b.get(0);}
    static void install(EntityPlayerMP p)throws Exception{
        defs=AEApi.instance().definitions();
        World w=p.field_70170_p;
        x=(int)Math.floor(p.field_70165_t);y=(int)Math.floor(p.field_70163_u);z=(int)Math.floor(p.field_70161_v)+3;
        IBlocks blocks=defs.blocks();
        IBlockDefinition[] machines={blocks.energyCellCreative(),blocks.drive(),blocks.craftingStorage1k()};
        for(int j=0;j<3;j++){
            w.func_147465_d(x+j-1,y-1,z,net.minecraft.init.Blocks.field_150348_b,0,3);
            check(w.func_147465_d(x+j-1,y,z,machines[j].maybeBlock().get(),0,3),"place ME block "+j);
        }
        IInventory drive=(IInventory)w.func_147438_o(x,y,z);
        drive.func_70299_a(0,defs.items().cell1k().maybeStack(1).get());
        drive.func_70296_d();
        add(p,blocks.iface(),0,0,1);
        add(p,blocks.molecularAssembler(),0,0,2);
        add(p,blocks.security(),-1,0,1);
        add(p,blocks.wireless(),0,1,0);
        Object ap=w.func_147438_o(x,y+1,z);ap.getClass().getMethod("setOrientation",ForgeDirection.class,ForgeDirection.class).invoke(ap,ForgeDirection.UP,ForgeDirection.NORTH);
    }
    static void add(EntityPlayerMP p,IBlockDefinition b,int dx,int dy,int dz){
        World w=p.field_70170_p;
        check(w.func_147465_d(x+dx,y+dy,z+dz,b.maybeBlock().get(),0,3),"install "+b);
        Object t=w.func_147438_o(x+dx,y+dy,z+dz);
        ((appeng.me.helpers.IGridProxyable)t).getProxy().setOwner(p);
    }
    static void verify(EntityPlayerMP p)throws Exception{
        IGridHost drive=(IGridHost)p.field_70170_p.func_147438_o(x,y,z);
        IGridNode n=drive.getGridNode(ForgeDirection.UNKNOWN);
        IGrid grid=n.getGrid();
        check(n.isActive()&&((IEnergyGrid)grid.getCache(IEnergyGrid.class)).isNetworkPowered(),"ME powered");
        check(!((ICraftingGrid)grid.getCache(ICraftingGrid.class)).getCpus().isEmpty(),"ME cpu");
        appeng.api.storage.IMEMonitor<IAEItemStack> inv=((IStorageGrid)grid.getCache(IStorageGrid.class)).getItemInventory();
        PlayerSource src=new PlayerSource(p,null);
        storage=inv;craft=(ICraftingGrid)grid.getCache(ICraftingGrid.class);network=grid;
        World w=p.field_70170_p;
        Object iface=w.func_147438_o(x,y,z+1);
        appeng.api.networking.security.ISecurityProvider security=(appeng.api.networking.security.ISecurityProvider)w.func_147438_o(x-1,y,z+1);
        System.out.println("MENU130 AP="+w.func_147438_o(x,y+1,z).getClass().getMethod("isActive").invoke(w.func_147438_o(x,y+1,z))+" key="+security.getSecurityKey());
        Item item=null;
        for(Object o:(Iterable<?>)Item.field_150901_e)if(o.getClass().getSimpleName().equals("ItemWirelessCraftingTerminal"))item=(Item)o;
        check(item!=null,"wireless item");
        ItemStack terminal=new ItemStack(item);
        item.getClass().getMethod("injectAEPower",ItemStack.class,double.class).invoke(item,terminal,1000000.0);
        item.getClass().getMethod("setEncryptionKey",ItemStack.class,String.class,String.class).invoke(item,terminal,Long.toString(security.getSecurityKey()),"NFI");
        p.field_71071_by.func_70299_a(p.field_71071_by.field_70461_c,terminal);
        InventoryCrafting matrix=new InventoryCrafting(new Container(){public boolean func_75145_c(net.minecraft.entity.player.EntityPlayer a){return true;}},3,3);
        for(String name:new String[]{"stone","planks","cobblestone","sand","snow","quartz_block","diamond_block"}){
            ItemStack material=new ItemStack((net.minecraft.block.Block)net.minecraft.block.Block.field_149771_c.func_82594_a("minecraft:"+name));
            for(int[] slots:new int[][]{{0,1},{0,1,3,4},{0},{0,1,2,3,4,5,6,7,8}}){
                for(int i=0;i<9;i++)matrix.func_70299_a(i,null);
                for(int i:slots)matrix.func_70299_a(i,material.func_77946_l());
                ItemStack result=net.minecraft.item.crafting.CraftingManager.func_77594_a().func_82787_a(matrix,w);
                if(result==null||result.func_77973_b()==material.func_77973_b())continue;
                output=result;source=material.func_77946_l();source.field_77994_a=slots.length;break;
            }
            if(output!=null)break;
        }
        check(output!=null,"recipe");
        System.out.println("MENU130 pattern "+source+" -> "+output);
        // A one-brick center request must correspond to a registered follow-up recipe.
        InventoryCrafting follow=new InventoryCrafting(new Container(){public boolean func_75145_c(net.minecraft.entity.player.EntityPlayer a){return true;}},3,3);
        ItemStack brick=output.func_77946_l();brick.field_77994_a=1;follow.func_70299_a(4,brick);
        if(appeng.util.Platform.findMatchingRecipe(follow,w)==null){
            net.minecraft.item.crafting.CraftingManager.func_77594_a().func_77592_b().add(
                new net.minecraft.item.crafting.ShapelessRecipes(new ItemStack(net.minecraft.init.Items.field_151042_j),java.util.Collections.singletonList(brick)));
            System.out.println("MENU130 test-only follow-up recipe");
        }
        check(appeng.util.Platform.findMatchingRecipe(follow,w)!=null,"second recipe");
        NBTTagCompound tag=new NBTTagCompound();
        NBTTagList ins=new NBTTagList(),outs=new NBTTagList();
        for(int i=0;i<9;i++){
            ItemStack in=matrix.func_70301_a(i);
            ins.func_74742_a(in==null?new NBTTagCompound():in.func_77955_b(new NBTTagCompound()));
        }
        outs.func_74742_a(output.func_77955_b(new NBTTagCompound()));
        tag.func_74782_a("in",ins);tag.func_74782_a("out",outs);tag.func_74757_a("crafting",true);
        ItemStack pattern=defs.items().encodedPattern().maybeStack(1).get();pattern.func_77982_d(tag);
        ((IInventory)iface.getClass().getMethod("getInventoryByName",String.class).invoke(iface,"patterns")).func_70299_a(0,pattern);
        check(inv.injectItems(AEItemStack.create(source),Actionable.MODULATE,src)==null,"inject");
        ItemStack keep=output.func_77946_l();keep.field_77994_a=2;
        p.field_71071_by.func_70299_a(10,keep);
        p.func_71120_a(p.field_71070_bA);
    }
    static ItemStack output,source;
    static appeng.api.storage.IMEMonitor<IAEItemStack> storage;
    static ICraftingGrid craft;
    static IGrid network;
    static java.util.concurrent.Future<ICraftingJob> future;
    static ICraftingLink link;
    int t;boolean launched;volatile boolean stop;
    @Mod.EventHandler public void init(FMLInitializationEvent e){FMLCommonHandler.instance().bus().register(this);}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(stop){stop=false;mc.func_147108_a(new net.minecraft.client.gui.GuiMainMenu());mc.func_71403_a(null);mc.func_71400_g();return;}
        if(!launched){
            if(mc.field_71462_r!=null&&++t==35){
                t=0;launched=true;mc.func_147108_a(null);
                mc.func_71371_a("Auto"+System.currentTimeMillis(),"NFI auto",new WorldSettings(12,WorldSettings.func_77161_a(0),false,false,WorldType.field_77138_c));
            }
            return;
        }
        if(mc.field_71439_g==null)return;
        int tick=++t;
        try{
            if(tick==30||tick==110||tick==480||tick==555||tick==640)Entry.schedule(()->{
                try{step(tick);}catch(Throwable err){fail(err);}
            });
            if(tick==146)ClickGuard.active.set(10,true);
            if(tick==180){
                ItemStack term=mc.field_71439_g.func_71045_bC();
                System.out.println("MENU130 open "+term);
                mc.field_71442_b.func_78769_a(mc.field_71439_g,mc.field_71441_e,term);
            }
            if(tick==235){
                System.out.println("MENU130 request gui="+mc.field_71462_r);
                java.lang.reflect.Method send=appeng.client.gui.implementations.GuiMEMonitorable.class.getDeclaredMethod("sendAction",appeng.helpers.MonitorableAction.class,appeng.api.storage.data.IAEStack.class,int.class);
                send.setAccessible(true);
                send.invoke(mc.field_71462_r,appeng.helpers.MonitorableAction.AUTO_CRAFT,AEItemStack.create(output),-1);
            }
            if(tick==285){
                System.out.println("MENU130 amount gui="+mc.field_71462_r);
                check(mc.field_71462_r instanceof appeng.client.gui.implementations.GuiCraftAmount,"amount");
                appeng.core.sync.network.NetworkHandler.instance.sendToServer(new appeng.core.sync.packets.PacketCraftRequest(4,false,false));
            }
            if(tick==365){
                System.out.println("MENU130 confirm gui="+mc.field_71462_r+" menu="+player().field_71070_bA);
                check(mc.field_71462_r instanceof appeng.client.gui.implementations.GuiCraftConfirm&&player().field_71070_bA instanceof appeng.container.implementations.ContainerCraftConfirm,"confirmation");
                appeng.core.sync.network.NetworkHandler.instance.sendToServer(new appeng.core.sync.packets.PacketValueConfig("Terminal.Start","Start"));
            }
            if(tick==510){
                System.out.println("MENU130 gui "+mc.field_71462_r);
                NBTTagCompound data=new NBTTagCompound();NBTTagList list=new NBTTagList();
                ItemStack one=output.func_77946_l();one.field_77994_a=1;
                list.func_74742_a(one.func_77955_b(new NBTTagCompound()));data.func_74782_a("#4",list);
                NetworkHandler.instance.sendToServer(new PacketNEIRecipe(data));
            }
            if(tick==595){
                NBTTagCompound data=new NBTTagCompound();
                for(int i:new int[]{0,1,3,4}){
                    NBTTagList list=new NBTTagList();
                    ItemStack one=source.func_77946_l();one.field_77994_a=1;
                    list.func_74742_a(one.func_77955_b(new NBTTagCompound()));data.func_74782_a("#"+i,list);
                }
                NetworkHandler.instance.sendToServer(new PacketNEIRecipe(data));
            }
            if(tick>640&&Boolean.getBoolean("probe.drop"))dropTest(mc,tick);
            if(tick>805)fail(new AssertionError("timeout"));
        }catch(Throwable err){fail(err);}
    }
    void fail(Throwable e){System.out.println("MENU130 FAIL "+e);e.printStackTrace();stop=true;}
    void step(int tick)throws Exception{
        EntityPlayerMP p=player();
        if(tick==30){install(p);return;}
        if(tick==110){verify(p);return;}
        check(ServerLocks.state(p.field_71135_a).locked(10)&&p.field_71071_by.func_70301_a(10).field_77994_a==2,"protected player material");
        PlayerSource who=new PlayerSource(p,null);
        if(tick==480){
            check(storage.extractItems(AEItemStack.create(source),Actionable.SIMULATE,who)==null,"input consumed");
            IAEItemStack product=storage.extractItems(AEItemStack.create(output),Actionable.SIMULATE,who);
            check(product!=null&&product.getStackSize()==output.field_77994_a,"output returned");
            System.out.println("MENU130 CPU PASS "+product+" menu "+p.field_71070_bA);
        }
        if(tick==555){
            IInventory matrix=((appeng.helpers.IContainerCraftingPacket)p.field_71070_bA).getInventoryByName("crafting");
            ItemStack middle=matrix.func_70301_a(4);
            check(middle!=null&&middle.field_77994_a==1&&middle.func_77969_a(output),"wireless center");
            check(storage.extractItems(AEItemStack.create(output),Actionable.SIMULATE,who)!=null&&storage.extractItems(AEItemStack.create(output),Actionable.SIMULATE,who).getStackSize()==output.field_77994_a-1,"network debit");
            System.out.println("MENU130 wireless PASS grid="+middle+" protected="+p.field_71071_by.func_70301_a(10));
            check(storage.injectItems(AEItemStack.create(source),Actionable.MODULATE,who)==null,"refill");
        }
        if(tick==640){
            IInventory matrix=((appeng.helpers.IContainerCraftingPacket)p.field_71070_bA).getInventoryByName("crafting");
            for(int i=0;i<9;i++){
                ItemStack a=matrix.func_70301_a(i);
                check((i==0||i==1||i==3||i==4)?a!=null&&a.func_77969_a(source)&&a.field_77994_a==1:a==null,"grid "+i+" "+a);
            }
            check(storage.extractItems(AEItemStack.create(output),Actionable.SIMULATE,who).getStackSize()==4,"brick returned");
            check(storage.extractItems(AEItemStack.create(source),Actionable.SIMULATE,who)==null,"source used");
            System.out.println("MENU130 return PASS grid=4 network=4 protected=2");
            if(Boolean.getBoolean("probe.drop")){
                p.field_71071_by.func_70299_a(11,stack(3));p.func_71120_a(p.field_71070_bA);
            }else stop=true;
        }
    }
}
