package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import olympus.Theme;
import olympus.entity.Zone;

/** Under its mask of gold there is a king that wants company: its bandages catch whoever runs away, and the sand swallows whoever stays. */
public class RoyalMummy extends Creature {
    public RoyalMummy(EntityType<? extends RoyalMummy> type, Level level) {
        super(type, level, "royal_mummy", Theme.GOLD, new Voice(SoundEvents.HUSK_AMBIENT, SoundEvents.HUSK_HURT, SoundEvents.HUSK_DEATH, 0.6F), false);
        this.act("attack").reach(2.1).aim(10).at(13, () -> this.cut(2.5, 0.1, 1.1, 0.5, 2));
        Lash.on(this, this.act("wrap").range(2.8, 7.6).rest(100).weight(18), 8, 0.55, 13, 27);
        this.act("sand").range(3, 14).rest(200).weight(8).at(14, () -> {
            LivingEntity prey = this.getTarget();
            if (prey != null) Zone.place(this, Zone.Kind.SAND, Theme.EARTH, prey.position(), 2.4F, 90, this.damage(0.3));
            this.playSound(Noises.SAND, 2, 0.5F);
        });
    }
}
