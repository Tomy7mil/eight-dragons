package dragonbeasts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;

/** What has many legs, and what hisses. */
final class Crawlers {
    private Crawlers() {
    }

    static void load() {
        Kits.add(EntityTypes.SPIDER, new Kit(Theme.WEB, 2, web("spider.web"), Moves.pounce("spider.pounce", 3, 9, 1.9, 2).level(35)));
        Kits.add(EntityTypes.CAVE_SPIDER, new Kit(Theme.VENOM, 2, Moves.spit("cave_spider.venom", 8, 1.2, ParticleTypes.ITEM_SLIME).pose(Pose.REAR).hurt((d, e) -> d.effect(e, MobEffects.POISON, 100, 0)), Moves.pounce("cave_spider.pounce", 2, 7, 1.2, 1.8).level(35).hurt((d, e) -> d.effect(e, MobEffects.POISON, 60, 0))));
        Kits.add(EntityTypes.SILVERFISH, new Kit(Theme.EARTH, 1, Moves.emerge("silverfish.dig", 7, 1.4, 2, ParticleTypes.POOF)));
        Kits.add(EntityTypes.ENDERMITE, new Kit(Theme.VOID, 2, Moves.emerge("endermite.blink", 8, 1.4, 1.7, ParticleTypes.PORTAL)));
        Kits.add(EntityTypes.CREEPER, new Kit(Theme.VENOM, 4, feint(), fuse()));
    }

    /** A thread that pulls whoever it catches. */
    static Trick web(String name) {
        return new Trick(name).range(1.5, 10).up(5).time(18, 4).lock(4).pose(Pose.REAR).breaks().warn(d -> d.lane(11, 0.75)).winding((d, t) -> {
            if (t % 3 == 0) d.puff(ParticleTypes.ITEM_COBWEB, d.mob.getEyePosition().add(d.dir.scale(0.6)), 3, 0.1, 0.02);
        }).act(d -> {
            Vec3 from = d.mob.getEyePosition();
            LivingEntity e = Moves.first(d, 11, 0.75);
            d.line(ParticleTypes.ITEM_COBWEB, from, e == null ? from.add(d.dir.scale(11)) : e.getEyePosition().subtract(0, 0.4, 0), 0.3);
            if (e == null || !d.hit(e, 1.3)) return;
            d.effect(e, MobEffects.SLOWNESS, 40, 1);
            Undead.pull(d, e);
        });
    }

    /** It hisses, and is gone before the blow comes. Then it comes back, faster. */
    private static Trick feint() {
        return Moves.back("creeper.feint", 5).range(0, 4).rest(160).pose(Pose.SHAKE).when((m, _) -> ((Creeper) m).getSwellDir() <= 0 || m.getRandom().nextBoolean()).at(0, d -> ((Creeper) d.mob).setSwellDir(-1)).act(12, d -> d.effect(d.mob, MobEffects.SPEED, 60, 1));
    }

    /** It leaps and only then lights its fuse, which is as long as always. */
    private static Trick fuse() {
        return new Trick("creeper.leap").level(35).range(4, 10).up(4).time(20, 48).lock(5).rest(300).pose(Pose.SWELL).at(0, d -> ((Creeper) d.mob).setSwellDir(-1)).warn(d -> d.circle(d.at, 3, d.left() + 40)).act(d -> d.leap(d.at.subtract(d.dir.scale(2.2)), 11)).during(3, 48, (d, t) -> {
            Creeper c = (Creeper) d.mob;
            if (d.lands()) d.stop();
            if (!d.done) return;
            if (d.target.distanceTo(c) > 6.5) {
                c.setSwellDir(-1);
                d.sound(SoundEvents.FIRE_EXTINGUISH, 0.4, 1.4);
                d.end();
            } else c.setSwellDir(1);
        });
    }
}
