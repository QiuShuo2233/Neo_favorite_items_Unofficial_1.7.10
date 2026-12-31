package mycraft.yuyears.neofavoriteitems.legacy;
import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.entity.player.*;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.*;
import net.minecraft.inventory.*;
@Mod(modid="nfi_creative130",name="NFI creative regression",version="1")
public class Creative131 {
    ItemStack expected;int t;boolean running,done;
    GuiContainerCreative gui;
    @Mod.EventHandler public void init(FMLInitializationEvent e){FMLCommonHandler.instance().bus().register(this);}
    void check(boolean ok,String tag){if(!ok)throw new AssertionError(tag);}
    void verify(InventoryPlayer inv,boolean swapped){
        ItemStack a=inv.func_70301_a(swapped?9:0),b=inv.func_70301_a(swapped?0:9);
        check(a!=null&&a.field_77994_a==8&&a.func_77973_b()==Items.field_151045_i,"source "+a);
        check(b!=null&&b.field_77994_a==3&&b.func_77973_b()==Items.field_151042_j,"target "+b);
        check(inv.func_70445_o()==null,"cursor");
    }
    Slot wrapped(int index){
        for(Slot s:PlayerSlots.slots(gui.field_147002_h))if(Nfi.index(s)==index)return s;
        throw new AssertionError("missing "+index);
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END||done)return;
        Minecraft m=Minecraft.func_71410_x();
        try{
            if(!running){
                if(m.field_71462_r!=null&&++t==25){
                    running=true;t=0;m.func_147108_a(null);
                    m.func_71371_a("Creative"+System.currentTimeMillis(),"Inventory",new WorldSettings(12,WorldSettings.func_77161_a(1),false,false,WorldType.field_77138_c));
                }
                return;
            }
            if(m.field_71439_g==null)return;
            t++;
            EntityPlayerMP p=(EntityPlayerMP)net.minecraft.server.MinecraftServer.func_71276_C().func_71203_ab().field_72404_b.get(0);
            InventoryPlayer inv=m.field_71439_g.field_71071_by;
            if(t==35)Entry.schedule(()->{
                p.field_71071_by.func_70299_a(0,new ItemStack(Items.field_151045_i,8));
                p.field_71071_by.func_70299_a(9,new ItemStack(Items.field_151042_j,3));
                p.func_71120_a(p.field_71069_bz);
            });
            if(t==58){
                verify(inv,false);
                ClickGuard.active.set(0,true);
                Policy edit=new Policy();edit.from(Policy.client);
                edit.change(0,Policy.Action.SWAP,1);Nfi.commitRules(edit,0);
                gui=new GuiContainerCreative(m.field_71439_g);m.func_147108_a(gui);
                java.lang.reflect.Method tab=GuiContainerCreative.class.getDeclaredMethod("func_147050_b",net.minecraft.creativetab.CreativeTabs.class);
                tab.setAccessible(true);tab.invoke(gui,net.minecraft.creativetab.CreativeTabs.field_78036_m);
            }
            if(t==84){
                Slot origin=wrapped(9);
                check(ClickGuard.gui(gui,origin,9,0,2),"creative routing");
            }
            if(t==110){
                for(InventoryPlayer v:new InventoryPlayer[]{inv,p.field_71071_by})System.out.println("CREATIVE130 slots "+v.func_70301_a(0)+" "+v.func_70301_a(9));
                verify(inv,true);verify(p.field_71071_by,true);
                Slot hot=wrapped(0);
                for(int i=0;i<2;i++)check(ClickGuard.gui(gui,hot,36,i,4),"deny drop "+i);
            }
            if(t==135){
                verify(inv,true);verify(p.field_71071_by,true);
                System.out.println("CREATIVE130 PASS both ends swapped, single and stack drop blocked");
                java.lang.reflect.Method tab=GuiContainerCreative.class.getDeclaredMethod("func_147050_b",net.minecraft.creativetab.CreativeTabs.class);
                tab.setAccessible(true);tab.invoke(gui,net.minecraft.creativetab.CreativeTabs.field_78030_b);
            }
            if(t==155){
                Slot source=gui.field_147002_h.func_75139_a(0);
                expected=source.func_75211_c().func_77946_l();
                java.lang.reflect.Method key=GuiContainerCreative.class.getDeclaredMethod("func_146984_a",Slot.class,int.class,int.class,int.class);
                key.setAccessible(true);key.invoke(gui,source,0,0,2);
            }
            if(t==190){
                for(InventoryPlayer v:new InventoryPlayer[]{inv,p.field_71071_by}){
                    ItemStack block=v.func_70301_a(0);
                    check(block!=null&&block.func_77969_a(expected)&&block.field_77994_a==block.func_77976_d(),"catalog "+block+" expected "+expected);
                }
                System.out.println("CREATIVE131 PASS catalog "+expected);
                done=true;m.func_147108_a(new net.minecraft.client.gui.GuiMainMenu());m.func_71403_a(null);m.func_71400_g();
            }
        }catch(Throwable x){System.out.println("CREATIVE130 FAILED "+x);x.printStackTrace();done=true;m.func_147108_a(new net.minecraft.client.gui.GuiMainMenu());m.func_71403_a(null);m.func_71400_g();}
    }
}
