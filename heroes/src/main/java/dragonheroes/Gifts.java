package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/** What every lineage can do with a key. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Gifts {
    /** @param ready game time when it can be used again; length: how long it took, for the picture */
    public record Wait(long ready, int length) {
        public static final Wait NONE = new Wait(0, 1);
        static final MapCodec<Wait> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.LONG.fieldOf("ready").forGetter(Wait::ready), Codec.INT.fieldOf("length").forGetter(Wait::length)).apply(i, Wait::new));
        static final StreamCodec<ByteBuf, Wait> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Wait::ready, ByteBufCodecs.VAR_INT, Wait::length, Wait::new);
    }

    /** something that goes on for some ticks */
    interface Going {
        void tick(ServerPlayer player, int age);
    }

    private static final class Run {
        final Going going;
        final int ticks;
        int age;

        Run(Going going, int ticks) {
            this.going = going;
            this.ticks = ticks;
        }
    }

    private static final Map<UUID, List<Run>> GOING = new HashMap<>();

    private Gifts() {
    }

    /** seconds until it is ready again */
    public static int wait(Race race) {
        return switch (race) {
            case FELINE -> 12;
            case FAE -> 20;
            case DRAGONBORN, TRITON -> 25;
            case ELF, STONEKIN -> 35;
            case TIEFLING, REVENANT -> 45;
            case ORC, DWARF -> 60;
            case LYCAN -> 75;
            case HUMAN -> 90;
        };
    }

    public static boolean ready(Player player) {
        return player.level().getGameTime() >= player.getData(Content.GIFT).ready();
    }

    static void use(ServerPlayer player) {
        Race race = Traits.race(player);
        if (race == null || !player.isAlive() || player.isSpectator() || !ready(player)) return;
        if (!act(player.level(), player, race)) return;
        int ticks = Math.round(wait(race) * 20 * Talents.haste(player));
        player.setData(Content.GIFT, new Wait(player.level().getGameTime() + (player.isCreative() ? 20 : ticks), player.isCreative() ? 20 : ticks));
    }

    /** grows with the level, slowly */
    private static float strength(ServerPlayer player) {
        return Math.min(18, 5 + Stat.level(Hero.of(player)) * 0.16F);
    }

    static List<LivingEntity> foes(ServerLevel level, ServerPlayer player, Vec3 at, double r, Predicate<LivingEntity> which) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().move(at.subtract(player.position())).inflate(r, r * 0.6, r), e -> e != player && e.isAlive() && !e.isSpectator() && !friend(player, e) && which.test(e));
    }

    static boolean friend(ServerPlayer player, LivingEntity e) {
        return Allies.spared(player, e);
    }

    static void effect(LivingEntity to, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int power) {
        to.addEffect(new MobEffectInstance(effect, ticks, power, false, true, true));
    }

    static void sound(ServerLevel level, ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, player, sound, SoundSource.PLAYERS, volume, pitch);
    }

    static void go(ServerPlayer player, int ticks, Going going) {
        GOING.computeIfAbsent(player.getUUID(), _ -> new java.util.ArrayList<>()).add(new Run(going, ticks));
    }

    static void push(ServerPlayer player, Vec3 speed) {
        player.setDeltaMovement(speed);
        player.syncVelocity = true;
        player.resetFallDistance();
    }

    static DamageSource magic(ServerPlayer player) {
        return player.damageSources().indirectMagic(player, player);
    }

    private static boolean act(ServerLevel level, ServerPlayer player, Race race) {
        Vec3 at = player.position(), look = player.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize();
        float power = strength(player);
        switch (race) {
            case HUMAN -> {   // determination: gets up again
                player.heal(player.getMaxHealth() * 0.35F);
                player.getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).map(MobEffectInstance::getEffect).toList().forEach(player::removeEffect);
                effect(player, MobEffects.RESISTANCE, 100, 0);
                effect(player, MobEffects.STRENGTH, 160, 0);
                sound(level, player, SoundEvents.TOTEM_USE, 0.4F, 1.4F);
                Fx.level(player);
            }
            case ELF -> {   // step of the forest: gone among the leaves
                effect(player, MobEffects.INVISIBILITY, 120, 0);
                effect(player, MobEffects.SPEED, 120, 1);
                for (LivingEntity e : foes(level, player, at, 24, e -> e instanceof Mob m && m.getTarget() == player)) ((Mob) e).setTarget(null);
                push(player, flat.scale(1.1).add(0, 0.35, 0));
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1, at.z, 24, 0.5, 0.7, 0.5, 0);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "SUMMON", "VENOM", at, 1.6F, 20);
                sound(level, player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F, 1.3F);
            }
            case DWARF -> {   // anvil skin
                effect(player, MobEffects.RESISTANCE, 200, 1);
                effect(player, MobEffects.ABSORPTION, 300, 1);
                sound(level, player, SoundEvents.ANVIL_LAND, 0.6F, 0.7F);
                Fx.wave(level, at, ParticleTypes.CRIT, 30, 0.6);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "SHOCKWAVE", "GOLD", at, 3, 16);
            }
            case ORC -> {   // war cry
                effect(player, MobEffects.STRENGTH, 200, 1);
                for (ServerPlayer ally : level.players()) if (ally != player && ally.distanceToSqr(player) < 144) effect(ally, MobEffects.STRENGTH, 200, 0);
                for (LivingEntity e : foes(level, player, at, 9, _ -> true)) {
                    effect(e, MobEffects.WEAKNESS, 120, 0);
                    effect(e, MobEffects.SLOWNESS, 80, 1);
                }
                sound(level, player, SoundEvents.RAVAGER_ROAR, 1, 0.9F);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "ROAR", "BLOOD", player.getEyePosition(), look, 6, 0, 24, player.getId());
                else Fx.wave(level, at, ParticleTypes.CLOUD, 36, 0.7);
            }
            case DRAGONBORN -> {   // breath of the colour of the scales
                Breath breath = Breath.of(Hero.of(player).look().main());
                sound(level, player, SoundEvents.ENDER_DRAGON_GROWL, 0.5F, 1.7F);
                go(player, 26, (p, age) -> breathe(p, age, breath, strength(p) * 0.42F));
            }
            case FELINE -> {   // pounce
                push(player, look.scale(1.25).add(0, 0.3, 0));
                sound(level, player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.1F);
                java.util.Set<UUID> hit = new java.util.HashSet<>();
                go(player, 14, (p, age) -> {
                    p.resetFallDistance();
                    for (LivingEntity e : foes(p.level(), p, p.position(), 1.4, e -> !hit.contains(e.getUUID()))) {
                        hit.add(e.getUUID());
                        e.hurtServer(p.level(), p.damageSources().playerAttack(p), power * 0.9F);
                        effect(e, MobEffects.SLOWNESS, 60, 1);
                        if (Fx.OLYMPUS) OlympusLink.fx(p.level(), "SLASH", "BLOOD", e.position().add(0, 1, 0), p.getLookAngle(), 2.4F, age % 2, 8, -1);
                        p.level().sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.6), e.getZ(), 1, 0, 0, 0, 0);
                    }
                });
            }
            case LYCAN -> {   // howl
                effect(player, MobEffects.HASTE, 240, 1);
                effect(player, MobEffects.SPEED, 240, 1);
                effect(player, MobEffects.NIGHT_VISION, 700, 0);
                sound(level, player, SoundEvents.RAVAGER_ROAR, 0.7F, 1.6F);
                for (LivingEntity e : foes(level, player, at, 16, _ -> true)) effect(e, MobEffects.GLOWING, 200, 0);
                go(player, 240, (p, age) -> {
                    if (age % 24 == 0) p.heal(1);
                });
                if (Fx.OLYMPUS) OlympusLink.fx(level, "ROAR", "SOUL", player.getEyePosition(), look.add(0, 0.8, 0).normalize(), 5, 0, 24, player.getId());
            }
            case TIEFLING -> {   // pact of blood: life for mana and fire
                if (player.getHealth() <= 5) return false;
                player.setHealth(player.getHealth() - 4);
                mana(player, 1);
                for (LivingEntity e : foes(level, player, at, 5, _ -> true)) {
                    e.hurtServer(level, magic(player), power * 0.7F);
                    e.igniteForSeconds(5);
                }
                effect(player, MobEffects.STRENGTH, 160, 0);
                Fx.wave(level, at, ParticleTypes.FLAME, 48, 0.35);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "ERUPT", "BLOOD", at, 3.4F, 20);
                sound(level, player, SoundEvents.BLAZE_SHOOT.value(), 1, 0.7F);
            }
            case TRITON -> {   // tide
                float wet = player.isInWater() ? 1.6F : 1;
                for (LivingEntity e : foes(level, player, at.add(flat.scale(3)), 5, _ -> true)) {
                    e.hurtServer(level, magic(player), power * 0.6F * wet);
                    Vec3 away = e.position().subtract(at).normalize();
                    e.push(away.x * 1.4, 0.45, away.z * 1.4);
                    e.syncVelocity = true;
                }
                for (ServerPlayer ally : level.players()) if (ally.distanceToSqr(player) < 100) {
                    effect(ally, MobEffects.REGENERATION, 100, 1);
                    ally.clearFire();
                }
                player.clearFire();
                if (Fx.OLYMPUS) OlympusLink.fx(level, "WAVE", "WATER", at, flat, 3, 0.55F, 16, -1);
                Fx.wave(level, at, ParticleTypes.SPLASH, 60, 0.8);
                sound(level, player, SoundEvents.TRIDENT_RIPTIDE_2.value(), 0.8F, 1);
            }
            case FAE -> {   // fairy dust: up and floating
                push(player, new Vec3(look.x * 0.8, 1.15, look.z * 0.8));
                effect(player, MobEffects.SLOW_FALLING, 140, 0);
                effect(player, MobEffects.REGENERATION, 80, 0);
                go(player, 24, (p, _) -> p.level().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY(0.4), p.getZ(), 3, 0.3, 0.3, 0.3, 0.02));
                sound(level, player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 1.5F);
            }
            case REVENANT -> {   // takes the life of those around
                float taken = 0;
                for (LivingEntity e : foes(level, player, at, 7, _ -> true).stream().limit(8).toList()) {
                    if (e.hurtServer(level, magic(player), power * 0.7F)) taken += power * 0.35F;
                    if (Fx.OLYMPUS) OlympusLink.fx(level, "TETHER", "SOUL", e.position().add(0, e.getBbHeight() * 0.6, 0), player.position().add(0, 1, 0), 1, 0, 16, player.getId());
                    level.sendParticles(ParticleTypes.SOUL, e.getX(), e.getY(0.6), e.getZ(), 6, 0.2, 0.3, 0.2, 0.05);
                }
                if (taken == 0) return false;
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + Math.min(12, taken)));
                sound(level, player, SoundEvents.SOUL_ESCAPE.value(), 2, 0.8F);
            }
            case STONEKIN -> {   // tremor
                for (LivingEntity e : foes(level, player, at, 6, LivingEntity::onGround)) {
                    e.hurtServer(level, player.damageSources().playerAttack(player), power);
                    e.push(0, 0.6, 0);
                    e.syncVelocity = true;
                    effect(e, MobEffects.SLOWNESS, 70, 3);
                }
                if (Fx.OLYMPUS) {
                    OlympusLink.fx(level, "SHOCKWAVE", "EARTH", at, 6, 18);
                    OlympusLink.fx(level, "RUBBLE", "EARTH", at, 4, 24);
                } else Fx.wave(level, at, ParticleTypes.CAMPFIRE_COSY_SMOKE, 24, 0.2);
                sound(level, player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.2F, 0.8F);
            }
        }
        return true;
    }

    /** The element goes with the main colour of the scales. */
    private enum Breath {
        FIRE("FIRE", ParticleTypes.FLAME), ICE("FROST", ParticleTypes.SNOWFLAKE), LIGHTNING("THUNDER", ParticleTypes.ELECTRIC_SPARK), WATER("WATER", ParticleTypes.SPLASH),
        PLANT("VENOM", ParticleTypes.SPORE_BLOSSOM_AIR), EARTH("EARTH", ParticleTypes.CRIT), WIND("WIND", ParticleTypes.CLOUD), SOUL("SOUL", ParticleTypes.SOUL_FIRE_FLAME);

        final String theme;
        final ParticleOptions particle;

        Breath(String theme, ParticleOptions particle) {
            this.theme = theme;
            this.particle = particle;
        }

        static Breath of(int main) {
            return values()[Math.floorMod(main, values().length)];
        }
    }

    private static void breathe(ServerPlayer player, int age, Breath breath, float damage) {
        ServerLevel level = player.level();
        Vec3 look = player.getLookAngle(), mouth = player.getEyePosition().add(look.scale(0.5)).add(0, -0.2, 0);
        if (age % 2 == 0) {
            if (Fx.OLYMPUS) OlympusLink.fx(level, "BREATH", breath.theme, mouth, look, 7, 0, 12, player.getId());
            for (int i = 0; i < 5; i++) level.sendParticles(breath.particle, mouth.x, mouth.y, mouth.z, 0, look.x + player.getRandom().nextGaussian() * 0.13, look.y + player.getRandom().nextGaussian() * 0.13, look.z + player.getRandom().nextGaussian() * 0.13, 0.55);
        }
        if (age % 6 != 0) return;
        for (LivingEntity e : foes(level, player, player.position().add(look.scale(3.5)), 5, e -> {
            Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(mouth);
            return to.length() < 7.5 && to.normalize().dot(look) > 0.75 && player.hasLineOfSight(e);
        })) {
            e.damageCooldownTime = 0;
            e.hurtServer(level, magic(player), damage);
            switch (breath) {
                case FIRE, SOUL -> e.igniteForSeconds(4);
                case ICE -> effect(e, MobEffects.SLOWNESS, 60, 2);
                case LIGHTNING -> effect(e, MobEffects.WEAKNESS, 60, 0);
                case WATER -> e.clearFire();
                case PLANT -> effect(e, MobEffects.POISON, 80, 0);
                case EARTH -> effect(e, MobEffects.MINING_FATIGUE, 60, 1);
                case WIND -> {
                    e.push(look.x * 0.5, 0.2, look.z * 0.5);
                    e.syncVelocity = true;
                }
            }
        }
    }

    /** @param share of the most that the player can have */
    @SuppressWarnings("unchecked")
    static void mana(ServerPlayer player, float share) {
        var type = NeoForgeRegistries.ATTACHMENT_TYPES.getOptional(Identifier.parse("dragon_grimoires:mana"));
        var most = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("dragon_grimoires:max_mana"));
        if (type.isPresent() && most.isPresent()) player.setData((AttachmentType<Float>) type.get(), (float) player.getAttributeValue(most.get()) * share);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<Run> runs = GOING.get(player.getUUID());
        if (runs == null) return;
        if (!player.isAlive()) runs.clear();
        for (Run run : List.copyOf(runs)) {
            if (run.age < run.ticks) run.going.tick(player, run.age++);
            if (run.age >= run.ticks) runs.remove(run);
        }
        if (runs.isEmpty()) GOING.remove(player.getUUID());
    }

    /** Nothing that was going on goes on in another world. */
    @SubscribeEvent
    public static void onLeave(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        GOING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        GOING.clear();
    }
}
