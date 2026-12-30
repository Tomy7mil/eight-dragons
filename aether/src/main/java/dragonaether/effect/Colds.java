package dragonaether.effect;

import dragonaether.DragonAether;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

/** The kinds of cold in this world: what it does to a body, and what helps against it. */
@EventBusSubscriber(modid = DragonAether.ID)
public final class Colds {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, DragonAether.ID);
    private static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, DragonAether.ID);

    /** For the cold what resistance to fire is for the heat: also liquid aether does nothing. */
    public static final DeferredHolder<MobEffect, MobEffect> RESISTANCE = EFFECTS.register("cold_resistance", () -> new Plain(MobEffectCategory.BENEFICIAL, 0x9CD8FF));
    /** Blows with frost on their edge. */
    public static final DeferredHolder<MobEffect, MobEffect> EDGE = EFFECTS.register("rime_edge", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xD8F2FF));
    /** What the dead of the fortresses leave in a wound, as wither skeletons leave the withering: the life goes out bit by bit, as fast as there. */
    public static final DeferredHolder<MobEffect, MobEffect> TORPOR = EFFECTS.register("torpor", Torpor::new);

    public static final ResourceKey<DamageType> LIQUID = damage("liquid_aether"), RIME = damage("rime"), LETHARGY = damage("torpor"), SUNRAY = damage("solstice"),
            /** the frost that goes on; the shot of an ice blaze, the ball of a skyray, and its burst */
            FROSTBURN = damage("frostburn"), SHOT = damage("frost_shot"), HAIL = damage("hail"), BURST = damage("hail_burst");
    /** all of them that are for the cold what fire is for the heat */
    public static final TagKey<DamageType> FROSTS = TagKey.create(Registries.DAMAGE_TYPE, DragonAether.id("frost"));
    /** who swims in liquid aether, or walks on it */
    public static final TagKey<EntityType<?>> AT_HOME = TagKey.create(Registries.ENTITY_TYPE, DragonAether.id("at_home_in_cold"));

    static {
        brew("cold_resistance", "cold_resistance", RESISTANCE, 3600, 0);
        brew("long_cold_resistance", "cold_resistance", RESISTANCE, 9600, 0);
        brew("rime_edge", "rime_edge", EDGE, 3600, 0);
        brew("long_rime_edge", "rime_edge", EDGE, 9600, 0);
        brew("strong_rime_edge", "rime_edge", EDGE, 1800, 1);
    }

    private static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int colour) {
            super(category, colour);
        }
    }

    private static final class Torpor extends MobEffect {
        Torpor() {
            super(MobEffectCategory.HARMFUL, 0x5C74C8);
        }

        @Override
        public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplifier) {
            mob.hurtServer(level, source(level, LETHARGY, null, null), 1);
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % Math.max(1, 40 >> amplifier) == 0;
        }
    }

    private Colds() {
    }

    private static ResourceKey<DamageType> damage(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, DragonAether.id(name));
    }

    private static void brew(String id, String name, DeferredHolder<MobEffect, MobEffect> effect, int ticks, int amplifier) {
        POTIONS.register(id, () -> new Potion(DragonAether.ID + "." + name, new MobEffectInstance(effect, ticks, amplifier)));
    }

    public static void register(IEventBus bus) {
        EFFECTS.register(bus);
        POTIONS.register(bus);
    }

    public static DamageSource source(ServerLevel level, ResourceKey<DamageType> type, @Nullable Entity direct, @Nullable Entity cause) {
        return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type), direct, cause);
    }

    /** Whether no cold does anything to somebody. */
    public static boolean safe(LivingEntity who) {
        return who.hasEffect(RESISTANCE) || who.is(AT_HOME);
    }

    /** A small bite of cold, as from a block of rime or from white fire: as much as magma and fire. */
    public static void bite(ServerLevel level, LivingEntity who, float damage) {
        if (!safe(who)) who.hurtServer(level, source(level, RIME, null, null), damage);
    }

    /** Chills somebody who was hit: slow for a while. */
    public static void chill(LivingEntity who, int ticks, int amplifier) {
        if (!safe(who)) who.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, amplifier));
    }

    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_FREEZING) || !event.getEntity().hasEffect(RESISTANCE)) return;
        event.getEntity().setTicksFrozen(0);
        // against a blow with cold in it, it helps by half; against the cold itself, altogether
        if (event.getSource().getEntity() == null) event.setCanceled(true);
        else event.setAmount(event.getAmount() * 0.5F);
    }

    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity who) || event.getSource().getDirectEntity() != who || event.getInflictedDamage() <= 0) return;
        MobEffectInstance edge = who.getEffect(EDGE);
        if (edge != null && event.getEntity().isAlive()) chill(event.getEntity(), 60 + 40 * edge.getAmplifier(), edge.getAmplifier());
    }

    /** The edge of rime cuts a bit deeper, and much deeper into what burns. */
    @SubscribeEvent
    public static void onStrike(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity who) || event.getSource().getDirectEntity() != who) return;
        MobEffectInstance edge = who.getEffect(EDGE);
        if (edge != null) event.setAmount(event.getAmount() + (1.5F + 1.5F * edge.getAmplifier()) * (event.getEntity().fireImmune() ? 2 : 1));
    }
}
