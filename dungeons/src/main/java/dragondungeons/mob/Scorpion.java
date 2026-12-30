package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import olympus.Theme;
import olympus.net.FxKind;

/** Its claws hold the prey in front of it, and then the sting comes over its head. */
public class Scorpion extends Creature {
    public Scorpion(EntityType<? extends Scorpion> type, Level level) {
        super(type, level, "scorpion", Theme.EARTH, new Voice(SoundEvents.SPIDER_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH, 0.6F), false);
        this.act("attack").reach(2.2).aim(12).at(8, () -> this.pinch(0)).at(14, () -> this.pinch(1));
        this.act("sting").reach(3.6).rest(60).weight(14).aim(12).at(1, () -> this.warnLane(4.4 * this.getScale(), 0.55, 15)).at(16, () -> {
            for (LivingEntity e : this.lane(4.6 * this.getScale(), 0.55)) if (this.hit(e, 1.3, 0.3, 0.1)) e.addEffect(new MobEffectInstance(MobEffects.POISON, 110, 1), this);
            this.fx(FxKind.IMPACT, this.spot(3.2, 0, 0.2), 1, 12);
            this.playSound(SoundEvents.TRIDENT_HIT_GROUND, 1, 0.7F);
        });
    }

    private void pinch(int way) {
        this.playSound(SoundEvents.SHEARS_SNIP, 1.4F, 0.5F);
        for (LivingEntity e : this.cut(2.6, 0.2, 0.65, 0, way)) e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 25, 2), this);
    }
}
