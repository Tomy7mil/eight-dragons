package dragonbeasts;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;

import java.util.List;

/** Animals that defend themselves or hunt, golems, and what comes on the wind. */
final class Wilds {
    private Wilds() {
    }

    static void load() {
        Kits.add(EntityTypes.WOLF, new Kit(Theme.WIND, 3, Moves.pounce("wolf.ankle", 2, 6, 1.1, 1.3).time(14, 14).hurt((d, e) -> d.effect(e, MobEffects.SLOWNESS, 40, 1)), encircle()));
        Kits.add(EntityTypes.FOX, new Kit(Theme.WIND, 3, Moves.pounce("fox.pounce", 2, 6, 1.1, 1.5)));
        Kits.add(EntityTypes.OCELOT, new Kit(Theme.WIND, 3, Moves.pounce("ocelot.pounce", 2, 6, 1.1, 1.5)));
        Kits.add(EntityTypes.CAT, new Kit(Theme.WIND, 3, Moves.pounce("cat.pounce", 2, 5, 1, 1.5)));
        Kits.add(EntityTypes.RABBIT, new Kit(Theme.BLOOD, 5, Moves.pounce("rabbit.throat", 2, 7, 1.1, 1.4)));
        Kits.add(EntityTypes.POLAR_BEAR, new Kit(Theme.FROST, 6, Moves.sweep("polar_bear.maul", 3, 42, 1.5).pose(Pose.NONE).time(20, 6).when(Wilds::grown).at(0, d -> ((PolarBear) d.mob).setStanding(true)).act(4, d -> ((PolarBear) d.mob).setStanding(false)).after(d -> ((PolarBear) d.mob).setStanding(false)), Moves.call("polar_bear.roar", 24).level(35).range(0, 5).rest(300).when(Wilds::grown).warn(d -> d.circle(d.mob.position(), 4.4)).lock(3).act(d -> {
            d.fx(FxKind.SHOCKWAVE, d.mob.position(), 5, 14);
            for (LivingEntity e : d.around(d.mob.position(), 4.4, 3)) {
                d.effect(e, MobEffects.SLOWNESS, 60, 1);
                d.effect(e, MobEffects.WEAKNESS, 100, 0);
            }
        })));
        Kits.add(EntityTypes.PANDA, new Kit(Theme.VENOM, 6, Moves.charge("panda.roll", 7, 0.8, 0.55, 1.2).pose(Pose.ROLL).when(Wilds::grown).hurt((d, e) -> d.shove(e, d.dir, 0.6, 0.3))));
        for (var llama : List.of(EntityTypes.LLAMA, EntityTypes.TRADER_LLAMA)) Kits.add(llama, new Kit(Theme.WATER, 2, Moves.spit(llama == EntityTypes.LLAMA ? "llama.eyes" : "trader_llama.eyes", 9, 1, ParticleTypes.SPIT).when(Wilds::grown).pose(Pose.HOWL).hurt((d, e) -> d.effect(e, MobEffects.BLINDNESS, 30, 0))));
        Kits.add(EntityTypes.GOAT, new Kit(Theme.EARTH, 2, Moves.charge("goat.butt", 9, 0.6, 0.75, 1.6).when(Wilds::grown).hurt((d, e) -> d.shove(e, d.dir, 1, 0.4))).revenge());
        Kits.add(EntityTypes.BEE, new Kit(Theme.GOLD, 2, Moves.dash("bee.dive", 1.5, 6, 0.6, 0).hurt((_, _) -> {
        }).during(0, 14, (d, _) -> {
            for (LivingEntity e : d.foes(d.mob.getBoundingBox().inflate(0.35))) if (d.count++ == 0) {
                d.mob.doHurtTarget(d.level, e);
                d.end();
            }
        })));
        Kits.add(EntityTypes.IRON_GOLEM, new Kit(Theme.EARTH, 12, Moves.slam("iron_golem.quake", 4, 0.9).time(20, 5).act(d -> d.fx(FxKind.SHOCKWAVE, d.mob.position().add(d.dir), 5.5, 16)).hurt((d, e) -> d.shove(e, 0.2, 0.5)), Moves.sweep("iron_golem.swat", 3.4, 50, 0.9).level(20).time(19, 4).hurt((d, e) -> d.shove(e, 1, 0.45))));
        BlockParticleOption snow = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SNOW_BLOCK.defaultBlockState());
        Kits.add(EntityTypes.SNOW_GOLEM, new Kit(Theme.FROST, 3, Moves.under("snow_golem.ball", 12, 2, 1).range(2, 12).pose(Pose.THROW).winding((d, t) -> {
            double k = Math.clamp((t - 9) / 13.0, 0, 1);
            d.puff(snow, d.mob.getEyePosition().add(0, 0.6, 0).lerp(d.at, k).add(0, Math.sin(k * Math.PI) * 2.5, 0), 6, 0.2, 0.02);
        }).act(d -> d.puff(snow, d.at.add(0, 0.3, 0), 60, 0.8, 0.2)).hurt((d, e) -> Undead.cold(d, e, 80))));
        BlockParticleOption root = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PALE_OAK_WOOD.defaultBlockState());
        Kits.add(EntityTypes.CREAKING, new Kit(Theme.BLOOD, 3, Moves.under("creaking.roots", 9, 1.7, 1.2).time(26, 4).blind().winding((d, t) -> {
            if (t > 5 && t % 2 == 0) d.puff(root, d.at.add(0, 0.1, 0), 6, 0.6, 0.05);
        }).act(d -> d.puff(root, d.at.add(0, 0.6, 0), 50, 0.6, 0.1)).hurt((d, e) -> d.effect(e, MobEffects.SLOWNESS, 40, 3)), Moves.sweep("creaking.swipe", 3.4, 36, 1.5).level(35)));
        Kits.add(EntityTypes.CAMEL_HUSK, new Kit(Theme.EARTH, 5, trample("camel_husk.trample")).ridden());
        Kits.add(EntityTypes.ZOMBIE_HORSE, new Kit(Theme.VENOM, 4, trample("zombie_horse.trample")).ridden());
        Kits.add(EntityTypes.PHANTOM, new Kit(Theme.VOID, 6, Moves.dash("phantom.dive", 4, 22, 1.15, 1.35), Moves.slam("phantom.gust", 3.4, 0.6).level(35).up(4).floats().swims().pose(Pose.REAR).act(d -> d.puff(ParticleTypes.CLOUD, d.mob.position(), 30, 0.8, 0.25)).hurt((d, e) -> d.shove(e, 0.95, 0.3))));
        Kits.add(EntityTypes.BREEZE, new Kit(Theme.WIND, 4, Moves.slam("breeze.twister", 3, 0.9).floats().up(4).pose(Pose.SPIN).winding((d, t) -> {
            if (t % 2 == 0) d.puff(ParticleTypes.SMALL_GUST, d.mob.position().add(Math.cos(t * 0.8) * 2, 0.3 + t * 0.08, Math.sin(t * 0.8) * 2), 1, 0.1, 0);
        }).act(d -> d.puff(ParticleTypes.GUST, d.mob.position().add(0, 0.8, 0), 6, 1.3, 0)).hurt((d, e) -> d.shove(e, 0.3, 0.72)), Moves.spit("breeze.gale", 10, 0.7, ParticleTypes.GUST).level(35).floats().pose(Pose.THROW).hurt((d, e) -> d.shove(e, d.dir, 1.2, 0.3))));
    }

    private static boolean grown(Mob m, LivingEntity prey) {
        return !m.isBaby();
    }

    private static Trick trample(String name) {
        return Moves.charge(name, 11, 0.9, 0.62, 1.2).range(3, 11).hurt((d, e) -> d.shove(e, 0.6, 0.3));
    }

    /** One howls, the others leap to where the way out would be. */
    private static Trick encircle() {
        return Moves.call("wolf.pack", 22).level(20).range(0, 10).when((m, _) -> Undead.kin(m) > 0).act(d -> {
            List<Mob> pack = d.pack(16);
            Vec3 c = d.target.position();
            double from = Math.atan2(-d.dir.z, -d.dir.x);
            for (int i = 0; i < pack.size(); i++) {
                Mob m = pack.get(i);
                double a = from + Math.PI * 2 * (i + 1) / (pack.size() + 1);
                Vec3 to = c.add(Math.cos(a) * 3, 0, Math.sin(a) * 3);
                if (Brawl.doing(m) == null && m.onGround() && m.position().distanceTo(to) < 9) Doing.leap(m, to, 11);
                m.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1));
                Mood.rouse(m);
            }
            d.effect(d.mob, MobEffects.SPEED, 100, 1);
            d.aura(ParticleTypes.CLOUD, 4, 0.02);
        });
    }
}
