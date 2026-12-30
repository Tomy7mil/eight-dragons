package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/** The berserker, who hurts more the more it hurts, and the sentinel, who does not move. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class WarriorWay {
    private static final int RHYTHM = 60, ANSWER = 40, CALM = 200, WIND = 2400;

    private WarriorWay() {
    }

    static float given(ServerPlayer player, LivingEntity target, Ways.Blow blow, Memory memory, long now) {
        float sum = 0;
        // all of it from a quarter of the health down
        if (Skill.BLOODLUST.has(player)) sum += Skill.BLOODLUST.percent(player) * Math.clamp((1 - player.getHealth() / player.getMaxHealth()) / 0.75F, 0, 1);
        if (Skill.GODSLAYER.has(player) && (target.is(Tags.EntityTypes.BOSSES) || target.getMaxHealth() >= 200)) sum += Skill.GODSLAYER.percent(player);
        if (blow == Ways.Blow.MELEE && memory.on(Skill.COUNTER, now)) {
            memory.last(Skill.COUNTER, 0);
            sum += Skill.COUNTER.percent(player);
        }
        return sum;
    }

    static float spared(ServerPlayer player, Memory memory) {
        return (Skill.ROOTED.has(player) && (player.isCrouching() || player.getKnownMovement().horizontalDistanceSqr() < 0.0005) ? Skill.ROOTED.percent(player) : 0) + (memory.foes >= 3 ? Skill.BASTION.percent(player) : 0);
    }

    /** The first blow after a while. */
    static float colossus(ServerPlayer player, Memory memory, long now) {
        if (!Skill.COLOSSUS.has(player) || now - memory.hurtAt < CALM) return 1;
        Ways.sparks(player.level(), ParticleTypes.CRIT, player, 14);
        player.level().playSound(null, player, SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.7F, 0.7F);
        return 0.5F;
    }

    static float guarded(LivingEntity target) {
        float best = 0;
        for (Player other : target.level().players())
            if (other instanceof ServerPlayer guard && Skill.GUARDIAN.has(guard) && guard.isAlive() && guard.distanceToSqr(target) <= 64 && SocialSkills.ally(guard, target)) best = Math.max(best, Skill.GUARDIAN.percent(guard));
        return 1 - best;
    }

    static void hurt(ServerLevel level, ServerPlayer player, boolean byFoe, Memory memory, long now) {
        if (byFoe) {
            memory.hurtAt = now;
            if (Skill.COUNTER.has(player)) memory.last(Skill.COUNTER, now + ANSWER);
        }
        if (!Ways.inDanger(player) || !Skill.SECOND_WIND.has(player) || !memory.may(Skill.SECOND_WIND, now, WIND)) return;
        player.heal(player.getMaxHealth() * Skill.SECOND_WIND.percent(player));
        Ways.sparks(level, ParticleTypes.HEART, player, 6);
        level.playSound(null, player, SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1, 1.3F);
    }

    static void afterHit(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source, float damage, Memory memory, long now) {
        memory.combo = now - memory.struckAt <= RHYTHM ? memory.combo + 1 : 1;
        memory.struckAt = now;
        if (Skill.BATTLE_RHYTHM.has(player)) rhythm(player, memory, now);
        ItemStack weapon = source.getWeaponItem();
        if (weapon != null && weapon.is(Combat.TWO_HANDED) && Skill.CLEAVE.has(player)) {
            int left = Math.round(Skill.CLEAVE.value(player));
            for (LivingEntity e : Ways.foes(player, target.position(), 3)) if (e != target && left-- > 0) {
                Ways.strike(level, player, e, damage * 0.4F);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY(0.5), e.getZ(), 1, 0, 0, 0, 0);
            }
        }
        if (Skill.EARTHSHAKER.has(player) && memory.combo % 4 == 0) {
            level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(0.1), target.getZ(), 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, target.getX(), target.getY(0.1), target.getZ(), 14, 1.6, 0.1, 1.6, 0.01);
            level.playSound(null, target, SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.8F, 0.9F);
            for (LivingEntity e : Ways.foes(player, target.position(), 4)) if (e != target) {
                Ways.strike(level, player, e, damage * Skill.EARTHSHAKER.percent(player));
                Ways.push(e, target.position(), 0.7, 0.35);
            }
        }
    }

    private static void rhythm(ServerPlayer player, Memory memory, long now) {
        Ways.lend(player, Attributes.ATTACK_SPEED, Skill.BATTLE_RHYTHM, now - memory.struckAt <= RHYTHM ? Math.min(5, memory.combo) * Skill.BATTLE_RHYTHM.percent(player) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    static void killed(ServerPlayer player) {
        ItemStack weapon = player.getMainHandItem();
        if (Skill.FIELD_REPAIR.has(player) && weapon.isDamaged()) weapon.setDamageValue(Math.max(0, weapon.getDamageValue() - Math.round(Skill.FIELD_REPAIR.value(player))));
    }

    /** The seal of a floor of a dungeon broke. */
    public static void seal(ServerPlayer player) {
        if (!Skill.SEAL_BREAKER.has(player)) return;
        float share = Skill.SEAL_BREAKER.percent(player);
        player.heal(player.getMaxHealth() * share);
        MageSkills.give(player, MageSkills.most(player) * share);
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 600, 0));
        Ways.sparks(player.level(), ParticleTypes.TOTEM_OF_UNDYING, player, 30);
    }

    static void tick(ServerLevel level, ServerPlayer player, Memory memory, long now) {
        rhythm(player, memory, now);
        if (!Skill.BASTION.has(player)) memory.foes = 0;
        else if (player.tickCount % 20 == 4) memory.foes = Ways.foes(player, player.position(), 8).size();
    }

    @SubscribeEvent
    public static void onPush(LivingKnockBackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && Skill.BASTION.has(player) && Memory.of(player).foes >= 3) event.setCanceled(true);
    }

    /** Bad things pass sooner. Asked by the mixin of effects. */
    public static MobEffectInstance shorter(ServerPlayer player, MobEffectInstance effect) {
        if (!Skill.UNBOWED.has(player) || effect.getEffect().value().isBeneficial() || effect.getEffect().value().isInstantaneous() || effect.isInfiniteDuration() || effect.getDuration() < 20) return effect;
        return new MobEffectInstance(effect.getEffect(), Math.round(effect.getDuration() * (1 - Skill.UNBOWED.percent(player))), effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon());
    }
}
