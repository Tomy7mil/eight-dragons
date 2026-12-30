package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.List;

/** Behind its mask it takes care of the others: it closes their wounds, calls thornlings, and ties to the floor who comes for it. */
public class RootShaman extends Creature {
    public RootShaman(EntityType<? extends RootShaman> type, Level level) {
        super(type, level, "root_shaman", Theme.VENOM, new Voice(SoundEvents.WITCH_AMBIENT, SoundEvents.WITCH_HURT, SoundEvents.WITCH_DEATH, 0.6F), false);
        this.keep = 8;
        this.act("heal").range(0, 24).rest(120).weight(50).when(() -> !this.wounded().isEmpty()).at(2, () -> {
            this.fx(FxKind.CHARGE, this.gem(), 0.6, 18);
            this.playSound(SoundEvents.EVOKER_PREPARE_WOLOLO, 1, 0.8F);
        }).at(20, () -> {
            for (Creature c : this.wounded()) {
                c.heal(4 + c.getMaxHealth() * 0.2F);
                Payloads.fx(this.world(), FxKind.TETHER, this.theme, this.gem(), Vec3.ZERO, 1, 0, 16, c.getId());
                Payloads.fx(this.world(), FxKind.HEAL, this.theme, c.position(), Vec3.ZERO, 1.2F * c.getBbHeight() / 2, 0, 20, c.getId());
            }
            this.playSound(Noises.MOSS, 1.6F, 0.6F);
        });
        this.act("roots").range(2, 18).rest(100).weight(16).at(12, () -> {
            LivingEntity prey = this.getTarget();
            if (prey != null) Sprout.grow(this, Sprout.Kind.ROOTS, prey.position(), 1, 0);
            this.playSound(Noises.DIRT, 2, 0.5F);
        });
        this.act("call").range(4, 24).rest(320).weight(18).when(() -> this.servants(Thornling.class) < 2).at(20, () -> {
            for (int i = 0; i < 3; i++) {
                Vec3 at = this.footing(this.spot(1.6, (i - 1) * 1.5, 0));
                if (at == null) continue;
                this.fx(FxKind.IMPACT, at, 0.8, 12);
                this.call(Creatures.THORNLING.get(), at);
            }
            this.playSound(Noises.ROOTS, 2, 0.7F);
        });
        this.act("attack").reach(2.2).aim(8).at(10, () -> this.cut(2.5, 0.1, 1, 0.8, 0));
    }

    private Vec3 gem() {
        return this.spot(0.6, -0.45, 2.2);
    }

    private List<Creature> wounded() {
        return this.level().getEntitiesOfClass(Creature.class, this.getBoundingBox().inflate(12), c -> c.isAlive() && c.getHealth() < c.getMaxHealth() * 0.85F && this.hasLineOfSight(c));
    }
}
