package dragonskills.effect;

import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/** Mana, which belongs to Dragon Grimoires: looked up by name, so that this mod works without it. */
public final class MageSkills {
    private static final Identifier MANA = Identifier.parse("dragon_grimoires:mana"), MAX_MANA = Identifier.parse("dragon_grimoires:max_mana");
    /** mana for each point of damage that the shield takes */
    private static final float SHIELD_PRICE = 4;

    private MageSkills() {
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static AttachmentType<Float> mana() {
        return (AttachmentType<Float>) NeoForgeRegistries.ATTACHMENT_TYPES.getOptional(MANA).orElse(null);
    }

    /** More than four fifths of all the mana there can be. */
    static boolean overflows(ServerPlayer player) {
        if (!Skill.OVERFLOW.has(player)) return false;
        AttachmentType<Float> type = mana();
        Optional<Holder.Reference<Attribute>> max = BuiltInRegistries.ATTRIBUTE.get(MAX_MANA);
        return type != null && max.isPresent() && player.getData(type) >= player.getAttributeValue(max.get()) * 0.8;
    }

    /** @return how much of the damage the mana takes */
    static float shield(ServerPlayer player, float damage) {
        AttachmentType<Float> type = mana();
        if (type == null || damage <= 0) return 0;
        float mana = player.getData(type), taken = Math.min(damage, mana / SHIELD_PRICE);
        if (taken < 0.05F) return 0;
        player.setData(type, mana - taken * SHIELD_PRICE);
        player.level().sendParticles(ParticleTypes.ENCHANT, player.getX(), player.getY(0.6), player.getZ(), 14, 0.4, 0.5, 0.4, 0.4);
        return taken;
    }

    /** All the mana there can be. */
    static float most(ServerPlayer player) {
        return BuiltInRegistries.ATTRIBUTE.get(MAX_MANA).map(max -> (float) player.getAttributeValue(max)).orElse(0F);
    }

    static void give(ServerPlayer player, float amount) {
        AttachmentType<Float> type = mana();
        if (type != null && amount > 0) player.setData(type, Math.min(Math.max(most(player), player.getData(type)), player.getData(type) + amount));
    }

    /** What an archmage gets back for a kill with a spell. */
    static void refill(ServerPlayer player) {
        AttachmentType<Float> type = mana();
        Optional<Holder.Reference<Attribute>> max = BuiltInRegistries.ATTRIBUTE.get(MAX_MANA);
        if (type == null || max.isEmpty()) return;
        float most = (float) player.getAttributeValue(max.get());
        player.setData(type, Math.min(most, player.getData(type) + most * 0.2F));
        player.level().sendParticles(ParticleTypes.WITCH, player.getX(), player.getY(0.6), player.getZ(), 12, 0.4, 0.6, 0.4, 0);
    }

    // ---- called when a spell of Dragon Grimoires is cast, and by what draws its price

    public static int price(Player player, int mana) {
        return Math.max(1, Math.round(mana * (1 - Skill.FRUGAL.percent(player))));
    }

    public static int cooldown(Player player, int ticks) {
        return Math.round(ticks * (1 - Skill.QUICK_MIND.percent(player)));
    }

    public static void onCast(ServerPlayer player, float mana) {
        Progress.gain(player, "cast", mana / 10);
    }
}
