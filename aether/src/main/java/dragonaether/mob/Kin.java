package dragonaether.mob;

import dragonaether.DragonAether;
import dragonaether.Voices;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.storage.ValueInput;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Every creature of the Aether is one of the Nether in another body: it is of the same class, so it thinks, strikes and gives in as that one does, now and in whatever the game makes of them later.
 * What is different is said here: whom they take for whom, and their voices. That gold is silver and fire is frost for them is in {@link dragonaether.mixin} and asks {@link #now()}.
 */
public final class Kin {
    /** who thinks at the moment, for those questions of the game that do not say who asks */
    private static final ThreadLocal<LivingEntity> NOW = new ThreadLocal<>();
    private static @Nullable Map<EntityType<?>, EntityType<?>> twins;

    private Kin() {
    }

    /** Whether a cowling is thinking now, and not a piglin. */
    public static boolean now() {
        return NOW.get() != null;
    }

    static void as(LivingEntity who, Runnable what) {
        as(who, () -> {
            what.run();
            return null;
        });
    }

    static <T> T as(LivingEntity who, Supplier<T> what) {
        LivingEntity before = NOW.get();
        NOW.set(who);
        try {
            return what.get();
        } finally {
            if (before == null) NOW.remove();
            else NOW.set(before);
        }
    }

    /** The creature of the Nether that this one stands for, or null. */
    public static @Nullable EntityType<?> twin(EntityType<?> type) {
        if (twins == null) {
            Map<EntityType<?>, EntityType<?>> all = new IdentityHashMap<>();
            all.put(Creatures.COWLING.get(), EntityTypes.PIGLIN);
            all.put(Creatures.COWLING_BRUTE.get(), EntityTypes.PIGLIN_BRUTE);
            all.put(Creatures.ZOMBIFIED_COWLING.get(), EntityTypes.ZOMBIFIED_PIGLIN);
            all.put(Creatures.AUROCHS.get(), EntityTypes.HOGLIN);
            all.put(Creatures.ZOMBIFIED_AUROCHS.get(), EntityTypes.ZOGLIN);
            all.put(Creatures.ICE_BLAZE.get(), EntityTypes.BLAZE);
            all.put(Creatures.SKYRAY.get(), EntityTypes.GHAST);
            all.put(Creatures.HOAR_SKELETON.get(), EntityTypes.WITHER_SKELETON);
            all.put(Creatures.ICE_SLIME.get(), EntityTypes.MAGMA_CUBE);
            all.put(Creatures.SNOWSTRIDER.get(), EntityTypes.STRIDER);
            twins = all;
        }
        return twins.get(type);
    }

    /** "Is that a hoglin?", asked by somebody who should also know an aurochs. */
    public static boolean stands(Entity who, Object kind) {
        return twin(who.getType()) == kind;
    }

    /** What a creature of the Aether says where its twin would say something else. */
    public static SoundEvent voice(SoundEvent said) {
        return Voices.of(said);
    }

    // ---- those of older worlds

    private static final List<Holder<Attribute>> STRENGTH = List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.MOVEMENT_SPEED, Attributes.FLYING_SPEED, Attributes.FOLLOW_RANGE, Attributes.KNOCKBACK_RESISTANCE, Attributes.ATTACK_KNOCKBACK, Attributes.STEP_HEIGHT);

    /** Whoever was born before version 27 had a strength of its own, and it is written down with it: it gets that of its twin. */
    @SuppressWarnings("unchecked")
    static void renew(LivingEntity who, ValueInput input) {
        if (input.getBooleanOr("twin", false) || !DefaultAttributes.hasSupplier(who.getType())) return;
        AttributeSupplier now = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) who.getType());
        for (Holder<Attribute> a : STRENGTH) {
            AttributeInstance own = who.getAttribute(a);
            if (own != null && now.hasAttribute(a)) own.setBaseValue(now.getBaseValue(a));
        }
    }

    /** Whether it was a calf when calves were creatures of their own. */
    static boolean wasCalf(ValueInput input) {
        return input.getStringOr("id", "").equals(DragonAether.ID + ":cowling_calf");
    }
}
