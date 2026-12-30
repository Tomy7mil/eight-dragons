package dragongrimoires.spell;

import com.iafenvoy.iceandfire.registry.IafMobEffects;
import dragongrimoires.School;
import dragongrimoires.item.MageBonus;
import dragongrimoires.entity.SpellEntity;
import dragongrimoires.network.FxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static dragongrimoires.spell.Magic.*;

public final class Spells {
    private static final Map<String, Spell> ALL = new LinkedHashMap<>();

    static {
        add("ember_lance", School.FIRE, 14, 7, 12, 0, Spell.Pose.THRUST, Spells::emberLance).multi().lasting();
        add("dragon_breath", School.FIRE, 3, 8, 30, 3, Spell.Pose.CHANNEL, Spells::dragonBreath).lasting();
        add("phoenix_rise", School.FIRE, 40, 10, 240, 0, Spell.Pose.SLAM, Spells::phoenixRise).lasting();
        add("falling_star", School.FIRE, 70, 30, 400, 0, Spell.Pose.SKY, Spells::fallingStar).multi();
        add("frost_shards", School.ICE, 14, 7, 14, 0, Spell.Pose.THRUST, Spells::frostShards).multi().lasting();
        add("glacier_burst", School.ICE, 32, 12, 120, 0, Spell.Pose.SLAM, Spells::glacierBurst).multi().lasting();
        add("frozen_tomb", School.ICE, 40, 14, 240, 0, Spell.Pose.THRUST, Spells::frozenTomb).multi().lasting();
        add("blizzard", School.ICE, 70, 26, 400, 0, Spell.Pose.SKY, Spells::blizzard).multi().lasting();
        add("chain_spark", School.LIGHTNING, 16, 7, 14, 0, Spell.Pose.THRUST, Spells::chainSpark).multi();
        add("storm_step", School.LIGHTNING, 24, 4, 80, 0, Spell.Pose.THRUST, Spells::stormStep);
        add("tempest_orb", School.LIGHTNING, 40, 16, 200, 0, Spell.Pose.CHANNEL, Spells::tempestOrb).multi().lasting();
        add("thunder_judgement", School.LIGHTNING, 75, 30, 400, 0, Spell.Pose.SKY, Spells::thunderJudgement).multi();
        add("tide_blades", School.WATER, 14, 7, 14, 0, Spell.Pose.THRUST, Spells::tideBlades).multi().lasting();
        add("bubble_prison", School.WATER, 38, 12, 220, 0, Spell.Pose.THRUST, Spells::bubblePrison).multi().lasting();
        add("tidal_wave", School.WATER, 36, 12, 140, 0, Spell.Pose.SLAM, Spells::tidalWave).multi().lasting();
        add("leviathan", School.WATER, 75, 30, 440, 0, Spell.Pose.SKY, Spells::leviathan).multi().lasting();
        add("razor_leaves", School.PLANT, 14, 7, 16, 0, Spell.Pose.THRUST, Spells::razorLeaves).multi();
        add("strangling_vines", School.PLANT, 36, 12, 200, 0, Spell.Pose.THRUST, Spells::stranglingVines).multi().lasting();
        add("life_bloom", School.PLANT, 45, 14, 360, 0, Spell.Pose.SLAM, Spells::lifeBloom).lasting();
        add("devourer", School.PLANT, 75, 30, 440, 0, Spell.Pose.SKY, Spells::devourer).multi().lasting();
        add("boulder_toss", School.EARTH, 14, 8, 16, 0, Spell.Pose.THRUST, Spells::boulderToss).multi().lasting();
        add("stone_jaws", School.EARTH, 34, 12, 130, 0, Spell.Pose.SLAM, Spells::stoneJaws).multi().lasting();
        add("crystal_bulwark", School.EARTH, 42, 12, 340, 0, Spell.Pose.SLAM, Spells::crystalBulwark).lasting();
        add("colossus", School.EARTH, 75, 30, 440, 0, Spell.Pose.SKY, Spells::colossus).multi().lasting();
        add("feather_storm", School.WIND, 14, 7, 16, 0, Spell.Pose.THRUST, Spells::featherStorm).multi().lasting();
        add("skyfall", School.WIND, 36, 12, 180, 0, Spell.Pose.SLAM, Spells::skyfall).multi().lasting();
        add("zephyr_mantle", School.WIND, 40, 10, 320, 0, Spell.Pose.SLAM, Spells::zephyrMantle).lasting();
        add("great_roc", School.WIND, 75, 30, 440, 0, Spell.Pose.SKY, Spells::greatRoc).multi().lasting();

        // only on scrolls
        add("fire_wheel", School.FIRE, 30, 10, 90, 0, Spell.Pose.THRUST, GreaterSpells::fireWheel).multi();
        add("flame_pillars", School.FIRE, 48, 16, 220, 0, Spell.Pose.SLAM, GreaterSpells::flamePillars);
        add("magma_armor", School.FIRE, 40, 12, 500, 0, Spell.Pose.SLAM, GreaterSpells::magmaArmor).lasting();
        add("solar_beam", School.FIRE, 5, 12, 40, 3, Spell.Pose.CHANNEL, GreaterSpells::solarBeam);
        add("glacial_spear", School.ICE, 28, 12, 70, 0, Spell.Pose.THRUST, GreaterSpells::glacialSpear).multi();
        add("frost_nova", School.ICE, 36, 8, 180, 0, Spell.Pose.SLAM, GreaterSpells::frostNova).lasting();
        add("winter_mantle", School.ICE, 38, 10, 500, 0, Spell.Pose.SLAM, GreaterSpells::winterMantle).lasting();
        add("absolute_zero", School.ICE, 90, 34, 640, 0, Spell.Pose.SKY, GreaterSpells::absoluteZero).lasting();
        add("thunder_clap", School.LIGHTNING, 26, 8, 90, 0, Spell.Pose.SLAM, GreaterSpells::thunderClap).lasting();
        add("storm_cloud", School.LIGHTNING, 46, 16, 320, 0, Spell.Pose.SKY, GreaterSpells::stormCloud).multi().lasting();
        add("static_field", School.LIGHTNING, 38, 10, 500, 0, Spell.Pose.SLAM, GreaterSpells::staticField).lasting();
        add("ion_beam", School.LIGHTNING, 70, 22, 280, 0, Spell.Pose.THRUST, GreaterSpells::ionBeam);
        add("healing_rain", School.WATER, 42, 14, 400, 0, Spell.Pose.SKY, GreaterSpells::healingRain).lasting();
        add("geyser", School.WATER, 34, 12, 160, 0, Spell.Pose.SLAM, GreaterSpells::geyser).multi();
        add("mist_form", School.WATER, 36, 6, 440, 0, Spell.Pose.SLAM, GreaterSpells::mistForm).lasting();
        add("abyssal_tentacles", School.WATER, 60, 20, 380, 0, Spell.Pose.SLAM, GreaterSpells::abyssalTentacles).multi().lasting();
        add("healing_sap", School.PLANT, 22, 8, 110, 0, Spell.Pose.THRUST, GreaterSpells::healingSap);
        add("spore_cloud", School.PLANT, 34, 12, 200, 0, Spell.Pose.THRUST, GreaterSpells::sporeCloud).multi().lasting();
        add("thorn_armor", School.PLANT, 36, 10, 500, 0, Spell.Pose.SLAM, GreaterSpells::thornArmor).lasting();
        add("petal_dance", School.PLANT, 40, 10, 280, 0, Spell.Pose.SLAM, GreaterSpells::petalDance).lasting();
        add("seismic_rift", School.EARTH, 38, 14, 160, 0, Spell.Pose.SLAM, GreaterSpells::seismicRift).multi().lasting();
        add("crystal_rain", School.EARTH, 64, 24, 380, 0, Spell.Pose.SKY, GreaterSpells::crystalRain).multi().lasting();
        add("sandstorm", School.EARTH, 46, 14, 340, 0, Spell.Pose.SLAM, GreaterSpells::sandstorm).lasting();
        add("diamond_skin", School.EARTH, 42, 10, 520, 0, Spell.Pose.SLAM, GreaterSpells::diamondSkin).lasting();
        add("air_slash", School.WIND, 15, 6, 14, 0, Spell.Pose.THRUST, GreaterSpells::airSlash).multi();
        add("gale", School.WIND, 26, 8, 90, 0, Spell.Pose.THRUST, GreaterSpells::gale).lasting();
        add("tornado", School.WIND, 50, 16, 280, 0, Spell.Pose.THRUST, GreaterSpells::tornado).multi().lasting();
        add("storm_wings", School.WIND, 60, 14, 800, 0, Spell.Pose.SLAM, GreaterSpells::stormWings).lasting();

        add("arcane_bolts", School.ARCANE, 16, 7, 16, 0, Spell.Pose.THRUST, GreaterSpells::arcaneBolts).multi();
        add("blink", School.ARCANE, 22, 3, 60, 0, Spell.Pose.THRUST, GreaterSpells::blink);
        add("healing_light", School.ARCANE, 40, 12, 260, 0, Spell.Pose.SLAM, GreaterSpells::healingLight).lasting();
        add("spectral_swords", School.ARCANE, 46, 14, 300, 0, Spell.Pose.SLAM, GreaterSpells::spectralSwords).lasting();
        add("arcane_shield", School.ARCANE, 42, 8, 460, 0, Spell.Pose.SLAM, GreaterSpells::arcaneShield).lasting();
        add("time_slip", School.ARCANE, 66, 16, 640, 0, Spell.Pose.SKY, GreaterSpells::timeSlip).lasting();
        add("black_hole", School.ARCANE, 90, 30, 560, 0, Spell.Pose.SKY, GreaterSpells::blackHole).multi().lasting();
        add("dragon_spirit", School.ARCANE, 100, 30, 600, 0, Spell.Pose.SKY, GreaterSpells::dragonSpirit).multi();
    }

    private Spells() {
    }

    private static Spell add(String id, School school, int mana, int castTime, int cooldown, int channel, Spell.Pose pose, Spell.Action action) {
        Spell spell = new Spell(id, school, mana, castTime, cooldown, channel, pose, action);
        ALL.put(id, spell);
        return spell;
    }

    private static final java.util.Set<String> TAUGHT = new java.util.HashSet<>();

    /** A spell of another mod, that is only found where that mod says, never on a scroll of chance. Its name, its description and its picture are looked for where those of this mod are. To be called while the game starts. */
    public static Spell teach(String id, School school, int mana, int castTime, int cooldown, Spell.Pose pose, Spell.Action action) {
        TAUGHT.add(id);
        return add(id, school, mana, castTime, cooldown, 0, pose, action).lasting();
    }

    /** Whether it can be on any scroll. */
    public static boolean common(Spell spell) {
        return !TAUGHT.contains(spell.id);
    }

    public static Spell get(String id) {
        return ALL.get(id);
    }

    public static Collection<Spell> all() {
        return ALL.values();
    }

    public static List<String> ids() {
        return List.copyOf(ALL.keySet());
    }

    // ---- fire

    private static boolean emberLance(ServerPlayer caster, float power) {
        SpellEntity.shoot(caster, SpellEntity.Kind.LANCE, caster.getLookAngle(), 1.7F, 8F * power, 1F);
        sound(caster.level(), caster.position(), SoundEvents.BLAZE_SHOOT.value(), 0.9F, 1.3F);
        return true;
    }

    private static boolean dragonBreath(ServerPlayer caster, float power) {
        Vec3 eye = caster.getEyePosition(), look = caster.getLookAngle();
        for (LivingEntity target : targets(caster, eye.add(look.scale(4.5)), 6)) {
            Vec3 to = target.getBoundingBox().getCenter().subtract(eye);
            if (to.length() < 9.5 && to.normalize().dot(look) > 0.82 && caster.hasLineOfSight(target)) {
                hurt(caster, caster, target, School.FIRE, 2.2F * power);
                ignite(caster, target, 80);
            }
        }
        if (caster.tickCount % 2 == 0) sound(caster.level(), caster.position(), SoundEvents.FIRE_AMBIENT, 1.2F, 0.7F);
        return true;
    }

    private static boolean phoenixRise(ServerPlayer caster, float power) {
        for (LivingEntity target : targets(caster, caster.position(), 5)) {
            hurt(caster, caster, target, School.FIRE, 9F * power);
            ignite(caster, target, 100);
            Vec3 away = target.position().subtract(caster.position());
            target.push(away.x * 0.25, 0.45, away.z * 0.25);
            target.syncVelocity = true;
        }
        Vec3 look = caster.getLookAngle();
        caster.setDeltaMovement(look.x * 0.7, 1.25, look.z * 0.7);
        caster.syncVelocity = true;
        caster.resetFallDistance();
        caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 140, 0, false, false));
        caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, false, false));
        caster.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false));
        fx(caster.level(), FxKind.SHOCKWAVE, School.FIRE, caster.position(), Vec3.ZERO, 5, 16, 0);
        fx(caster.level(), FxKind.IMPACT, School.FIRE, caster.position().add(0, 0.6, 0), Vec3.ZERO, 3, 14, 0);
        fx(caster.level(), FxKind.WINGS, School.FIRE, caster.position(), Vec3.ZERO, 1, 100, caster.getId());
        sound(caster.level(), caster.position(), SoundEvents.FIRECHARGE_USE, 1.4F, 0.6F);
        return true;
    }

    private static boolean fallingStar(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 48));
        Vec3 from = target.add(caster.getLookAngle().multiply(-14, 0, -14)).add(0, 32, 0);
        SpellEntity meteor = SpellEntity.create(caster, SpellEntity.Kind.METEOR, from, 26F * power, 1.6F);
        meteor.setDeltaMovement(target.subtract(from).normalize().scale(1.25));
        meteor.setTarget(target);
        caster.level().addFreshEntity(meteor);
        fx(caster.level(), FxKind.SIGIL, School.FIRE, target.add(0, 0.06, 0), new Vec3(0, 1, 0), 5, 40, 0);
        sound(caster.level(), target, SoundEvents.FIRECHARGE_USE, 3F, 0.4F);
        return true;
    }

    // ---- ice

    private static boolean frostShards(ServerPlayer caster, float power) {
        for (int i = -2; i <= 2; i++) {
            Vec3 look = Vec3.directionFromRotation(caster.getXRot() - (2 - Math.abs(i)) * 1.5F, caster.getYRot() + i * 6);
            SpellEntity.shoot(caster, SpellEntity.Kind.SHARD, look, 1.9F, 3.2F * power, 0.8F);
        }
        sound(caster.level(), caster.position(), SoundEvents.PLAYER_HURT_FREEZE, 0.9F, 1.5F);
        return true;
    }

    /** Ice spikes race away from the caster; each one hits what stands on it. */
    private static boolean glacierBurst(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 forward = Vec3.directionFromRotation(0, yaw(caster)), side = new Vec3(-forward.z, 0, forward.x);
        Vec3 origin = caster.position();
        List<LivingEntity> already = new ArrayList<>();
        for (int step = 1; step <= 7; step++) {
            int s = step;
            later(level, step * 2, () -> {
                float width = 0.4F + s * 0.28F;
                for (int i = -1; i <= 1; i++) {
                    Vec3 at = ground(level, origin.add(forward.scale(s * 1.45)).add(side.scale(i * width)).add(0, 1.5, 0));
                    if (Math.abs(at.y - origin.y) > 4) continue;
                    Vec3 lean = forward.scale(0.45).add(side.scale(i * 0.35)).add(0, 1, 0);
                    fx(level, FxKind.SPIKE, School.ICE, at, lean.normalize(), (i == 0 ? 2.4F : 1.6F) + level.getRandom().nextFloat() * 0.7F, 34, 0);
                }
                Vec3 centre = ground(level, origin.add(forward.scale(s * 1.45)).add(0, 1.5, 0));
                sound(level, centre, SoundEvents.GLASS.breakSound().orElseThrow().value(), 0.9F, 0.6F + s * 0.05F);
                for (LivingEntity target : targets(caster, centre.add(0, 0.8, 0), 1.3F + width)) {
                    if (already.contains(target)) continue;
                    already.add(target);
                    hurt(caster, caster, target, School.ICE, 11F * power);
                    chill(caster, target, 100);
                    target.push(forward.x * 0.2, 0.55, forward.z * 0.2);
                    target.syncVelocity = true;
                }
            });
        }
        fx(level, FxKind.SIGIL, School.ICE, origin.add(0, 0.06, 0), new Vec3(0, 1, 0), 2.2F, 24, 0);
        return true;
    }

    private static boolean frozenTomb(ServerPlayer caster, float power) {
        LivingEntity target = lookedAt(caster, 24);
        if (target == null) return false;
        ServerLevel level = caster.level();
        hurt(caster, caster, target, School.ICE, 7F * power);
        target.addEffect(new MobEffectInstance(IafMobEffects.FROZEN, MageBonus.lasting(caster, School.ICE, (int) (80 * Math.min(power, 2F))), 0, false, false), caster);
        float r = target.getBbWidth() * 0.75F + 0.35F;
        for (int i = 0; i < 7; i++) {
            double a = i * Mth.TWO_PI / 7;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            fx(level, FxKind.SPIKE, School.ICE, target.position().add(out.scale(r)), out.scale(0.55).add(0, 1, 0).normalize(), 0.7F + target.getBbHeight() * 0.45F, 44, 0);
        }
        fx(level, FxKind.SIGIL, School.ICE, target.position().add(0, 0.06, 0), new Vec3(0, 1, 0), r + 1.3F, 60, 0);
        fx(level, FxKind.IMPACT, School.ICE, target.getBoundingBox().getCenter(), Vec3.ZERO, 1.6F, 12, 0);
        sound(level, target.position(), SoundEvents.PLAYER_HURT_FREEZE, 1.3F, 0.6F);
        return true;
    }

    private static boolean blizzard(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 32));
        caster.level().addFreshEntity(SpellEntity.create(caster, SpellEntity.Kind.BLIZZARD, target, 2.6F * power, 6F));
        sound(caster.level(), target, SoundEvents.PLAYER_HURT_FREEZE, 2F, 0.4F);
        return true;
    }

    // ---- lightning

    private static boolean chainSpark(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 from = hand(caster);
        LivingEntity target = lookedAt(caster, 22);
        sound(level, caster.position(), SoundEvents.TRIDENT_THUNDER.value(), 0.5F, 1.9F);
        if (target == null) {
            fx(level, FxKind.BOLT, School.LIGHTNING, from, aim(caster, 22), 0.07F, 8, 0);
            return true;
        }
        List<LivingEntity> hit = new ArrayList<>();
        float damage = 7F * power;
        while (target != null && hit.size() < 5) {
            Vec3 to = target.getBoundingBox().getCenter();
            hurt(caster, caster, target, School.LIGHTNING, damage);
            fx(level, FxKind.BOLT, School.LIGHTNING, from, to, 0.09F - hit.size() * 0.012F, 9, 0);
            fx(level, FxKind.IMPACT, School.LIGHTNING, to, Vec3.ZERO, 0.8F, 8, 0);
            hit.add(target);
            damage *= 0.75F;
            from = to;
            target = targets(caster, to, 7).stream().filter(e -> !hit.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(to))).orElse(null);
        }
        return true;
    }

    private static boolean stormStep(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 start = caster.position(), look = caster.getLookAngle();
        Vec3 best = null;
        for (double d = 0.5; d <= 13; d += 0.5) {
            Vec3 at = start.add(look.scale(d));
            if (!level.noCollision(caster, caster.getBoundingBox().move(at.subtract(start)))) {
                // step onto ledges, otherwise stop at the wall
                Vec3 up = at.add(0, 1.05, 0);
                if (!level.noCollision(caster, caster.getBoundingBox().move(up.subtract(start)))) break;
                at = up;
            }
            // never end inside somebody
            if (level.getEntitiesOfClass(LivingEntity.class, caster.getBoundingBox().move(at.subtract(start)).inflate(0.3), e -> e != caster && e.isAlive()).isEmpty()) best = at;
        }
        if (best == null || best.distanceTo(start) < 1) return false;
        Vec3 chest = new Vec3(0, 1, 0);
        for (LivingEntity target : targets(caster, start.add(best).scale(0.5), 8)) {
            if (target.getBoundingBox().inflate(1.1).clip(start.add(chest), best.add(chest)).isPresent()) {
                hurt(caster, caster, target, School.LIGHTNING, 8F * power);
                fx(level, FxKind.IMPACT, School.LIGHTNING, target.getBoundingBox().getCenter(), Vec3.ZERO, 1, 8, 0);
            }
        }
        caster.stopRiding();
        caster.teleportTo(best.x, best.y, best.z);
        caster.resetFallDistance();
        fx(level, FxKind.BLINK, School.LIGHTNING, start, best, 1, 14, 0);
        sound(level, start, SoundEvents.TRIDENT_THUNDER.value(), 0.8F, 1.6F);
        sound(level, best, SoundEvents.TRIDENT_THUNDER.value(), 0.8F, 1.8F);
        return true;
    }

    private static boolean tempestOrb(ServerPlayer caster, float power) {
        SpellEntity.shoot(caster, SpellEntity.Kind.ORB, caster.getLookAngle(), 0.32F, 4F * power, 1.5F);
        sound(caster.level(), caster.position(), SoundEvents.BEACON_ACTIVATE, 1F, 1.8F);
        return true;
    }

    private static boolean thunderJudgement(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 centre = ground(level, aim(caster, 40));
        fx(level, FxKind.SIGIL, School.LIGHTNING, centre.add(0, 0.06, 0), new Vec3(0, 1, 0), 7, 62, 0);
        for (int i = 0; i < 9; i++) {
            boolean last = i == 8;
            later(level, 10 + i * 5, () -> {
                List<LivingEntity> near = targets(caster, centre, 7);
                Vec3 at = centre;
                if (!last) {
                    // look for somebody to punish, otherwise strike anywhere inside the circle
                    if (!near.isEmpty() && level.getRandom().nextFloat() < 0.75F) at = near.get(level.getRandom().nextInt(near.size())).position();
                    else {
                        double a = level.getRandom().nextDouble() * Mth.TWO_PI, r = Math.sqrt(level.getRandom().nextDouble()) * 6.5;
                        at = ground(level, centre.add(Math.cos(a) * r, 3, Math.sin(a) * r));
                    }
                }
                float radius = last ? 7 : 2.4F;
                for (LivingEntity target : targets(caster, at, radius)) hurt(caster, caster, target, School.LIGHTNING, (last ? 14F : 6F) * power);
                fx(level, FxKind.STRIKE, School.LIGHTNING, at, Vec3.ZERO, last ? 3.2F : 1.2F, last ? 16 : 10, 0);
                sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, last ? 3F : 1.2F, last ? 0.7F : 1.3F);
                if (last) sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 4F, 0.8F);
            });
        }
        return true;
    }

    // ---- water

    private static boolean tideBlades(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        for (int i = 0; i < 3; i++)
            later(level, i * 4, () -> {
                if (!caster.isAlive()) return;
                SpellEntity.shoot(caster, SpellEntity.Kind.BLADE, caster.getLookAngle(), 1.35F, 5F * power, 1.15F);
                sound(level, caster.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.5F, 1.6F);
            });
        return true;
    }

    /** Lifts the target inside a bubble, where it can do nothing until it bursts. */
    private static boolean bubblePrison(ServerPlayer caster, float power) {
        LivingEntity target = lookedAt(caster, 24);
        if (target == null) return false;
        ServerLevel level = caster.level();
        int time = MageBonus.lasting(caster, School.WATER, 64);
        boolean huge = target.getBbWidth() > 3.5F;
        hurt(caster, caster, target, School.WATER, 4F * power);
        soak(caster, target, time + 100);
        target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time, huge ? 2 : 6, false, false), caster);
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, time, 3, false, false), caster);
        for (int i = 0; i < time; i++) {
            int step = i;
            later(level, i + 1, () -> {
                if (!target.isAlive()) return;
                if (!huge) {
                    target.setDeltaMovement(0, step < 18 ? 0.17 : Math.sin(step * 0.25) * 0.025, 0);
                    target.syncVelocity = true;
                }
                target.resetFallDistance();
                if (step % 16 == 8) sound(level, target.position(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.2F, 0.6F);
            });
        }
        later(level, time + 1, () -> {
            if (target.isRemoved()) return;
            Vec3 at = target.getBoundingBox().getCenter();
            for (LivingEntity e : targets(caster, at, 3.5)) {
                hurt(caster, caster, e, School.WATER, (e == target ? 10F : 5F) * power);
                soak(caster, e, 100);
            }
            fx(level, FxKind.IMPACT, School.WATER, at, Vec3.ZERO, 2.4F, 16, 0);
            sound(level, at, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4F, 0.9F);
        });
        fx(level, FxKind.BUBBLE, School.WATER, target.position(), Vec3.ZERO, Math.max(target.getBbHeight(), target.getBbWidth()) * 0.62F + 0.35F, time + 2, target.getId());
        fx(level, FxKind.SIGIL, School.WATER, target.position().add(0, 0.06, 0), new Vec3(0, 1, 0), target.getBbWidth() + 1.6F, time, 0);
        sound(level, target.position(), SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 1.5F, 0.8F);
        return true;
    }

    private static boolean tidalWave(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 forward = Vec3.directionFromRotation(0, yaw(caster));
        SpellEntity wave = SpellEntity.create(caster, SpellEntity.Kind.WAVE, ground(level, caster.position().add(forward.scale(1.5)).add(0, 1, 0)), 11F * power, 1F);
        wave.setDeltaMovement(forward.scale(0.72));
        level.addFreshEntity(wave);
        fx(level, FxKind.SHOCKWAVE, School.WATER, caster.position(), Vec3.ZERO, 3, 14, 0);
        sound(level, caster.position(), SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.6F, 0.6F);
        sound(level, caster.position(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2F, 0.5F);
        return true;
    }

    /** A whirlpool drags everybody in; then a serpent of water comes out of it and falls on them. */
    private static boolean leviathan(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 36));
        caster.level().addFreshEntity(SpellEntity.create(caster, SpellEntity.Kind.MAELSTROM, target, 2.5F * power, 7F));
        sound(caster.level(), target, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE, 3F, 0.5F);
        return true;
    }

    // ---- plant

    /** Leaves that fly like boomerangs and cut on the way out and on the way back. */
    private static boolean razorLeaves(ServerPlayer caster, float power) {
        for (int i = -1; i <= 1; i++)
            SpellEntity.shoot(caster, SpellEntity.Kind.LEAF, Vec3.directionFromRotation(caster.getXRot() - (1 - Math.abs(i)) * 1.5F, caster.getYRot() + i * 11), 1.4F, 3F * power, 1F);
        sound(caster.level(), caster.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.5F);
        sound(caster.level(), caster.position(), SoundEvents.CAVE_VINES_PICK_BERRIES, 1.2F, 0.7F);
        return true;
    }

    /** Vines wrap the target and whoever is beside it, and squeeze the life out of them for the caster. */
    private static boolean stranglingVines(ServerPlayer caster, float power) {
        LivingEntity target = lookedAt(caster, 24);
        if (target == null) return false;
        ServerLevel level = caster.level();
        int time = MageBonus.lasting(caster, School.PLANT, 80);
        List<LivingEntity> victims = new ArrayList<>(targets(caster, target.position(), 5));
        victims.remove(target);
        victims.sort(Comparator.comparingDouble(target::distanceToSqr));
        victims = new ArrayList<>(victims.subList(0, Math.min(3, victims.size())));
        victims.addFirst(target);
        for (int i = 0; i < victims.size(); i++) {
            LivingEntity victim = victims.get(i);
            boolean huge = victim.getBbWidth() > 3.5F;
            float share = i == 0 ? 1 : 0.6F;
            later(level, 1 + i * 4, () -> {
                if (!victim.isAlive()) return;
                root(caster, victim, time + 40);
                fx(level, FxKind.VINES, School.PLANT, victim.position(), Vec3.ZERO, 1, time, victim.getId());
                fx(level, FxKind.SIGIL, School.PLANT, victim.position().add(0, 0.06, 0), new Vec3(0, 1, 0), victim.getBbWidth() * 0.7F + 1, time, 0);
                sound(level, victim.position(), SoundEvents.CAVE_VINES_PICK_BERRIES, 1.5F, 0.5F);
            });
            for (int t = 0; t < time; t++) {
                int step = t;
                later(level, 6 + i * 4 + t, () -> {
                    if (!victim.isAlive() || !caster.isAlive()) return;
                    if (!huge) {
                        victim.setDeltaMovement(0, Math.min(0, victim.getDeltaMovement().y), 0);
                        victim.syncVelocity = true;
                    }
                    if (step % 10 != 5) return;
                    if (hurt(caster, caster, victim, School.PLANT, 2F * power * share)) {
                        caster.heal(0.7F * share);
                        fx(level, FxKind.DRAIN, School.PLANT, victim.getBoundingBox().getCenter(), Vec3.ZERO, share, 16, caster.getId());
                    }
                    sound(level, victim.position(), SoundEvents.PLAYER_ATTACK_WEAK, 0.5F, 0.5F);
                });
            }
        }
        return true;
    }

    private static boolean lifeBloom(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 at = ground(level, caster.position().add(0, 0.5, 0));
        level.addFreshEntity(SpellEntity.create(caster, SpellEntity.Kind.BLOOM, at, 2F * power, 5F));
        for (LivingEntity friend : friends(caster, at, 5)) {
            friend.removeEffect(MobEffects.POISON);
            friend.removeEffect(MobEffects.WITHER);
        }
        fx(level, FxKind.SHOCKWAVE, School.PLANT, at, Vec3.ZERO, 5, 16, 0);
        sound(level, at, SoundEvents.BONE_MEAL_USE, 2F, 0.6F);
        sound(level, at, SoundEvents.AMETHYST_BLOCK_CHIME, 2F, 0.7F);
        return true;
    }

    /** A colossal carnivorous plant grows where the caster looks and eats whoever is near. */
    private static boolean devourer(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 36));
        caster.level().addFreshEntity(SpellEntity.create(caster, SpellEntity.Kind.DEVOURER, target, 1.6F * power, 7F));
        sound(caster.level(), target, SoundEvents.RAVAGER_ROAR, 1.5F, 0.5F);
        return true;
    }

    // ---- earth

    /** A rock torn out of the ground, which breaks into splinters where it falls. */
    private static boolean boulderToss(ServerPlayer caster, float power) {
        Vec3 floor = ground(caster.level(), caster.position().add(Vec3.directionFromRotation(0, caster.getYRot()).scale(1.3)));
        fx(caster.level(), FxKind.SHOCKWAVE, School.EARTH, floor, Vec3.ZERO, 1.2F, 9, 0);
        SpellEntity.shoot(caster, SpellEntity.Kind.BOULDER, Vec3.directionFromRotation(caster.getXRot() - 2.5F, caster.getYRot()), 1.35F, 7F * power, 0.6F);
        sound(caster.level(), caster.position(), SoundEvents.MACE_SMASH_GROUND, 0.7F, 1.1F);
        return true;
    }

    /** Two rows of fangs run over the ground and close like a jaw on whoever is between them. */
    private static boolean stoneJaws(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        Vec3 forward = Vec3.directionFromRotation(0, yaw(caster)), side = new Vec3(-forward.z, 0, forward.x), start = caster.position();
        java.util.Set<LivingEntity> bitten = new java.util.HashSet<>();
        for (int i = 0; i < 9; i++) {
            double far = 2.2 + i * 1.5, open = 1.15 + 0.5 * Math.sin(i * Math.PI / 8);
            int row = i;
            later(level, 1 + i, () -> {
                Vec3 middle = ground(level, start.add(forward.scale(far)).add(0, 2.5, 0));
                if (Math.abs(middle.y - start.y) > 6) return;
                for (int s = -1; s <= 1; s += 2) {
                    Vec3 at = ground(level, middle.add(side.scale(s * open)).add(0, 2, 0));
                    fx(level, FxKind.FANG, School.EARTH, at, new Vec3(0, 1, 0).add(side.scale(-s * 0.62)).add(forward.scale(0.12)), 2.1F + 0.9F * (float) Math.sin(row * Math.PI / 8), 34, row);
                }
                for (LivingEntity e : targets(caster, middle.add(0, 0.8, 0), 2.1)) {
                    if (!bitten.add(e)) continue;
                    hurt(caster, caster, e, School.EARTH, 10F * power);
                    fracture(caster, e, 160);
                    lift(e, 0.62);
                }
                if (row % 2 == 0) sound(level, middle, SoundEvents.MACE_SMASH_GROUND, 1.1F, 0.6F + row * 0.03F);
            });
        }
        return true;
    }

    /** Crystals turn around the caster and friends and take the blows; at the end they fly at the enemies. */
    private static boolean crystalBulwark(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        int time = MageBonus.lasting(caster, School.EARTH, 200);
        for (LivingEntity friend : friends(caster, caster.position(), 6)) {
            friend.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, time, friend == caster ? 1 : 0, false, false, true), caster);
            friend.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, time, friend == caster ? 2 : 1, false, false, true), caster);
            fx(level, FxKind.BULWARK, School.EARTH, friend.position(), Vec3.ZERO, friend.getBbWidth() * 0.6F + 0.75F, time, friend.getId());
        }
        for (LivingEntity e : targets(caster, caster.position().add(0, 1, 0), 4.5)) {
            hurt(caster, caster, e, School.EARTH, 4F * power);
            fracture(caster, e, 100);
            Vec3 away = e.position().subtract(caster.position()).multiply(1, 0, 1).normalize();
            e.push(away.x * 0.9, 0.35, away.z * 0.9);
            e.syncVelocity = true;
        }
        fx(level, FxKind.SHOCKWAVE, School.EARTH, ground(level, caster.position()), Vec3.ZERO, 4.5F, 14, 0);
        sound(level, caster.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 2F, 0.7F);
        sound(level, caster.position(), SoundEvents.MACE_SMASH_GROUND, 1.2F, 0.7F);
        later(level, time, () -> {
            if (!caster.isAlive() || caster.level() != level) return;
            Vec3 from = caster.getBoundingBox().getCenter();
            List<LivingEntity> near = new ArrayList<>(targets(caster, from, 9));
            near.sort(Comparator.comparingDouble(caster::distanceToSqr));
            for (LivingEntity e : near.subList(0, Math.min(6, near.size()))) {
                hurt(caster, caster, e, School.EARTH, 5F * power);
                fx(level, FxKind.IMPACT, School.EARTH, e.getBoundingBox().getCenter(), Vec3.ZERO, 0.8F, 10, 0);
            }
            sound(level, from, SoundEvents.AMETHYST_BLOCK_CHIME, 2F, 0.6F);
        });
        return true;
    }

    /** A giant of rock gets half out of the ground and hits it with its fists. */
    private static boolean colossus(ServerPlayer caster, float power) {
        // never so close that it would come out under the feet of the caster
        Vec3 aim = aim(caster, 36), away = aim.subtract(caster.position()).multiply(1, 0, 1), look = Vec3.directionFromRotation(0, caster.getYRot());
        if (away.length() < 7) aim = caster.position().add((away.dot(look) > 0.5 ? away.normalize() : look).scale(7)).add(0, 2, 0);
        Vec3 target = ground(caster.level(), aim);
        SpellEntity giant = SpellEntity.create(caster, SpellEntity.Kind.COLOSSUS, target, 11F * power, 7.5F);
        giant.setYRot(caster.getYRot());
        caster.level().addFreshEntity(giant);
        sound(caster.level(), target, SoundEvents.WARDEN_EMERGE, 2.5F, 0.6F);
        return true;
    }

    // ---- wind

    /** Eight sharp feathers, one after another from side to side, that bend their way towards the enemies. */
    private static boolean featherStorm(ServerPlayer caster, float power) {
        for (int i = 0; i < 8; i++) {
            int n = i;
            later(caster.level(), i, () -> {
                if (!caster.isAlive()) return;
                float yaw = (n % 2 == 0 ? 1 : -1) * (1.5F + n * 0.8F), pitch = (n % 3 - 1) * 2F;
                SpellEntity.shoot(caster, SpellEntity.Kind.FEATHER, Vec3.directionFromRotation(caster.getXRot() + pitch, caster.getYRot() + yaw), 1.75F, 1.7F * power, 0.9F);
                if (n % 2 == 0) sound(caster.level(), caster.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.5F + n * 0.05F);
            });
        }
        return true;
    }

    /** A column of air takes a group of enemies up to the sky, and then drops them. */
    private static boolean skyfall(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 30));
        caster.level().addFreshEntity(SpellEntity.create(caster, SpellEntity.Kind.UPDRAFT, target, 13F * power, 4.2F));
        sound(caster.level(), target, SoundEvents.BREEZE_CHARGE, 1.6F, 0.7F);
        return true;
    }

    /** The wind carries the caster and friends, and takes arrows and enemies away from them. */
    private static boolean zephyrMantle(ServerPlayer caster, float power) {
        ServerLevel level = caster.level();
        int time = MageBonus.lasting(caster, School.WIND, 220);
        for (LivingEntity friend : friends(caster, caster.position(), 6)) {
            friend.addEffect(new MobEffectInstance(MobEffects.SPEED, time, friend == caster ? 2 : 1, false, false, true), caster);
            friend.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, time, 1, false, false, true), caster);
            friend.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, time, 0, false, false, true), caster);
            fx(level, FxKind.MANTLE, School.WIND, friend.position(), Vec3.ZERO, friend.getBbWidth() * 0.6F + 0.7F, time, friend.getId());
            deflect(level, friend, time);
        }
        for (LivingEntity e : targets(caster, caster.position().add(0, 1, 0), 5)) {
            hurt(caster, caster, e, School.WIND, 5F * power);
            adrift(caster, e, 120);
            Vec3 away = e.position().subtract(caster.position()).multiply(1, 0, 1).normalize();
            e.push(away.x * 1.1, 0.42, away.z * 1.1);
            e.syncVelocity = true;
        }
        fx(level, FxKind.SHOCKWAVE, School.WIND, ground(level, caster.position()), Vec3.ZERO, 5, 14, 0);
        sound(level, caster.position(), SoundEvents.WIND_CHARGE_BURST.value(), 1.2F, 0.8F);
        return true;
    }

    /** Turns aside what flies towards somebody, for some ticks. */
    static void deflect(ServerLevel level, LivingEntity friend, int ticks) {
        if (ticks <= 0 || !friend.isAlive() || friend.level() != level) return;
        Vec3 middle = friend.getBoundingBox().getCenter();
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class, friend.getBoundingBox().inflate(2.4), p -> p.getOwner() != friend && !p.onGround() && !(p instanceof SpellEntity))) {
            if (projectile.getOwner() instanceof LivingEntity shooter && friend.isAlliedTo(shooter)) continue;
            Vec3 away = projectile.position().subtract(middle).normalize(), motion = projectile.getDeltaMovement();
            if (motion.dot(away) > 0) continue;
            projectile.setDeltaMovement(away.add(-away.z * 0.8, 0.25, away.x * 0.8).normalize().scale(Math.max(0.5, motion.length() * 0.6)));
            projectile.syncVelocity = true;
            sound(level, projectile.position(), SoundEvents.BREEZE_DEFLECT, 0.9F, 1.2F);
        }
        later(level, 1, () -> deflect(level, friend, ticks - 1));
    }

    /** An enormous bird of wind circles over the place, dives on the enemies and at last leaves a tornado. */
    private static boolean greatRoc(ServerPlayer caster, float power) {
        Vec3 target = ground(caster.level(), aim(caster, 40));
        caster.level().addFreshEntity(SpellEntity.create(caster, SpellEntity.Kind.ROC, target, 9F * power, 10F));
        sound(caster.level(), target, SoundEvents.PHANTOM_AMBIENT, 3F, 0.4F);
        return true;
    }
}
