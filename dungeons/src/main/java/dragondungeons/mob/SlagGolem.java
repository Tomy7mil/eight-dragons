package dragondungeons.mob;

import dragondungeons.DragonDungeons;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;

/** What the forge throws away, on two legs. The floor burns where it strikes. */
public class SlagGolem extends Creature {
    public SlagGolem(EntityType<? extends SlagGolem> type, Level level) {
        super(type, level, "slag_golem", Theme.FIRE, new Voice(SoundEvents.MAGMA_CUBE_SQUISH, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH, 0.55F), false);
        this.act("attack").reach(2.6).aim(10).at(14, () -> this.cut(3.2, 0.2, 1, 0.9, 1).forEach(e -> e.igniteForSeconds(2)));
        this.act("slam").reach(3).rest(110).weight(16).aim(14).at(2, () -> this.warnCircle(this.position().add(this.forward().scale(1.2 * this.getScale())), 3.8 * this.getScale(), 21)).at(23, () -> {
            Vec3 at = this.position().add(this.forward().scale(1.2 * this.getScale()));
            double r = 3.8 * this.getScale();
            this.fx(FxKind.SHOCKWAVE, at, r, 9);
            this.fx(FxKind.IMPACT, at, 2.2 * this.getScale(), 16);
            this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1, 0.7F);
            for (LivingEntity e : Wrath.near(this, this.level(), at, r, 1.4)) if (this.hit(e, 1.1, 0.7, 0.45)) e.igniteForSeconds(3);
            Zone.place(this, Zone.Kind.FLAMES, this.theme, Wrath.floor(this.level(), at), (float) (r * 0.7), 100, this.damage(0.12));
        });
        this.act("hurl").range(4.5, 18).rest(90).aim(20).at(21, () -> {
            LivingEntity prey = this.getTarget();
            Vec3 from = this.spot(1, -0.7, 2.4), to = prey == null ? from.add(this.forward().scale(6)) : prey.position();
            Missile.shoot(this, Missile.Kind.ROCK, this.theme, from, lob(from, to, 0.045, 0.6), this.damage(0.9)).skin(DragonDungeons.ID + ":slag").blast(1.8, this.damage(0.6))
                    .onLand(at -> Zone.place(this, Zone.Kind.FLAMES, this.theme, Wrath.floor(this.level(), at), 1.7F, 80, this.damage(0.12)));
            this.playSound(SoundEvents.LAVA_POP, 2, 0.5F);
        });
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1, 0.6F);
    }
}
