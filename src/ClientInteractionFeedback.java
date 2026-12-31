package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundRegistry;
import java.util.Set;

public final class ClientInteractionFeedback {
    private static long lastDenial;

    private ClientInteractionFeedback() {}

    public static void toggled(boolean locked) {
        net.minecraft.client.entity.EntityPlayerSP player = Minecraft.func_71410_x().field_71439_g;
        if (player == null || !ConfigManager.getInstance().getConfig().feedback.showVisualFeedback) return;
        
        ChatComponentTranslation message = new ChatComponentTranslation(locked
            ? "text.neo_favorite_items.slot_marked" : "text.neo_favorite_items.slot_unmarked");
        message.func_150256_b().func_150238_a(locked ? EnumChatFormatting.GOLD : EnumChatFormatting.GRAY);
        Minecraft.func_71410_x().field_71456_v.func_110326_a(message.func_150254_d(), false);
    }

    public static void playDeniedSound() {
        NeoFavoriteItemsConfig.Feedback feedback = ConfigManager.getInstance().getConfig().feedback;
        long now = Minecraft.func_71386_F();
        if (!feedback.playSoundFeedback || now - lastDenial < 80) return;
        lastDenial = now;
        configuredSound(feedback,1f);
    }

    public static void playToggleSound(float pitchFactor) {
        NeoFavoriteItemsConfig.Feedback feedback = ConfigManager.getInstance().getConfig().feedback;
        if (feedback.playSoundFeedback) configuredSound(feedback,pitchFactor);
    }

    private static void configuredSound(NeoFavoriteItemsConfig.Feedback feedback,float pitchFactor) {
        ResourceLocation id=soundId(feedback.feedbackSound);
        play(id==null?new ResourceLocation("minecraft:gui.button.press"):id,
            feedback.feedbackPitch * pitchFactor, feedback.feedbackVolume);
    }

    static ResourceLocation soundId(String name) {
        if (name == null || name.trim().isEmpty()) return null;
        try {
            ResourceLocation id = new ResourceLocation(name.trim());
            return Minecraft.func_71410_x().func_147118_V().func_147680_a(id) != null ? id : null;
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    static Set<ResourceLocation> sounds() {
        SoundHandler handler = Minecraft.func_71410_x().func_147118_V();
        SoundRegistry registry = cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(
            SoundHandler.class, handler, "field_147697_e", "sndRegistry");
        return registry.func_148742_b();
    }

    static ISound play(ResourceLocation id, float pitch, float volume) {
        if (id == null) return null;
        ISound sound = new PositionedSoundRecord(id, Compat.clamp(volume, 0f, 1f),
            Compat.clamp(pitch, 0f, 2f), 0, 0, 0);
        Minecraft.func_71410_x().func_147118_V().func_147682_a(sound);
        return sound;
    }
}
