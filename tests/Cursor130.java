package mycraft.yuyears.neofavoriteitems.legacy;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.*;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.*;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig.SlotMoveBehavior;

/** Dedicated isolated single-player test mod. Do not install in a real instance. */
@Mod(modid="nfi_cursor_test",name="NFI cursor checks",version="1",dependencies="required-after:neo_favorite_items")
public class Cursor130 {
    int frame;
    boolean launched,scheduled;
    volatile boolean done;
    @Mod.EventHandler public void init(FMLInitializationEvent e){FMLCommonHandler.instance().bus().register(this);}
    static void expect(boolean ok,String label){if(!ok)throw new AssertionError(label);}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(!launched&&mc.field_71462_r==null)return;
        if(++frame==15){
            launched=true;mc.func_147108_a(null);
            mc.func_71371_a("CursorTest"+System.currentTimeMillis(),"CursorTest",
                new WorldSettings(42L,WorldSettings.func_77161_a(0),false,false,WorldType.field_77138_c));
        }
        if(!scheduled&&mc.field_71439_g!=null&&mc.field_71439_g.field_70173_aa>45){
            scheduled=true;
            Entry.schedule(()->{
                EntityPlayerMP p=(EntityPlayerMP)MinecraftServer.func_71276_C().func_71203_ab().field_72404_b.get(0);
                ServerLocks state=ServerLocks.state(p.field_71135_a);
                java.nio.file.Path record=Vault.server(p.field_71135_a);
                state.bits=1;Vault.write(record,1,state.policy);
                Vault.storage(false);
                Entry.schedule(()->{
                    try{
                        expect(!java.nio.file.Files.exists(record)&&!java.nio.file.Files.exists(Vault.bak(record)),"archive old pair");
                        state.bits=3;state.gear=1023;state.policy.change(1,Policy.Action.SWAP,1);
                        Vault.storage(true);
                        Entry.schedule(()->{
                            try{
                                ServerLocks read=Vault.read(record);
                                expect(read.bits==3&&read.gear==1023&&read.policy.allow(1,Policy.Action.SWAP),"immediate storage");
                                System.out.println("NFI_130 storage PASS live=3 disk=3 gear=1023");
                                state.gear=0;verify(p);
                            }catch(Throwable t){System.out.println("NFI_130 cursor FAILED "+t);t.printStackTrace();}
                            finally{done=true;}
                        });
                    }catch(Throwable t){System.out.println("NFI_130 storage FAILED "+t);t.printStackTrace();done=true;}
                });
            });
        }
        if(done||frame>600)mc.func_71400_g();
    }
    static void verify(EntityPlayerMP p)throws Exception{
        InventoryPlayer inv=p.field_71071_by;
        ServerLocks state=ServerLocks.state(p.field_71135_a);
        expect(state!=null,"initial sync");
        java.lang.reflect.Field field=FavoriteMove.class.getDeclaredField("carried");
        field.setAccessible(true);
        Map<?,?> carried=(Map<?,?>)field.get(null);
        SlotMoveBehavior saved=Rules.local().slotBehavior.moveBehavior;
        float health=p.func_110143_aJ();
        try{
            for(String scenario:new String[]{"empty","fixed","death","logout"}){
                Rules.local().slotBehavior.moveBehavior=SlotMoveBehavior.FOLLOW_ITEM;
                state.bits=1L<<10;
                state.policy.change(10,Policy.Action.LEFT,1);
                inv.func_70299_a(10,new ItemStack(Items.field_151045_i,2));
                inv.func_70299_a(11,null);inv.func_70437_b(null);
                FavoriteMove take=FavoriteMove.before(p,ClickType.PICKUP);
                inv.func_70437_b(inv.func_70301_a(10));inv.func_70299_a(10,null);
                take.after(p);
                expect(carried.containsKey(p)&&state.bits==0,"on cursor");
                ItemStack held=inv.func_70445_o();
                if(scenario.equals("empty"))inv.func_70437_b(null);
                if(scenario.equals("fixed"))Rules.local().slotBehavior.moveBehavior=SlotMoveBehavior.STAY_AT_POSITION;
                if(scenario.equals("death"))p.func_70606_j(0);
                if(scenario.equals("logout"))new EntryEvent().logout(p);
                else FavoriteMove.expire(p);
                expect(!carried.containsKey(p),"stale "+scenario);
                expect(held.field_77994_a==2,"unchanged count");
                if(!scenario.equals("logout")){
                    p.func_70606_j(health);
                    Rules.local().slotBehavior.moveBehavior=SlotMoveBehavior.FOLLOW_ITEM;
                    inv.func_70437_b(new ItemStack(Items.field_151045_i,2));
                    expect(FavoriteMove.before(p,ClickType.PICKUP)==null,"same item inherited");
                }else expect(ServerLocks.state(p.field_71135_a)==null,"session removed");
                System.out.println("NFI_130 cursor PASS "+scenario);
            }
        }finally{Rules.local().slotBehavior.moveBehavior=saved;p.func_70606_j(health);}
    }
    // Post only to the installed NFI listener, without notifying unrelated mods.
    static class EntryEvent {
        void logout(EntityPlayerMP p){
            Entry entry=(Entry)Loader.instance().getIndexedModList().get(Entry.ID).getMod();
            entry.logout(new cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent(p));
        }
    }
}
