package dragondeep.magic;

import dragondeep.Content;
import dragondeep.DragonDeep;
import dragongrimoires.School;
import dragongrimoires.network.FxKind;
import dragongrimoires.spell.Magic;
import dragongrimoires.spell.Spell;
import dragongrimoires.spell.Spells;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Two spells that are only found in the Echo: the cry of the wardens, and a place in which nothing is heard. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class DeepSpells {
    private static final double REACH = 26, RADIUS = 7;

    /** a bubble of silence @param until the time of the world when it bursts */
    private static final class Hush {
        final ServerLevel level;
        final ServerPlayer owner;
        final Vec3 at;
        final double radius;
        long until;

        Hush(ServerLevel level, ServerPlayer owner, Vec3 at, double radius, long until) {
            this.level = level;
            this.owner = owner;
            this.at = at;
            this.radius = radius;
            this.until = until;
        }

        boolean has(LivingEntity e) {
            return e.level() == this.level && e.position().distanceToSqr(this.at) < this.radius * this.radius;
        }
    }

    private static final List<Hush> ALL = new ArrayList<>();

    private DeepSpells() {
    }

    public static void register() {
        Spells.teach("deep_cry", School.ARCANE, 62, 18, 300, Spell.Pose.THRUST, DeepSpells::cry);
        Spells.teach("silence", School.ARCANE, 46, 12, 620, Spell.Pose.SLAM, DeepSpells::silence);
    }

    /** Straight ahead, through walls and armour, against everybody on the way. */
    private static boolean cry(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 from = caster.getEyePosition().subtract(0, 0.4, 0), look = caster.getLookAngle();
        Set<LivingEntity> hit = new HashSet<>();
        for (int i = 0; i < 9; i++) {
            Vec3 at = from.add(look.scale(1.5 + i * REACH / 9));
            Magic.later(level, i / 2, () -> Magic.fx(level, FxKind.RING, School.ARCANE, at, look, 1.7F, 12, 0));
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from.add(look.scale(REACH))).inflate(2.4), e -> Magic.canHit(caster, e))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(from);
            double along = to.dot(look);
            if (along < 0 || along > REACH || to.subtract(look.scale(along)).length() > 1.7 + e.getBbWidth() / 2 || !hit.add(e)) continue;
            e.hurtServer(level, level.damageSources().sonicBoom(caster), 15 * power);
            if (!e.is(Tags.EntityTypes.BOSSES)) {
                e.push(look.x * 1.3, 0.35, look.z * 1.3);
                e.syncVelocity = true;
                e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), caster);
            }
        }
        Magic.sound(level, caster.position(), SoundEvents.WARDEN_SONIC_BOOM, 2, 0.9F);
        if (DragonDeep.here(level)) dragondeep.noise.Noise.make(caster, caster.position(), 40);
        return true;
    }

    /** Nobody who stands in it can be found, until one of them strikes. */
    private static boolean silence(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        double radius = Magic.how().area() * RADIUS;
        Hush hush = new Hush(level, caster, caster.position().add(0, 1, 0), radius, level.getGameTime() + Math.round(180 * Math.min(2, power)));
        ALL.removeIf(h -> h.owner == caster);
        ALL.add(hush);
        Magic.fx(level, FxKind.DOME, School.ARCANE, hush.at, Vec3.ZERO, (float) radius, 60, 0);
        Magic.sound(level, caster.position(), Content.HUSH.get(), 1.6F, 0.8F);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(hush.at, hush.at).inflate(40), m -> m.getTarget() != null && hush.has(m.getTarget()) && !firm(m))) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        return true;
    }

    /** Bosses and dragons are not fooled. */
    private static boolean firm(Mob mob) {
        return mob.is(Tags.EntityTypes.BOSSES) || mob.getMaxHealth() > 250;
    }

    /** Whether nothing that happens there is heard. */
    public static boolean quiet(Player player) {
        for (Hush h : ALL) if (h.has(player)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        LivingEntity prey = event.getNewAboutToBeSetTarget();
        if (ALL.isEmpty() || prey == null || !(event.getEntity() instanceof Mob mob) || firm(mob)) return;
        for (Hush h : ALL) if (h.has(prey) && !h.has(mob) && (prey instanceof Player || Magic.friends(h.owner, h.at, h.radius).contains(prey))) {
            event.setCanceled(true);
            return;
        }
    }

    /** The first blow from inside breaks it, a moment later. */
    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        if (ALL.isEmpty() || !(event.getSource().getEntity() instanceof Player player)) return;
        for (Hush h : ALL) if (h.has(player)) h.until = Math.min(h.until, h.level.getGameTime() + 20);
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post event) {
        if (ALL.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        ALL.removeIf(h -> {
            if (h.level != level) return false;
            if (now >= h.until) {
                Magic.sound(level, h.at, Content.CHIME.get(), 1.2F, 0.6F);
                return true;
            }
            if ((h.until - now) % 50 == 0) Magic.fx(level, FxKind.DOME, School.ARCANE, h.at, Vec3.ZERO, (float) h.radius, 60, 0);
            return false;
        });
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        ALL.clear();
    }
}
