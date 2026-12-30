package dragonheroes;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

import java.util.Optional;

/** Something that an attribute gets. The attribute is looked up late: it may belong to a mod that is not there. */
public record Boost(Identifier attribute, double amount, Operation operation) {
    static Boost add(String attribute, double amount) {
        return new Boost(Identifier.parse(attribute), amount, Operation.ADD_VALUE);
    }

    /** a share of the base value */
    static Boost base(String attribute, double amount) {
        return new Boost(Identifier.parse(attribute), amount, Operation.ADD_MULTIPLIED_BASE);
    }

    /** a share of everything */
    static Boost total(String attribute, double amount) {
        return new Boost(Identifier.parse(attribute), amount, Operation.ADD_MULTIPLIED_TOTAL);
    }

    static Boost[] spells(double amount) {
        String[] schools = {"fire", "ice", "lightning", "water", "plant", "earth", "wind", "arcane"};
        Boost[] all = new Boost[schools.length];
        for (int i = 0; i < all.length; i++) all[i] = add("dragon_grimoires:" + schools[i] + "_power", amount);
        return all;
    }

    public Optional<? extends Holder<Attribute>> holder() {
        return BuiltInRegistries.ATTRIBUTE.get(this.attribute);
    }
}
