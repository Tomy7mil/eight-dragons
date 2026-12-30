package dragonrealms.faith;

import dragonrealms.DragonRealms;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** What a priest leaves on somebody, good or bad. What is not an attribute is in {@link Devotions}. */
final class Favour extends MobEffect {
    private final String name;

    Favour(String name, boolean good, int color) {
        super(good ? MobEffectCategory.BENEFICIAL : MobEffectCategory.HARMFUL, color);
        this.name = name;
    }

    Favour with(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        this.addAttributeModifier(attribute, DragonRealms.id("effect/" + this.name), amount, operation);
        return this;
    }
}
