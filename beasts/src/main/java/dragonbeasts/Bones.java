package dragonbeasts;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import olympus.Theme;

/** Skeletons of all kinds. */
final class Bones {
    private Bones() {
    }

    static void load() {
        Kits.add(EntityTypes.SKELETON, new Kit(Theme.GOLD, 4, Moves.heavy("skeleton.heavy", 2.6), away("skeleton.away")));
        Kits.add(EntityTypes.STRAY, new Kit(Theme.FROST, 4, Moves.rain("stray.frost", 2.3, 1.6, ParticleTypes.SNOWFLAKE).act(d -> d.puff(ParticleTypes.SNOWFLAKE, d.at.add(0, 0.4, 0), 50, 0.9, 0.12)).hurt((d, e) -> Undead.cold(d, e, 100)), away("stray.away")));
        Kits.add(EntityTypes.BOGGED, new Kit(Theme.VENOM, 4, Moves.rain("bogged.spores", 2.3, 1.3, ParticleTypes.FALLING_SPORE_BLOSSOM).act(d -> Moves.cloud(d, d.at, 2.2, 70, ParticleTypes.SPORE_BLOSSOM_AIR, new MobEffectInstance(MobEffects.POISON, 60))), away("bogged.away")));
        Kits.add(EntityTypes.PARCHED, new Kit(Theme.EARTH, 4, Moves.fan("parched.fan", 5, 20), away("parched.away")));
        Kits.add(EntityTypes.WITHER_SKELETON, new Kit(Theme.VOID, 8, Moves.sweep("wither_skeleton.reap", 3.4, 58, 1.7).hurt((d, e) -> d.effect(e, MobEffects.WITHER, 80, 0)), Moves.charge("wither_skeleton.rush", 9, 0.6, 0.66, 1.6).level(35).during(0, 14, (d, _) -> d.aura(ParticleTypes.SMOKE, 4, 0.02)).hurt((d, e) -> {
            d.swing();
            d.effect(e, MobEffects.WITHER, 60, 0);
        })));
    }

    /** Back, and one arrow while it is in the air. */
    static Trick away(String name) {
        return Moves.back(name, 4.5).level(35).rest(140).when(Moves::armed).act(6, d -> Moves.shoot(d, Moves.toward(d, d.target.getEyePosition().subtract(0, 0.3, 0), 1.7), 1.7, 3));
    }
}
