package mycraft.yuyears.neofavoriteitems.legacy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import cpw.mods.fml.client.IModGuiFactory;
import java.util.Set;
public final class Factory implements IModGuiFactory {
    public void initialize(Minecraft mc){}
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen.class;
    }
    public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement option) { return null; }
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories(){return java.util.Collections.emptySet();}
}
