package mycraft.yuyears.neofavoriteitems.legacy;

import java.util.Map;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.network.NetworkCheckHandler;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

@Mod(guiFactory="mycraft.yuyears.neofavoriteitems.legacy.Factory",modid=Entry.ID,name="Neo Favorite Items",version=Entry.VERSION,acceptedMinecraftVersions="[1.7.10]",acceptableRemoteVersions="*")
public final class Entry {
    static final String ID="neo_favorite_items", VERSION="1.3.2";
    // Register after LaunchWrapper's mixin transformer, before optional inventory helpers load.
    public Entry() {
        net.minecraft.launchwrapper.Launch.classLoader.registerTransformer(
            "mycraft.yuyears.neofavoriteitems.bootstrap.LateMerge");
    }
    static volatile boolean remote;
    static SimpleNetworkWrapper network;
    @NetworkCheckHandler public boolean peer(Map<String,String> mods,Side side){
        if(side==Side.SERVER)remote=VERSION.equals(mods.get(ID));
        return true;
    }
    @Mod.EventHandler public void start(FMLInitializationEvent event){
        java.io.File config=cpw.mods.fml.common.Loader.instance().getConfigDir();
        Vault.init(config);DeathGuard.init();net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new DeathGuard());
        UseGuard use = new UseGuard();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(use);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(this);
        java.io.File legacy=new java.io.File(config,"NFI/client.properties");
        boolean migrate=legacy.isFile()&&!new java.io.File(config,"NFI/server/server-rules.toml").exists();
        boolean visuals=!new java.io.File(config,"NFI/client/rendering.toml").exists();
        boolean feedback=!new java.io.File(config,"NFI/client/logic.toml").exists();
        mycraft.yuyears.neofavoriteitems.ConfigManager.getInstance().initialize(config.toPath());
        if(event.getSide()==Side.CLIENT)Nfi.migrate(legacy,migrate,visuals,feedback);
        network=NetworkRegistry.INSTANCE.newSimpleChannel("nfi_lock_v2");
        network.registerMessage(ServerLocks.Receive.class,ServerLocks.class,0,Side.SERVER);
        network.registerMessage(ServerLocks.Client.class,ServerLocks.class,0,Side.CLIENT);
        network.registerMessage(Rules.Receive.class,Rules.class,1,Side.SERVER);
        network.registerMessage(Rules.Client.class,Rules.class,1,Side.CLIENT);
        network.registerMessage(LockDelta.Receive.class,LockDelta.class,2,Side.SERVER);
        network.registerMessage(CreativePick.Receive.class,CreativePick.class,3,Side.SERVER);
        if(event.getSide()==Side.CLIENT)new Nfi().init(event);
        System.out.println("[NFI] 1.3.2 ready on "+event.getSide());
    }

    private static final java.util.Queue<Runnable> tasks = new java.util.concurrent.ConcurrentLinkedQueue<>();
    static void schedule(Runnable task) { tasks.add(task); }

    @cpw.mods.fml.common.eventhandler.SubscribeEvent
    public void tick(cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent event) {
        if(event.phase==cpw.mods.fml.common.gameevent.TickEvent.Phase.END){
            ServerLocks.flushCorrections();return;
        }
        Runnable next;
        while ((next = tasks.poll()) != null) next.run();
    }

    @cpw.mods.fml.common.eventhandler.SubscribeEvent
    public void logout(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedOutEvent event){
        FavoriteMove.clear(event.player);
        if(event.player instanceof net.minecraft.entity.player.EntityPlayerMP)
            ServerLocks.disconnect(((net.minecraft.entity.player.EntityPlayerMP)event.player).field_71135_a);
    }
    @cpw.mods.fml.common.eventhandler.SubscribeEvent
    public void playerTick(cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent event){
        if(event.phase==cpw.mods.fml.common.gameevent.TickEvent.Phase.END)
            FavoriteMove.expire(event.player);
    }
    @Mod.EventHandler
    public void stopped(cpw.mods.fml.common.event.FMLServerStoppedEvent event) { tasks.clear();ServerLocks.stop(); }
}
