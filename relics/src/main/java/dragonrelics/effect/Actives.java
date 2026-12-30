package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.StoneStatueEntity;
import com.iafenvoy.iceandfire.entity.util.BlacklistedFromStatues;
import com.iafenvoy.iceandfire.registry.IafSounds;
import com.iafenvoy.iceandfire.registry.tag.IafEntityTags;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import dragonrelics.network.FxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The abilities that are used with a key. Each says whether something came of it; only then does it have to rest. */
public final class Actives {
    private Actives() {
    }

    public static void use(ServerPlayer player, Relic relic) {
        if (!relic.active || !relic.on(player) || !player.isAlive() || player.isSpectator() || !Cooldowns.ready(player, relic)) return;
        if (!cast(player.level(), player, relic, relic.a(player), relic.b(player))) {
            player.sendOverlayMessage(Component.translatable("message." + DragonRelics.ID + ".nothing").withStyle(ChatFormatting.RED));
            Cooldowns.start(player, relic, 10);
        } else if (player.isCreative()) Cooldowns.start(player, relic, 20);
        else Cooldowns.start(player, relic);
    }

    /**
     * The same for one of those who are no players: nothing is said if nothing came of it, and it rests all the same.
     *
     * @return whether something came of it
     */
    public static boolean use(LivingEntity guest, Relic relic) {
        if (!relic.active || !relic.on(guest) || !guest.isAlive() || !Cooldowns.ready(guest, relic) || !(guest.level() instanceof ServerLevel level)) return false;
        boolean done = cast(level, guest, relic, relic.a(guest), relic.b(guest));
        if (done) Cooldowns.start(guest, relic);
        else Cooldowns.start(guest, relic, 100);
        return done;
    }

    private static boolean cast(ServerLevel level, LivingEntity player, Relic relic, float a, float b) {
        if (relic == Relic.FIRE_BELT) breath(level, player, a);
        else if (relic == Relic.ICE_BELT) nova(level, player, a);
        else if (relic == Relic.LIGHTNING_BELT) return storm(level, player, a, b);
        else if (relic == Relic.WATER_BELT) tide(level, player, a, b);
        else if (relic == Relic.PLANT_BELT) garden(level, player, a);
        else if (relic == Relic.EARTH_BELT) quake(level, player, a);
        else if (relic == Relic.WIND_BELT) gust(level, player, a);
        else if (relic == Relic.GORGON_MEDALLION) petrify(level, player, a);
        else if (relic == Relic.SIREN_TEAR) return sing(level, player, a);
        else if (relic == Relic.HOOK_BRACELET) return hook(level, player, a);
        else if (relic == Relic.DRAGON_WHISTLE) return player instanceof ServerPlayer master && whistle(level, master, a);
        else if (relic == Relic.HOURGLASS) return rewind(level, player, a);
        else if (relic == Relic.BLOOD_VIAL) return frenzy(level, player);
        else if (relic == Relic.SHADOW_CAPE) enterShadow(level, player, a);
        else if (relic == Relic.DRAGON_MANTLE) roar(level, player, a);
        else if (relic == Relic.DREAD_CROWN) swords(level, player, a);
        else if (relic == Relic.RAM_HORNS) charge(level, player, a);
        else if (relic == Relic.RAIN_GLOVES) rain(level, player, a);
        else if (relic == Relic.WIND_ANKLETS) dash(level, player, a);
        else if (relic == Relic.DEEP_VOICE) cry(level, player, a);
        return true;
    }

    private static Vec3 flat(Vec3 look) {
        Vec3 flat = look.multiply(1, 0, 1);
        return flat.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flat.normalize();
    }

    /** Whether something is inside a cone in front of the player. */
    private static List<LivingEntity> cone(LivingEntity player, double reach, double width) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        return Power.targets(player, eye, reach).stream().filter(e -> e.distanceToSqr(eye) < 4 || Power.middle(e).subtract(eye).normalize().dot(look) > width).filter(player::hasLineOfSight).toList();
    }

    // ---- the belts of the elements

    private static void breath(ServerLevel level, LivingEntity player, float damage) {
        Memory.of(player).breathUntil = level.getGameTime() + 30;
        Power.sound(level, player.position(), SoundEvents.ENDER_DRAGON_SHOOT, 0.8F, 1.2F);
        Power.fx(level, FxKind.BREATH, DragonElement.FIRE, player.getEyePosition(), player.getLookAngle(), 8, 30, player);
        for (int i = 0; i < 5; i++) Power.later(level, 3 + i * 6, () -> {
            if (!player.isAlive()) return;
            Power.sound(level, player.position(), SoundEvents.FIRECHARGE_USE, 0.6F, 0.8F);
            for (LivingEntity target : cone(player, 8, 0.8)) {
                target.igniteForSeconds(4);
                Power.hurt(player, target, DragonElement.FIRE, damage);
            }
        });
    }

    private static void nova(ServerLevel level, LivingEntity player, float damage) {
        Vec3 at = player.position();
        Power.fx(level, FxKind.SPIKES, DragonElement.ICE, at, at, 6, 50, null);
        Power.fx(level, FxKind.SHOCKWAVE, DragonElement.ICE, at, at, 6.5F, 14, null);
        Power.sound(level, at, SoundEvents.PLAYER_HURT_FREEZE, 1.2F, 0.6F);
        Power.sound(level, at, Power.breaking(SoundEvents.GLASS), 1, 0.6F);
        for (LivingEntity target : Power.targets(player, at, 6)) {
            Power.hurt(player, target, DragonElement.ICE, damage);
            Power.afflict(player, target, DragonElement.ICE, 5);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Power.hold(target, 3), 6, false, false), player);
        }
    }

    private static boolean storm(ServerLevel level, LivingEntity player, float range, float damage) {
        Vec3 from = player.position(), to = blink(level, player, range);
        if (to.distanceToSqr(from) < 2) return false;
        player.teleportTo(to.x, to.y, to.z);
        player.resetFallDistance();
        Power.fx(level, FxKind.BLINK, DragonElement.LIGHTNING, from, to, 1.4F, 14, player);
        Power.fx(level, FxKind.BOLT, DragonElement.LIGHTNING, from.add(0, 1, 0), to.add(0, 1, 0), 0.5F, 9, null);
        Power.sound(level, to, SoundEvents.TRIDENT_THUNDER, 0.5F, 1.6F);
        Set<LivingEntity> hit = new HashSet<>(Power.targets(player, to, 3));
        for (double d = 0; d < 1; d += 0.15) hit.addAll(Power.targets(player, from.lerp(to, d).add(0, 1, 0), 1.6));
        hit.forEach(e -> Power.hurt(player, e, DragonElement.LIGHTNING, damage));
        return true;
    }

    /** The furthest place straight ahead where the player fits. */
    private static Vec3 blink(ServerLevel level, LivingEntity player, float range) {
        Vec3 look = player.getLookAngle(), start = player.position();
        // looking at the floor in front of the feet still means "there"
        if (look.y < 0) look = flat(look);
        for (double d = range; d > 1; d -= 0.5) {
            Vec3 at = start.add(look.scale(d));
            for (double up = 0; up <= 1; up += 0.5) {
                Vec3 to = at.add(0, up, 0);
                boolean free = level.noCollision(player, player.getBoundingBox().move(to.subtract(start)));
                boolean seen = level.clip(new ClipContext(player.getEyePosition(), to.add(0, player.getEyeHeight(), 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
                if (free && seen) return to;
            }
        }
        return start;
    }

    private static void tide(ServerLevel level, LivingEntity player, float damage, float heal) {
        Vec3 at = player.position();
        Power.fx(level, FxKind.WAVE, DragonElement.WATER, at, at, 7.5F, 26, null);
        Power.sound(level, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.2F, 0.7F);
        for (LivingEntity target : Power.targets(player, at, 7)) {
            Power.hurt(player, target, DragonElement.WATER, damage);
            Power.afflict(player, target, DragonElement.WATER, 8);
            Power.push(target, at, 1.3, 0.35);
        }
        for (LivingEntity friend : Power.friends(player, at, 7)) {
            friend.clearFire();
            friend.heal(heal);
        }
    }

    private static void garden(ServerLevel level, LivingEntity player, float heal) {
        Vec3 at = player.position();
        Power.fx(level, FxKind.GARDEN, DragonElement.PLANT, at, at, 5, 130, null);
        Power.sound(level, at, Power.breaking(SoundEvents.CHERRY_LEAVES), 2, 0.8F);
        for (int i = 0; i < 6; i++) Power.later(level, 5 + i * 20, () -> {
            for (LivingEntity friend : Power.friends(player, at, 5)) friend.heal(heal);
            for (LivingEntity foe : Power.targets(player, at, 5)) if (Power.isFoe(player, foe)) Power.afflict(player, foe, DragonElement.PLANT, 1.5F);
        });
    }

    private static void quake(ServerLevel level, LivingEntity player, float damage) {
        Vec3 at = player.position();
        Power.fx(level, FxKind.SPIKES, DragonElement.EARTH, at, at, 7, 40, null);
        Power.fx(level, FxKind.SHOCKWAVE, DragonElement.EARTH, at, at, 7.5F, 20, null);
        Power.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.3F, 0.6F);
        for (LivingEntity target : Power.targets(player, at, 7)) {
            if (!target.onGround() && target.getY() > at.y + 2.5) continue;
            Power.hurt(player, target, DragonElement.EARTH, damage);
            Power.afflict(player, target, DragonElement.EARTH, 8);
            Power.push(target, at, 0.3, Power.isStrong(target) ? 0.2 : 0.7);
        }
    }

    private static void gust(ServerLevel level, LivingEntity player, float damage) {
        Vec3 at = player.position();
        Power.fx(level, FxKind.SHOCKWAVE, DragonElement.WIND, at, at, 6, 16, null);
        Power.fx(level, FxKind.BURST, DragonElement.WIND, at, at, 3, 18, null);
        Power.sound(level, at, SoundEvents.BREEZE_WIND_CHARGE_BURST, 1.3F, 0.9F);
        for (LivingEntity target : Power.targets(player, at, 6)) {
            Power.hurt(player, target, DragonElement.WIND, damage);
            Power.afflict(player, target, DragonElement.WIND, 4);
            Power.push(target, at, 1.6, 0.5);
        }
        // who is no player stays where they are: the wind is for the others
        if (player instanceof ServerPlayer) launch(player, player.getLookAngle().scale(0.9).add(0, 0.75, 0));
    }

    private static void launch(LivingEntity player, Vec3 speed) {
        player.setDeltaMovement(speed);
        player.syncVelocity = true;
        player.resetFallDistance();
        // the landing of a jump that a relic made should not hurt
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20, 0, true, false, false));
    }

    // ---- necklaces and bracelets

    private static void petrify(ServerLevel level, LivingEntity player, float seconds) {
        Vec3 eye = player.getEyePosition();
        Power.fx(level, FxKind.GAZE, 0x7CFF6A, 0xF4FFD0, null, eye, eye.add(player.getLookAngle().scale(12)), 3.2F, 24, player);
        Power.sound(level, eye, IafSounds.GORGON_PETRIFY.get(), 1, 1);
        for (LivingEntity target : cone(player, 12, 0.85)) {
            boolean immune = target instanceof BlacklistedFromStatues listed && !listed.canBeTurnedToStone() || target.getType().builtInRegistryHolder().is(IafEntityTags.IMMUNE_TO_GORGON_STONE);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Power.hold(target, seconds), immune || Power.isStrong(target) ? 2 : 9, false, false), player);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Power.hold(target, seconds), 2, false, false), player);
            if (target instanceof Mob mob && !immune && !Power.isStrong(target)) {
                mob.getNavigation().stop();
                // those that were nearly done stay stone for ever
                if (mob.getHealth() <= mob.getMaxHealth() * 0.4F) statue(level, player, mob);
            }
        }
    }

    private static void statue(ServerLevel level, LivingEntity player, Mob mob) {
        StoneStatueEntity statue = StoneStatueEntity.buildStatueEntity(mob);
        statue.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
        statue.yBodyRot = mob.getYRot();
        Power.hurt(player, mob, DragonElement.EARTH, 1000);
        if (mob.isAlive()) return;
        mob.remove(Entity.RemovalReason.KILLED);
        level.addFreshEntity(statue);
        Power.sound(level, statue.position(), IafSounds.TURN_STONE.get(), 1, 1);
    }

    private static boolean sing(ServerLevel level, LivingEntity player, float seconds) {
        List<LivingEntity> targets = Power.targets(player, player.position(), 12).stream().filter(e -> e instanceof Mob).toList();
        if (targets.isEmpty()) return false;
        Power.fx(level, FxKind.ROAR, 0x4AD6E8, 0xFFE0F4, DragonElement.WATER, Power.middle(player), Power.middle(player), 12, 40, player);
        Power.sound(level, player.position(), IafSounds.SIREN_SONG.get(), 1, 1);
        for (LivingEntity target : targets) {
            Mob mob = (Mob) target;
            int ticks = Power.hold(target, seconds);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, Power.isStrong(target) ? 1 : 3, false, false), player);
            if (Power.isStrong(target)) continue;
            // enchanted creatures forget the player and turn on each other
            LivingEntity other = targets.stream().filter(e -> e != target && !Power.isStrong(e)).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(target))).orElse(null);
            for (int t = 0; t < ticks; t += 10) Power.later(level, t, () -> {
                if (mob.isAlive() && (mob.getTarget() == player || mob.getTarget() == null || !mob.getTarget().isAlive())) mob.setTarget(other != null && other.isAlive() ? other : null);
            });
        }
        return true;
    }

    private static boolean hook(ServerLevel level, LivingEntity player, float range) {
        LivingEntity target = Power.lookedAt(player, range);
        Vec3 eye = player.getEyePosition(), hand = eye.add(0, -0.4, 0);
        if (target != null && !Power.isStrong(target) && target.getBbWidth() < 2) {
            Vec3 pull = player.position().subtract(target.position());
            Power.fx(level, FxKind.CHAIN, 0xC8D0DA, 0xFFFFFF, null, hand, Power.middle(target), 0.5F, 12, player);
            Power.sound(level, player.position(), SoundEvents.TRIDENT_THROW, 1, 0.8F);
            Power.hurt(player, target, null, 3);
            target.setDeltaMovement(pull.normalize().scale(Math.min(2.2, 0.4 + pull.length() * 0.17)).add(0, 0.25, 0));
            target.syncVelocity = true;
            return true;
        }
        HitResult wall = level.clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 to = target != null ? Power.middle(target) : wall.getLocation();
        if (target == null && wall.getType() == HitResult.Type.MISS || to.distanceToSqr(eye) < 4) return false;
        Power.fx(level, FxKind.CHAIN, 0xC8D0DA, 0xFFFFFF, null, hand, to, 0.5F, 14, player);
        Power.sound(level, player.position(), SoundEvents.TRIDENT_THROW, 1, 0.8F);
        Vec3 way = to.subtract(player.position());
        launch(player, way.normalize().scale(Math.min(2.4, 0.5 + way.length() * 0.13)).add(0, 0.35 + Math.max(0, way.y) * 0.02, 0));
        return true;
    }

    // ---- charms

    private static boolean whistle(ServerLevel level, ServerPlayer player, float heal) {
        List<? extends DragonBaseEntity> dragons = level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(DragonBaseEntity.class), d -> Power.owner(d) == player && d.isAlive() && !d.isModelDead());
        Power.sound(level, player.position(), IafSounds.DRAGONFLUTE.get(), 1, 1.3F);
        Power.fx(level, FxKind.ROAR, 0xE8B24C, 0xFFF3C8, null, player.getEyePosition(), player.getEyePosition(), 4, 24, player);
        if (dragons.isEmpty()) return false;
        if (player.isCrouching()) {
            // the ones around stop, or come along if they were waiting
            boolean sit = dragons.stream().anyMatch(d -> d.distanceTo(player) < 48 && !d.isOrderedToSit());
            for (DragonBaseEntity dragon : dragons) if (dragon.distanceTo(player) < 48) {
                dragon.setCommand(sit ? 1 : 2);
                dragon.setOrderedToSit(sit);
            }
            player.sendOverlayMessage(Component.translatable("message." + DragonRelics.ID + (sit ? ".dragons_wait" : ".dragons_come")).withStyle(ChatFormatting.GOLD));
            return true;
        }
        DragonBaseEntity dragon = dragons.stream().filter(d -> !d.isVehicle()).max(java.util.Comparator.comparingInt(DragonBaseEntity::getDragonStage).thenComparingDouble(d -> -d.distanceTo(player))).orElse(null);
        if (dragon == null) return false;
        dragon.setOrderedToSit(false);
        dragon.setCommand(2);
        dragon.heal(dragon.getMaxHealth() * heal);
        if (dragon.distanceTo(player) > 12) {
            Vec3 at = player.position().subtract(flat(player.getLookAngle()).scale(3 + dragon.getBbWidth()));
            double ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(at.x), (int) Math.floor(at.z));
            // under a roof there is only the place of the player
            Vec3 to = Math.abs(ground - player.getY()) < 6 ? new Vec3(at.x, ground, at.z) : player.position();
            Vec3 from = dragon.position();
            dragon.teleportTo(to.x, to.y, to.z);
            Power.fx(level, FxKind.BLINK, 0xE8B24C, 0xFFF3C8, null, from, to, Math.min(5, dragon.getBbWidth() + 1), 20, dragon);
        }
        dragon.roar();
        return true;
    }

    private static boolean rewind(ServerLevel level, LivingEntity player, float seconds) {
        Memory memory = Memory.of(player);
        Memory.Moment[] past = memory.past.stream().filter(m -> m.level() == level.dimension()).toArray(Memory.Moment[]::new);
        if (past.length < 2) return false;
        Memory.Moment then = past[Math.max(0, past.length - 1 - Math.round(seconds * 2))];
        Vec3 from = player.position();
        player.teleportTo(level, then.at().x, then.at().y, then.at().z, Set.of(), then.yRot(), then.xRot(), true);
        player.resetFallDistance();
        player.clearFire();
        for (MobEffectInstance effect : List.copyOf(player.getActiveEffects())) if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) player.removeEffect(effect.getEffect());
        player.setHealth(Math.max(player.getHealth(), then.health()));
        if (player instanceof ServerPlayer eater) eater.getFoodData().setFoodLevel(Math.max(eater.getFoodData().getFoodLevel(), then.food()));
        memory.past.clear();
        Power.fx(level, FxKind.REWIND, 0xFFC94A, 0xFFF8DA, null, player.position(), from, 1, 34, player);
        Power.fx(level, FxKind.BLINK, 0xFFC94A, 0xFFF8DA, null, from, player.position(), 1.4F, 20, player);
        Power.sound(level, player.position(), SoundEvents.BELL_RESONATE, 0.8F, 1.6F);
        return true;
    }

    private static boolean frenzy(ServerLevel level, LivingEntity player) {
        float price = player.getMaxHealth() * 0.2F;
        if (player.getHealth() <= price + 1) return false;
        if (!(player instanceof ServerPlayer maker) || !maker.isCreative()) player.setHealth(player.getHealth() - price);
        Memory.of(player).frenzyUntil = level.getGameTime() + 160;
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0, false, false, true));
        Power.fx(level, FxKind.BURST, 0xD0142C, 0xFFB0A8, null, Power.middle(player), Power.middle(player), 2.2F, 18, player);
        Power.sound(level, player.position(), SoundEvents.WARDEN_HEARTBEAT, 1.5F, 1.2F);
        return true;
    }

    // ---- capes, crowns, gloves and boots

    private static void enterShadow(ServerLevel level, LivingEntity player, float seconds) {
        Memory memory = Memory.of(player);
        int ticks = Math.round(seconds * 20);
        memory.shadowed = true;
        memory.shadowUntil = level.getGameTime() + ticks;
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, ticks, 0, false, false, false));
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32), m -> m.getTarget() == player)) mob.setTarget(null);
        Power.fx(level, FxKind.BURST, 0x4A2A78, 0x9C7AE0, null, Power.middle(player), Power.middle(player), 2.2F, 18, null);
        Power.sound(level, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8F, 0.8F);
    }

    static void leaveShadow(LivingEntity player) {
        Memory.of(player).shadowed = false;
        player.removeEffect(MobEffects.INVISIBILITY);
    }

    private static void roar(ServerLevel level, LivingEntity player, float seconds) {
        Vec3 at = player.position();
        Power.fx(level, FxKind.ROAR, 0xFF7A2A, 0xFFE8B0, null, player.getEyePosition(), player.getLookAngle(), 11, 26, player);
        Power.fx(level, FxKind.SHOCKWAVE, 0xFF7A2A, 0xFFE8B0, null, at, at, 10, 18, null);
        Power.sound(level, at, SoundEvents.ENDER_DRAGON_GROWL, 1.6F, 0.9F);
        for (LivingEntity target : Power.targets(player, at, 10)) {
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Math.round(seconds * 20), 0), player);
            if (Power.isStrong(target)) continue;
            Power.push(target, at, 1.1, 0.3);
            if (target instanceof net.minecraft.world.entity.PathfinderMob mob) {
                Vec3 away = net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(mob, 14, 6, at);
                mob.setTarget(null);
                if (away != null) mob.getNavigation().moveTo(away.x, away.y, away.z, 1.4);
            }
        }
        for (LivingEntity friend : Power.friends(player, at, 12)) friend.addEffect(new MobEffectInstance(MobEffects.STRENGTH, Math.round(seconds * 20), 0));
    }

    /** The voice of Hondura: rings that open one after the other, through walls and armour. */
    private static void cry(ServerLevel level, LivingEntity player, float damage) {
        Vec3 from = player.getEyePosition().subtract(0, 0.3, 0), look = player.getLookAngle();
        java.util.Set<LivingEntity> heard = new java.util.HashSet<>();
        Power.sound(level, player.position(), SoundEvents.WARDEN_SONIC_CHARGE, 1.4F, 1.6F);
        for (int i = 0; i < 7; i++) {
            double far = 2 + i * 2.4, wide = 1.4 + i * 0.55;
            Vec3 at = from.add(look.scale(far));
            boolean first = i == 0;
            Power.later(level, 6 + i * 2, () -> {
                if (first) Power.sound(level, from, SoundEvents.WARDEN_SONIC_BOOM, 1.8F, 0.75F);
                Power.fx(level, FxKind.ROAR, 0x2CE0D0, 0xE0FFFA, null, at, look, (float) wide * 1.6F, 14, null);
                for (LivingEntity target : Power.targets(player, at, wide + 0.8)) {
                    if (!heard.add(target)) continue;
                    target.hurtServer(level, level.damageSources().sonicBoom(player), damage);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Power.hold(target, 3), 3, false, false), player);
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Power.hold(target, 5), 0), player);
                    if (!Power.isStrong(target)) Power.push(target, player.position(), 1, 0.3);
                }
            });
        }
    }

    private static void swords(ServerLevel level, LivingEntity player, float count) {
        Memory memory = Memory.of(player);
        memory.swords = Math.round(count);
        memory.swordsUntil = level.getGameTime() + 240;
        Power.fx(level, FxKind.BURST, 0x58C8FF, 0xF0FCFF, DragonElement.ICE, Power.middle(player), Power.middle(player), 2.4F, 18, player);
        Power.sound(level, player.position(), SoundEvents.EVOKER_PREPARE_SUMMON, 0.8F, 1.4F);
    }

    private static void charge(ServerLevel level, LivingEntity player, float damage) {
        Vec3 way = flat(player.getLookAngle());
        launch(player, way.scale(1.5).add(0, 0.18, 0));
        Power.sound(level, player.position(), SoundEvents.GOAT_SCREAMING_LONG_JUMP, 1, 0.9F);
        Set<LivingEntity> rammed = new HashSet<>();
        for (int i = 1; i <= 9; i++) Power.later(level, i, () -> {
            if (player.tickCount % 2 == 0) Power.fx(level, FxKind.SHOCKWAVE, 0xD8C29A, 0xFFF6E0, null, player.position(), player.position(), 1.8F, 8, null);
            for (LivingEntity target : Power.targets(player, Power.middle(player).add(way), 1.7)) {
                if (!rammed.add(target)) continue;
                Power.hurt(player, target, null, damage);
                Power.push(target, player.position(), 1.4, 0.4);
                Power.sound(level, target.position(), SoundEvents.GOAT_RAM_IMPACT, 1.2F, 0.9F);
            }
        });
    }

    private static void rain(ServerLevel level, LivingEntity player, float damage) {
        Vec3 centre = Power.aim(player, 32);
        Power.sound(level, player.position(), SoundEvents.CROSSBOW_SHOOT, 1, 0.7F);
        for (int i = 0; i < 20; i++) {
            double angle = i * 2.4, far = 4 * Math.sqrt((i + 0.5) / 20);
            Vec3 at = centre.add(Math.cos(angle) * far, 0, Math.sin(angle) * far);
            Power.later(level, 8 + i * 2, () -> {
                Power.fx(level, FxKind.ARROW, 0xFFD36A, 0xFFFFFF, null, at, at, 1, 12, null);
                Power.later(level, 5, () -> {
                    Power.sound(level, at, SoundEvents.ARROW_HIT, 0.6F, 1.2F);
                    for (LivingEntity target : Power.targets(player, at, 1.7)) Power.hurt(player, target, null, damage);
                });
            });
        }
    }

    private static void dash(ServerLevel level, LivingEntity player, float blocks) {
        Vec3 ahead = flat(Vec3.directionFromRotation(0, player.getYRot())), side = new Vec3(ahead.z, 0, -ahead.x), way = ahead;
        if (player instanceof ServerPlayer runner) {
            var keys = runner.getLastClientInput();
            way = ahead.scale((keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0)).add(side.scale((keys.left() ? 1 : 0) - (keys.right() ? 1 : 0)));
        }
        way = way.lengthSqr() < 0.1 ? ahead : way.normalize();
        launch(player, way.scale(blocks * (player.onGround() ? 0.27 : 0.16)).add(0, 0.12, 0));
        Vec3 from = Power.middle(player);
        Power.fx(level, FxKind.TRAIL, DragonElement.WIND, player.position(), player.position().add(way.scale(blocks)), 0.8F, 16, null);
        Power.fx(level, FxKind.BURST, DragonElement.WIND, from, from, 1.2F, 10, null);
        Power.sound(level, player.position(), SoundEvents.BREEZE_JUMP, 0.8F, 1.3F);
    }
}
