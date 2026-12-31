package mycraft.yuyears.neofavoriteitems.legacy;

import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.settings.*;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.*;
import org.lwjgl.input.*;
import org.apache.logging.log4j.*;
import mycraft.yuyears.neofavoriteitems.*;
import mycraft.yuyears.neofavoriteitems.render.*;
import java.io.File;

public final class Nfi {
    public static final String ID="neo_favorite_items";
    static final Logger LOG=LogManager.getLogger("NFI");
    final Sorting sorting=new Sorting();
    Favorites favorites;
    Settings options;
    static KeyBinding lock,bypass; KeyBinding settings;
    public static String lockName(){
        int code=lock==null?0:lock.func_151463_i();
        switch(code){
            case 0:return "未绑定";
            case Keyboard.KEY_LMENU:return "左 Alt";
            case Keyboard.KEY_RMENU:return "右 Alt";
            case Keyboard.KEY_LCONTROL:return "左 Ctrl";
            case Keyboard.KEY_RCONTROL:return "右 Ctrl";
            case Keyboard.KEY_LSHIFT:return "左 Shift";
            case Keyboard.KEY_RSHIFT:return "右 Shift";
            case Keyboard.KEY_SEMICOLON:return "分号键";
            default:return GameSettings.func_74298_c(code);
        }
    }
    public static boolean lockHeld(){return held(lock);} private static long pressed;
    public static boolean bypassHeld(){
        Policy p=Policy.client;
        if(!rules().lockBehavior.allowBypassWithKey||p.bypass==2||!held(bypass)){pressed=0;return false;}
        if(pressed==0)pressed=System.nanoTime();
        return p.bypass==0||System.nanoTime()-pressed>=p.delay*1000000L;
    }
    public static void commitRules(Policy draft,int slot){
        commitRules(draft,slot,slot<0);
    }
    // Apply both scopes once. Preserve other slots changed while the editor was open.
    public static void commitRules(Policy draft,int slot,boolean global){
        Policy live=Policy.client;
        Policy merged=new Policy();
        merged.from(global?draft:live);
        if(global){
            System.arraycopy(live.yes,0,merged.yes,0,41);
            System.arraycopy(live.no,0,merged.no,0,41);
            System.arraycopy(live.memory,0,merged.memory,0,41);
        }
        if(slot>=0){
            merged.yes[slot]=draft.yes[slot];
            merged.no[slot]=draft.no[slot];
            merged.memory[slot]=draft.memory[slot];
        }
        merged.trace=draft.trace;merged.handy=draft.handy;
        merged.autoReport(draft.autoReport());
        commit(merged);
    }
    public static void commit(Policy draft){
        Nfi n=ClickGuard.active;
        if(draft.match!=Policy.client.match)java.util.Arrays.fill(draft.memory,null);
        else for(int i=0;i<41;i++)if(draft.memory[i]!=null)draft.memory[i]=Policy.client.memory[i];
        Policy.client.from(draft);
        if(n.favorites.scope()==null)Vault.write(Vault.root.resolve("client/defaults.bin"),0,Policy.client);
        n.remember();n.favorites.save();n.sync();
    }
    private void remember(){
        Minecraft mc=Minecraft.func_71410_x();if(mc.field_71439_g==null)return;
        boolean dirty=false;
        for(long b=favorites.bits&((1L<<PlayerSlots.size(mc.field_71439_g.field_71071_by))-1);b!=0;b&=b-1){
            int i=Long.numberOfTrailingZeros(b);
            if(!Policy.client.allow(i,Policy.Action.MEMORY)){if(Policy.client.memory[i]!=null){Policy.client.memory[i]=null;Policy.client.version++;dirty=true;}continue;}
            dirty|=Policy.client.remembers(i,mc.field_71439_g.field_71071_by.func_70301_a(i));
        }
        if(dirty)favorites.save();
    }
    private GuiContainer gesture;
    private int swallowed;
    void applyMovedBits(long bits) {
        long changed = (favorites.bits ^ bits) & ((1L << 41) - 1);
        favorites.bits = bits;
        for (; changed != 0; changed &= changed - 1)
            sorting.change(favorites, Long.numberOfTrailingZeros(changed), options.sync && Minecraft.func_71410_x().func_71387_A());
    }
    boolean capturingMouse(){return gesture!=null || swallowed!=0;}
    private void swallow(Event e,int button,boolean down){
        if(down && button>=0 && button<=2)swallowed|=1<<button;
        deny(e);
    }
    private final java.util.BitSet visited=new java.util.BitSet(96);

    private boolean adding;
    private long lastDeny;

    static void migrate(File old,boolean migrate,boolean visuals,boolean feedback){
        Settings prev=new Settings(old);
        NeoFavoriteItemsConfig c=Rules.local();
        if(migrate){
            c.general.lockEmptySlots=prev.empty;
            c.lockBehavior.preventDrop=prev.drop;
            c.lockBehavior.preventClick=c.lockBehavior.preventSwap=c.lockBehavior.preventShiftClick=c.lockBehavior.preventDrag=c.lockBehavior.preventQuickMove=prev.guard;
            ConfigManager.getInstance().saveServerConfig();
        }
        if(feedback)c.feedback.playSoundFeedback=prev.sound;
        if(visuals){
            OverlayProfileConfig p=c.overlay.locked;
            p.materialMode=OverlayMaterialMode.MATERIAL;
            p.materialId="preset:"+new String[]{"heart","lock","star","mark","border"}[prev.style];
            p.scale=prev.style==4?1f:0.5f;
            c.overlay.lockedLayers=java.util.Collections.singletonList(p.copy());
        }
        if(visuals||feedback)ConfigManager.getInstance().saveClientConfig();
    }
    private long keptAfterDeath;
    private int pending=-1;
    private int pendingWindow=-1;
    private static boolean remotePersist=true;
    private static int remoteDeath;
    static boolean online(){Minecraft m=Minecraft.func_71410_x();return m.field_71439_g!=null&&!m.func_71387_A()&&Entry.remote;}
    public static int death(){return online()?remoteDeath:Vault.death;}
    public static boolean persist(){return online()?remotePersist:Vault.persistent;}
    public static String status(){return online()?(persist()?"联机 · 双端保存":"联机 · 客户端保存"):Minecraft.func_71410_x().func_71387_A()?"单人 · 内置服":"本地保护";}
    public static void serverDraft(boolean p,int d){
        if(online()){remotePersist=p;remoteDeath=d;}
        else{Vault.storage(p);Vault.death=d;Vault.saveSettings();}
    }
    public static boolean mandatory(Policy.Action a){
        if(!online())return false;
        NeoFavoriteItemsConfig.LockBehavior r=rules().lockBehavior;
        switch(a){
            case SWAP:case OFF:return r.preventSwap;
            case DROP:case THROW:return r.preventDrop;
            case DOUBLE:case LEFT:case RIGHT:return r.preventClick;
            case SHIFT:return r.preventQuickMove||r.preventShiftClick;
            case DRAG:return r.preventDrag;
            default:return false;
        }
    }
    static void receive(Rules m,cpw.mods.fml.common.network.simpleimpl.MessageContext ctx){
        Minecraft mc=Minecraft.func_71410_x();
        mc.func_152344_a(()->{
            if(mc.func_147114_u()!=ctx.netHandler||m.snapshot==null||mc.func_71387_A())return;
            if(m.supergiant)Batch.supergiantConnection=ctx.netHandler;
            remotePersist=m.persist;remoteDeath=m.death;ServerConfigAccess.updateRules(m.snapshot);
            ServerConfigAccess.receive(true,m.edit,m.snapshot);
        });
    }
    public static boolean hud(){return ClickGuard.active.options.hud;}
    public static boolean bogo(){return ClickGuard.active.options.sync;}
    public static void preferences(boolean hud,boolean bogo){
        Settings s=ClickGuard.active.options;s.hud=hud;s.sync=bogo;s.save();
    }
    static NeoFavoriteItemsConfig rules(){return ServerConfigAccess.rules();}
    public void init(FMLInitializationEvent e) {
        Minecraft mc=Minecraft.func_71410_x();
        File dir=new File(mc.field_71412_D,"config");
        PlatformFavoriteSupport.initializeClient(mc.field_71412_D.toPath());
        ConfigManager cfg=ConfigManager.getInstance();
        ServerConfigAccess.configureClient(()->mc.field_71439_g!=null&&(mc.func_71387_A()||Entry.remote),
            ()->{if(mc.func_71387_A())ServerConfigAccess.receive(true,true,ServerRulesSnapshot.from(cfg.getConfig()));
                 else Entry.network.sendToServer(new Rules());},
            rules->{if(mc.func_71387_A()){rules.applyTo(cfg.getConfig());cfg.saveServerConfig();ServerConfigAccess.receive(true,true,rules);}
                    else {Rules msg=new Rules(rules,true);msg.persist=remotePersist;msg.death=remoteDeath;Entry.network.sendToServer(msg);}});
        favorites=new Favorites(dir);Vault.loadDefaults();
        options=new Settings(new File(dir,"NFI/client.properties"));
        boolean bogo=sorting.available();
        lock=key("lock",Keyboard.KEY_LMENU);
        bypass=key("bypass",Keyboard.KEY_TAB);
        settings=key("settings",Keyboard.KEY_F8);
        ClickGuard.active=this;
        MinecraftForge.EVENT_BUS.register(this);
        FMLCommonHandler.instance().bus().register(this);
        LOG.info("1.7.10 client ready (Forge events + click guard), BogoSorter present={}",bogo);
    }
    private KeyBinding key(String name,int code) {
        KeyBinding k=new KeyBinding("nfi.key."+name,code,"nfi.category");
        ClientRegistry.registerKeyBinding(k); return k;
    }
    static boolean held(KeyBinding key) {
        int code=key.func_151463_i();
        if(code<0)return code>=-100 && code+100<Mouse.getButtonCount() && Mouse.isButtonDown(code+100);
        return code>0 && code<256 && Keyboard.isKeyDown(code);
    }
    static int index(Slot slot) {
        if(slot==null)return -1;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null || !slot.func_111238_b())return -1;
        if(slot.getClass().getName().equals("net.minecraft.client.gui.inventory.GuiContainerCreative$CreativeSlot")){
            // The creative tab wraps the real slot with a container-wide index.
            try{
                java.lang.reflect.Field f=slot.getClass().getDeclaredField("field_148332_b");
                f.setAccessible(true);
                slot=(Slot)f.get(slot);
            }catch(ReflectiveOperationException|RuntimeException ex){return -1;}
        }
        int player=PlayerSlots.resolve(slot,mc.field_71439_g.field_71071_by);
        if(player>=0 || !Policy.client.handy)return player;
        return BagBridge.index(mc.field_71439_g.field_71070_bA,slot);
    }
    // Local coordinates use Forge's actual origin, including custom layouts and recipe book shifts.
    private static final java.lang.reflect.Field LEFT = cpw.mods.fml.relauncher.ReflectionHelper.findField(GuiContainer.class,"field_147003_i","guiLeft");
    private static final java.lang.reflect.Field TOP = cpw.mods.fml.relauncher.ReflectionHelper.findField(GuiContainer.class,"field_147009_r","guiTop");
    private static int origin(GuiContainer gui, java.lang.reflect.Field field) {
        try { return field.getInt(gui); }
        catch (IllegalAccessException ex) { throw new IllegalStateException(ex); }
    }
    static Slot locate(GuiContainer gui,int x,int y) {
        int dx=x-origin(gui, LEFT),dy=y-origin(gui, TOP);
        if(gui.field_147002_h==null)return null;
        for(Slot s:PlayerSlots.slots(gui.field_147002_h)) {
            if(s==null)continue;
            int sx=dx-s.field_75223_e,sy=dy-s.field_75221_f;
            if(sx>=-1 && sx<17 && sy>=-1 && sy<17 && s.func_111238_b())return s;
        }
        return null;
    }
    private Slot under(GuiContainer g,int x,int y) {
        Minecraft mc=Minecraft.func_71410_x();
        return locate(g,x*g.field_146294_l/Math.max(1,mc.field_71443_c),
                g.field_146295_m-y*g.field_146295_m/Math.max(1,mc.field_71440_d)-1);
    }
    private void sound(float pitch) {
        mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.playToggleSound(pitch);
    }
    void deny(Event e) {
        if(e!=null)e.setCanceled(true);
        long t=System.nanoTime();
        if(t-lastDeny>180000000L){lastDeny=t;mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.playDeniedSound();}
    }
    private Object lastConnection;
    private ServerLocks sent;
    private long revision,lastVersion;
    static void restore(ServerLocks state,cpw.mods.fml.common.network.simpleimpl.MessageContext ctx){
        Minecraft mc=Minecraft.func_71410_x();mc.func_152344_a(()->{
            Nfi n=ClickGuard.active;
            if(mc.func_147114_u()!=ctx.netHandler||n==null||mc.field_71439_g==null||state.revision<n.revision&&state.repairFor!=n.revision)return;
            if(state.repairFor>=0&&state.revision==0){
                n.revision=0;n.sent=null;n.sync();return;
            }
            n.favorites.update(mc);n.applyMovedBits(state.bits);n.favorites.gear=state.gear;n.favorites.mirrored&=state.bits;
            Policy.client.from(state.policy);n.favorites.save();n.revision=state.revision;
            n.sent=state;n.lastVersion=Policy.client.version;n.sync();
        });
    }
    void sync(){
        Minecraft m=Minecraft.func_71410_x();
        if(m.field_71439_g==null || m.func_147114_u()==null){if(lastConnection!=null)ServerConfigAccess.reset();Batch.supergiantConnection=null;lastConnection=null;sent=null;return;}
        if(!m.func_71387_A() && !Entry.remote)return;
        if(lastConnection!=m.func_147114_u()){
            favorites.update(m);revision=0;
            if(!m.func_71387_A())ServerConfigAccess.request();
        }
        int flags=bypassHeld()?0:3;
        if(lastConnection==m.func_147114_u() && sent!=null && sent.bits==favorites.bits && sent.gear==favorites.gear &&
           sent.flags==flags && lastVersion==Policy.client.version)return;
        ServerLocks previous=lastConnection==m.func_147114_u()?sent:null;
        lastConnection=m.func_147114_u();
        sent=new ServerLocks(favorites.bits,flags);
        sent.gear=favorites.gear;sent.revision=++revision;sent.policy.from(Policy.client);lastVersion=Policy.client.version;
        LockDelta delta=LockDelta.between(previous,sent);
        if(delta==null)Entry.network.sendToServer(sent);
        else Entry.network.sendToServer(delta);
    }
    void set(int i,boolean value) {
        if(i>=BagBridge.FIRST){
            if(favorites.locked(i)!=value){
                sorting.change(favorites,i,true);
                if(favorites.locked(i)!=value)return;
                mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.toggled(value);sound(value?1.35f:0.95f);
            }
            return;
        }
        long mask=Favorites.mask(i);
        int gear=PlayerSlots.gearBit(i);
        if((mask==0 && gear==0) || favorites.locked(i)==value)return;
        favorites.gear^=gear;
        favorites.bits^=mask;
        if(i<41&&!value){Policy.client.reset(i);Policy.client.version++;}
        else if(i<41)Policy.client.remembers(i,Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70301_a(i));
        if(i<41)sorting.change(favorites,i,options.sync && Minecraft.func_71410_x().func_71401_C()!=null);
        favorites.save();
        if(gesture==null)sync();
        mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback.toggled(value);sound(value?1.35f:0.95f);
    }
    void paint(Slot s) {
        int i=index(s);
        if(i<0 || visited.get(i))return;
        visited.set(i);
        if(adding && !(rules().general.lockEmptySlots&&!rules().general.autoUnlockEmptySlots) && !s.func_75216_d())return;
        set(i,adding);
    }
    @SubscribeEvent public void open(GuiOpenEvent e){gesture=null;swallowed=0;}
    @Cancelable
    private static final class Input extends Event {}

    public static boolean input(GuiScreen screen, boolean mouse) {
        Nfi instance = ClickGuard.active;
        if (instance == null || !(screen instanceof GuiContainer)) return false;
        Input event = new Input();
        if (mouse) instance.mouse((GuiContainer) screen, event);
        else instance.keyboard((GuiContainer) screen, event);
        return event.isCanceled();
    }

    private void mouse(GuiContainer g, Event e) {
        int button=Mouse.getEventButton();
        boolean down=Mouse.getEventButtonState();
        Minecraft mc=Minecraft.func_71410_x();
        int x=Mouse.getEventX()*g.field_146294_l/Math.max(1,mc.field_71443_c);
        int y=g.field_146295_m-Mouse.getEventY()*g.field_146295_m/Math.max(1,mc.field_71440_d)-1;
        pointer(e,g,x,y,button,down,held(lock),bypassHeld(),Keyboard.isKeyDown(Keyboard.KEY_SPACE),
            Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)||Keyboard.isKeyDown(Keyboard.KEY_RSHIFT));
    }
    void pointer(Event e,GuiContainer g,int x,int y,int button,boolean down,
                 boolean marking,boolean bypassing,boolean space,boolean shift){
        if(button>=0 && button<=2){
            int bit=1<<button;
            boolean suppressed=(swallowed&bit)!=0;
            swallowed&=~bit;
            if(!down && suppressed){if(button==0){gesture=null;sync();}e.setCanceled(true);return;}
        }
        if(gesture==g && button==0 && !down){gesture=null;e.setCanceled(true);return;}
        if(gesture!=g||button!=-1)sync();
        Slot s=locate(g,x,y);
        int i=index(s);
        if(down&&button==1&&marking&&i>=0&&i<41&&favorites.locked(i)){
            e.setCanceled(true);
            if(Stacks.empty(Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70445_o())){pending=i;pendingWindow=g.field_147002_h.field_75152_c;}
            return;
        }
        if(gesture==g && button==-1 && Mouse.isButtonDown(0)){
            if(marking)paint(s);
            e.setCanceled(true);return;
        }
        if(button==0 && down && marking && i>=0){
            swallowed|=1;gesture=g;visited.clear();adding=!favorites.locked(i);
            paint(s);e.setCanceled(true);return;
        }
        if(bypassing)return;
        if(space && (button==0||button==1) && !marking && s!=null && rules().lockBehavior.preventQuickMove){
            boolean ae=Batch.playerSlot(g.field_147002_h,s)&&Batch.enabled(g);
            boolean bogo=sorting.available() && i>=0 && i<36;
            if(button==1 && down && !shift && sorting.available() && (g.field_147002_h instanceof net.minecraft.inventory.ContainerChest || ae) &&
                    Batch.sameItems(g,s)){
                swallowed|=2;e.setCanceled(true);return;
            }
            if((ae||bogo)&&ClickGuard.region(this,g.field_147002_h,s)){
                // The paired server filters both endpoints. Leave Bogo's shortcut recognition intact.
                if(Batch.paired()&&(bogo||Batch.nativeRegion(g.field_147002_h)))return;
                if(down&&!Policy.client.strict()&&(ae||g.field_147002_h instanceof net.minecraft.inventory.ContainerChest))
                    Batch.enqueue(this,g,s,button==1);
                else if(down)Audit.log("单端无法安全拆分整区转移",false);
                e.setCanceled(true);if(down)swallowed|=1<<button;
                return;
            }
        }
        if(button==2&&i<PlayerSlots.GEAR&&sorting.available()&&Batch.paired()&&!(g instanceof net.minecraft.client.gui.inventory.GuiContainerCreative))return;
        boolean click=button>=0 && button<=2;
        boolean dragging=button==-1 && (Mouse.isButtonDown(0)||Mouse.isButtonDown(1));
        if(dragging && ((swallowed&1)!=0 && Mouse.isButtonDown(0) ||
                         (swallowed&2)!=0 && Mouse.isButtonDown(1))){e.setCanceled(true);return;}
        Minecraft game=Minecraft.func_71410_x();
        ClickType kind=shift?ClickType.QUICK_MOVE:dragging?ClickType.QUICK_CRAFT:ClickType.PICKUP;
        boolean protectedAction=favorites.locked(i)&&(i>=PlayerSlots.GEAR||Policy.client.block(rules(),i,s,kind,button,game.field_71439_g.field_71071_by.func_70445_o(),Entry.remote&&!game.func_71387_A()));
        if((click||dragging||Mouse.getEventDWheel()!=0)&&protectedAction){
            if(click && !down)cancelDrag(g);
            Audit.log("玩家格 #"+i+" · "+kind+" · "+g.getClass().getName(),false);
            swallow(e,button,down);return;
        }
        if(down && button>=0 && blocksKey(button-100,i))swallow(e,button,true);
    }
    // A press in an unlocked slot can finish on a protected one.
    private static void cancelDrag(GuiContainer g){
        try{
            java.lang.reflect.Field drag=GuiContainer.class.getDeclaredField("field_147007_t");
            drag.setAccessible(true);
            drag.setBoolean(g,false);
            java.lang.reflect.Field slots=GuiContainer.class.getDeclaredField("field_147008_s");
            slots.setAccessible(true);
            ((java.util.Set<?>)slots.get(g)).clear();
        }catch(ReflectiveOperationException|RuntimeException ignored){}
    }
    private boolean denies(int i,Policy.Action a,boolean base){
        return favorites.locked(i)&&Policy.client.denies(i,a,base,online());
    }
    private boolean denyDrop(int i){
        return denies(i,net.minecraft.client.gui.GuiScreen.func_146271_m()?Policy.Action.THROW:Policy.Action.DROP,rules().lockBehavior.preventDrop);
    }
    private boolean denySwap(int i,int j,Policy.Action a){
        boolean base=rules().lockBehavior.preventSwap;
        return denies(i,a,base)||denies(j,a,base);
    }
    boolean blocksKey(int code,int i) {
        if(code==0)return false;
        GameSettings gs=Minecraft.func_71410_x().field_71474_y;
        boolean here=favorites.locked(i);
        if(code==gs.field_74316_C.func_151463_i() && denyDrop(i))return true;

        for(int j=0;j<9;j++)if(code==gs.field_151456_ac[j].func_151463_i() && denySwap(i,j,Policy.Action.SWAP))return true;
        return false;
    }
    private void keyboard(GuiContainer g, Event e) {
        if (!Keyboard.getEventKeyState()) return;
        int code=Keyboard.getEventKey();
        if(code<=0)return;
        sync();
        if(bypassHeld())return;
        Slot s=under(g,Mouse.getX(),Mouse.getY());
        if(s!=null && blocksKey(code,index(s)))deny(e);
    }
    // Consume only the action's pending presses, leaving other bindings on the same key intact.
    void guardWorld() {
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null || mc.field_71462_r!=null || bypassHeld())return;
        int active=mc.field_71439_g.field_71071_by.field_70461_c;
        if(denyDrop(active))consume(mc.field_71474_y.field_74316_C);
    }
    void consume(KeyBinding key) {
        while(key.func_151468_f())deny(null);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void keys(InputEvent.KeyInputEvent e){sync();guardWorld();}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public void buttons(InputEvent.MouseInputEvent e){guardWorld();}
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc=Minecraft.func_71410_x();
        if(e.phase==TickEvent.Phase.START){
            favorites.update(mc);Batch.tick(this,mc);
            if(mc.field_71439_g==null){keptAfterDeath=0;pressed=0;pending=-1;gesture=null;swallowed=0;}
            else if(mc.field_71439_g.func_110143_aJ()<=0)keptAfterDeath=favorites.bits;
            else if(keptAfterDeath!=0&&mc.field_71439_g.field_70173_aa>40){
                keptAfterDeath&=favorites.bits;
                for(int i=0;i<PlayerSlots.size(mc.field_71439_g.field_71071_by);i++)if(!Stacks.empty(mc.field_71439_g.field_71071_by.func_70301_a(i)))keptAfterDeath&=~(1L<<i);
            }
            if(mc.field_71439_g!=null&&mc.field_71439_g.field_70173_aa%10==0)remember();
            if(mc.field_71439_g!=null && mc.field_71439_g.field_70173_aa>40 && mc.field_71439_g.func_110143_aJ()>0 && rules().general.autoUnlockEmptySlots)
                for(int i=0;i<PlayerSlots.size(mc.field_71439_g.field_71071_by);i++)if(favorites.locked(i)&&Stacks.empty(mc.field_71439_g.field_71071_by.func_70301_a(i))&&(death()==0||(keptAfterDeath&(1L<<i))==0))set(i,false);
            sync();guardWorld();
            if(gesture!=null && (gesture!=mc.field_71462_r || !Mouse.isButtonDown(0)))gesture=null;
        }else{
            if(pending>=0){
                int chosen=pending;pending=-1;
                if(mc.field_71439_g!=null&&mc.field_71462_r instanceof GuiContainer&&favorites.locked(chosen)&&((GuiContainer)mc.field_71462_r).field_147002_h.field_75152_c==pendingWindow){
                    mc.field_71439_g.func_71053_j();
                    mc.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(chosen));
                }
            }
            while(settings.func_151468_f())if(mc.field_71439_g!=null && mc.field_71462_r==null)
                mc.func_147108_a(new mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen(null));
        }
    }
    // ModularUI 2 renders in each widget's local coordinates, outside vanilla foreground.
    public static void widget(Slot s){
        Nfi n=ClickGuard.active;
        if(n==null||s==null)return;
        boolean preview=held(lock);
        if(!preview&&!n.favorites.any())return;
        int i=index(s);if(i<0)return;
        boolean on=n.favorites.locked(i);
        boolean show=preview&&(on||(rules().general.lockEmptySlots&&!rules().general.autoUnlockEmptySlots)||s.func_75216_d());
        if(!on&&!show)return;
        try(Markers m=new Markers()){
            if(show)m.preview(1,1,on);
            else m.lock(1,1,n.options.style,bypassHeld());
        }
    }
    public static void foreground(GuiContainer g) {
        if (ClickGuard.active != null) ClickGuard.active.draw(g);
    }

    private void draw(GuiContainer g) {
        if(g.field_147002_h==null || Minecraft.func_71410_x().field_71439_g==null)return;
        boolean preview=held(lock),skip=bypassHeld();
        if(!preview && !favorites.any())return;
        try(Markers m=new Markers(origin(g, LEFT),origin(g, TOP))){
            for(Slot s:PlayerSlots.slots(g.field_147002_h)){
                int i=index(s);
                if(i<0)continue;
                boolean on=favorites.locked(i);
                if(preview && (on || (rules().general.lockEmptySlots&&!rules().general.autoUnlockEmptySlots) || s.func_75216_d()))
                    m.preview(s.field_75223_e,s.field_75221_f,on);
                else if(on)m.lock(s.field_75223_e,s.field_75221_f,options.style,skip);
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public void beginHud(RenderGameOverlayEvent.Pre e){
        if(e.type!=RenderGameOverlayEvent.ElementType.HOTBAR)return;
        Minecraft mc=Minecraft.func_71410_x();
        HudPositions.live.begin(options.hud&&favorites.bits!=0&&mc.field_71439_g!=null
            ?mc.field_71439_g.field_71071_by.field_70462_a:null,
            e.resolution.func_78326_a(),e.resolution.func_78328_b());
    }
    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e){
        if(e.type==RenderGameOverlayEvent.ElementType.HOTBAR)HudPositions.live.finish();
        if(!options.hud || favorites.bits==0 || e.type!=RenderGameOverlayEvent.ElementType.HOTBAR)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null || mc.field_71474_y.field_74319_N)return;
        try(Markers m=new Markers()){
            for(int i=0;i<9;i++)if(favorites.locked(i))
                m.lock(HudPositions.live.x(i),HudPositions.live.y(i),options.style,bypassHeld());
        }
    }
}
