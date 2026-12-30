package dragonrelics.effect;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jspecify.annotations.Nullable;

/** Mana belongs to Dragon Grimoires and is looked up by name: without that mod nothing here does anything. */
final class Mana {
    private static final Identifier MANA = Identifier.parse("dragon_grimoires:mana"), MAX = Identifier.parse("dragon_grimoires:max_mana");
    /** mana for each point of damage that the pendant takes */
    private static final float SHIELD_PRICE = 4;

    private Mana() {
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static AttachmentType<Float> type() {
        return (AttachmentType<Float>) NeoForgeRegistries.ATTACHMENT_TYPES.getOptional(MANA).orElse(null);
    }

    /** @return how much of the damage the mana takes */
    static float shield(ServerPlayer player, float damage) {
        AttachmentType<Float> type = type();
        if (type == null || damage <= 0) return 0;
        float mana = player.getData(type), taken = Math.min(damage, mana / SHIELD_PRICE);
        if (taken < 0.05F) return 0;
        player.setData(type, mana - taken * SHIELD_PRICE);
        return taken;
    }

    static void gain(ServerPlayer player, float mana) {
        AttachmentType<Float> type = type();
        var max = BuiltInRegistries.ATTRIBUTE.get(MAX);
        if (type != null && max.isPresent()) player.setData(type, Math.min((float) player.getAttributeValue(max.get()), player.getData(type) + mana));
    }

    /** More power for the spells of a school. */
    static void power(ServerPlayer player, String school, String name, float amount) {
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("dragon_grimoires:" + school + "_power")).orElse(null);
        if (attribute != null) Power.modify(player, attribute, name + "_" + school, amount, AttributeModifier.Operation.ADD_VALUE);
    }
}
