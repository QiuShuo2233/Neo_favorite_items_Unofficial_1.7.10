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
import static mycraft.yuyears.neofavoriteitems.legacy.Smoke.*;

final class Me130 {
    static int x,y,z;
    static IDefinitions defs;
    static void install(EntityPlayerMP p){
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
    }
    static void verify(EntityPlayerMP p){
        IGridHost drive=(IGridHost)p.field_70170_p.func_147438_o(x,y,z);
        IGridNode n=drive.getGridNode(ForgeDirection.UNKNOWN);
        IGrid grid=n.getGrid();
        check(n.isActive()&&((IEnergyGrid)grid.getCache(IEnergyGrid.class)).isNetworkPowered(),"ME powered");
        check(!((ICraftingGrid)grid.getCache(ICraftingGrid.class)).getCpus().isEmpty(),"ME cpu");
        appeng.api.storage.IMEMonitor<IAEItemStack> inv=((IStorageGrid)grid.getCache(IStorageGrid.class)).getItemInventory();
        PlayerSource src=new PlayerSource(p,null);
        check(inv.injectItems(AEItemStack.create(stack(13)),Actionable.MODULATE,src)==null,"ME insert");
        check(inv.extractItems(AEItemStack.create(stack(18)),Actionable.SIMULATE,src).getStackSize()==13,"ME simulated");
        check(inv.extractItems(AEItemStack.create(stack(18)),Actionable.MODULATE,src).getStackSize()==13,"ME extracted");
        check(inv.extractItems(AEItemStack.create(stack(1)),Actionable.SIMULATE,src)==null,"ME empty");
        System.out.println("NFI_130 powered ME drive and CPU present PASS");
    }
}
