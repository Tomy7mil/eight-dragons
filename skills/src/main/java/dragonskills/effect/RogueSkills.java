package dragonskills.effect;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Jumping in the air, not being hit, and not being seen. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class RogueSkills {
    private static final int HIDE_AFTER = 40, HIDE_WAIT = 100;

    private RogueSkills() {
    }

    static boolean evade(ServerLevel level, ServerPlayer player) {
        if (!Skill.EVASION.roll(player)) return false;
        level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.5), player.getZ(), 10, 0.3, 0.5, 0.3, 0.05);
        level.playSound(null, player, SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.PLAYERS, 1, 1.5F);
        RogueWay.evaded(player);
        return true;
    }

    static float given(ServerLevel level, ServerPlayer player, LivingEntity target) {
        float factor = 1;
        if (Skill.BACKSTAB.has(player) && behind(player, target)) {
            factor += Skill.BACKSTAB.percent(player);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.6), target.getZ(), 6, 0.2, 0.2, 0.2, 0.2);
        }
        if (Memory.of(player).hidden) factor *= 1 + Skill.SHADOW_MASTER.percent(player);
        reveal(player);
        return factor;
    }

    /** Something on the blade. */
    static void afterHit(ServerPlayer player, LivingEntity target, DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || !weapon.is(Combat.LIGHT) && !weapon.is(Combat.THROWN) || !Skill.POISONED_EDGE.roll(player)) return;
        // what is dead already does not mind poison
        target.addEffect(new MobEffectInstance(target.isInvertedHealAndHarm() ? MobEffects.WITHER : MobEffects.POISON, RogueWay.venom(player, 100), 0), player);
    }

    /** Within 60 degrees of the back of the target. */
    static boolean behind(LivingEntity attacker, LivingEntity target) {
        Vec3 look = Vec3.directionFromRotation(0, target.yBodyRot), towards = target.position().subtract(attacker.position()).multiply(1, 0, 1).normalize();
        return look.dot(towards) > 0.5;
    }

    // ---- the master of shadows

    private static void hide(ServerPlayer player, Memory memory) {
        memory.hidden = true;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32), m -> m.getTarget() == player)) mob.setTarget(null);
        player.level().sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY(0.4), player.getZ(), 24, 0.3, 0.5, 0.3, 0.02);
        player.level().playSound(null, player, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.5F, 1.2F);
    }

    private static void reveal(ServerPlayer player) {
        Memory memory = Memory.of(player);
        memory.still = 0;
        if (!memory.hidden) return;
        memory.hidden = false;
        memory.hideAt = player.level().getGameTime() + HIDE_WAIT;
        player.removeEffect(MobEffects.INVISIBILITY);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Memory memory = Memory.of(player);
        if (player.onGround() || player.isInWater() || player.onClimbable()) memory.jumped = 0;
        if (!Skill.SHADOW_MASTER.has(player) || !player.isCrouching()) {
            if (memory.still > 0) reveal(player);
            return;
        }
        if (++memory.still >= HIDE_AFTER && !memory.hidden && memory.hideAt <= player.level().getGameTime()) hide(player, memory);
        if (memory.hidden && player.tickCount % 5 == 0) player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 15, 0, true, false, true));
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && Memory.of(player).hidden && event.getEntity().distanceTo(player) > 3) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onSight(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && player.isCrouching() && Skill.SHADOW.has(player)) event.modifyVisibility(1 - Skill.SHADOW.second(player));
    }

    // ---- in the air, and in the pockets

    /** The client jumped by itself; this makes it count for falling, and lets the others see it. */
    public static void doubleJump(ServerPlayer player) {
        Memory memory = Memory.of(player);
        if (memory.jumped >= Skill.DOUBLE_JUMP.rank(player) || player.onGround() || player.isPassenger() || player.isFallFlying()) return;
        memory.jumped++;
        player.resetFallDistance();
        player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 12, 0.25, 0.05, 0.25, 0.03);
        player.level().playSound(null, player, SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.35F, 1.5F);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() instanceof Player || event.getEntity() instanceof DragonBaseEntity) return;
        for (ItemEntity drop : event.getDrops())
            if (drop.getItem().getMaxStackSize() > 1 && Skill.DEEP_POCKETS.roll(player)) drop.getItem().grow(1);
    }
}
