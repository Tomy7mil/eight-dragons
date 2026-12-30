package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.util.Prediction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Bows, crossbows and what flies out of them. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class ArcherSkills {
    private static final String DRAGON_ARROW = DragonSkills.ID + ":dragon_arrow", KEPT = DragonSkills.ID + ":kept";
    private static final int MARK = 100;

    private record Mark(UUID hunter, long until, float bonus) {
    }

    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();
    private static boolean twin;

    private ArcherSkills() {
    }

    static void forget() {
        MARKS.clear();
    }

    /** What the mark of a hunter adds to what they and their creatures do. */
    static float marked(ServerPlayer player, LivingEntity target) {
        Mark mark = MARKS.get(target);
        return mark != null && mark.until > target.level().getGameTime() && mark.hunter.equals(player.getUUID()) ? 1 + mark.bonus : 1;
    }

    static float given(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        float factor = 1 + Skill.STEADY_HAND.percent(player);
        if (player.isCrouching() || player.getKnownMovement().horizontalDistanceSqr() < 0.0005) factor *= 1 + Skill.PATIENT_HUNTER.percent(player);
        // from 10 blocks on, all of it at 40
        factor *= 1 + Skill.LONG_SHOT.percent(player) * Math.clamp((player.distanceTo(target) - 10) / 30, 0, 1);
        if (!target.onGround() && !target.isInWater() && !target.isPassenger()) factor *= 1 + Skill.SKY_HUNTER.percent(player);
        if (Skill.HAWK_EYE.roll(player)) {
            factor *= 1.5F;
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.7), target.getZ(), 16, 0.3, 0.3, 0.3, 0.4);
            level.playSound(null, target, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1, 1.2F);
        }
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.entityTags().contains(DRAGON_ARROW)) factor *= 1.6F;
        return factor;
    }

    static void afterHit(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        long now = level.getGameTime();
        if (Skill.HUNTER_MARK.has(player) && target.isAlive()) {
            MARKS.put(target, new Mark(player.getUUID(), now + MARK, Skill.HUNTER_MARK.percent(player)));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK, 0, false, false));
        }
        if (Skill.HUNTER_STEP.has(player)) player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * Math.round(Skill.HUNTER_STEP.value(player)), 0, false, false, true));
        if (!(source.getDirectEntity() instanceof AbstractArrow arrow)) return;
        // thrown weapons are not lost when they hit: only arrows and bolts can come back
        if (arrow.pickup == AbstractArrow.Pickup.ALLOWED && !arrow.getPickupItemStackOrigin().is(Combat.THROWN) && !arrow.getPickupItemStackOrigin().isDamageableItem()
                && arrow.addTag(KEPT) && Skill.ARROW_KEEPER.roll(player)) {
            ItemStack back = arrow.getPickupItemStackOrigin().copyWithCount(1);
            if (!player.getInventory().add(back)) player.drop(back, false, Prediction.SERVER_ONLY);
            level.playSound(null, player, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.4F);
        }
        if (arrow.entityTags().contains(DRAGON_ARROW)) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY(0.5), target.getZ(), 50, 0.4, 0.4, 0.4, 0.18);
            level.playSound(null, target, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.3F);
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3), e -> e != target && e != player && e.isAlive() && Combat.owner(e) == null && !(e instanceof Player)))
                near.hurtServer(level, level.damageSources().indirectMagic(arrow, player), 5);
        }
    }

    /** Faster arrows, and every fourth one is a dragon arrow. */
    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel) || !(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof ServerPlayer player)
                || arrow.getPickupItemStackOrigin().is(Combat.THROWN)) return;
        float speed = Skill.SWIFT_ARROW.percent(player);
        if (speed > 0) arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1 + speed));
        if (Skill.DRAGON_ARROW.has(player) && ++Memory.of(player).shots % Math.round(Skill.DRAGON_ARROW.value(player)) == 0) {
            arrow.addTag(DRAGON_ARROW);
            arrow.setGlowingTag(true);
        }
        ArcherWay.shot(player, arrow, twin);
        if (!twin && Skill.TWIN_ARROW.roll(player)) follow(player, arrow, 0, 2);
    }

    /** One more, some ticks behind and a little aside; nobody gets it back. */
    static void follow(ServerPlayer player, AbstractArrow first, float aside, int later) {
        player.level().getServer().schedule(new net.minecraft.server.TickTask(player.level().getServer().getTickCount() + later, () -> {
            if (!first.isAlive() && first.tickCount > 40 || !(first.getType().create(player.level(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED) instanceof AbstractArrow arrow)) return;
            net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, player.registryAccess());
            first.saveWithoutId(out);
            arrow.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, player.registryAccess(), out.buildResult()));
            arrow.setUUID(java.util.UUID.randomUUID());
            net.minecraft.world.phys.Vec3 eye = player.getEyePosition(), way = player.getLookAngle().yRot((float) Math.toRadians(aside));
            arrow.setPos(eye.x, eye.y - 0.1, eye.z);
            arrow.setOwner(player);
            arrow.shoot(way.x, way.y, way.z, (float) Math.max(1, first.getDeltaMovement().length()), 1.5F);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            twin = true;
            try {
                player.level().addFreshEntity(arrow);
            } finally {
                twin = false;
            }
        }));
    }

    /** Drawing faster is skipping some of the ticks it takes; client and server do the same. */
    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player player) || !(event.getItem().getItem() instanceof ProjectileWeaponItem) || event.getDuration() < 2) return;
        float speed = Skill.QUICK_DRAW.percent(player) + ArcherWay.draws(player);
        if (speed > 0 && extra(player.tickCount, speed)) event.setDuration(event.getDuration() - 1);
    }

    /** Spreads a share of extra ticks evenly: 0.2 is one of every five, and more than 1 is sometimes two at once. */
    public static int extras(long tick, float share) {
        return (int) ((long) (tick * (double) share) - (long) ((tick - 1) * (double) share));
    }

    public static boolean extra(long tick, float share) {
        return extras(tick, share) > 0;
    }
}
