package dragondeep.mob;

import dragondeep.Content;
import dragondeep.noise.Noise;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.net.FxKind;

/** A bell with legs that still keeps its city. When it strikes itself everything around hears it, and the floor as well. */
public class BellGolem extends DeepCreature {
    public BellGolem(EntityType<? extends BellGolem> type, Level level) {
        super(type, level, "bell_golem", Theme.GOLD, new Voice(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH, 0.6F), false);
        this.act("swing").reach(2.7).aim(10).at(15, () -> this.cut(3.3, -0.1, 1, 1.2, 1));
        this.act("slam").reach(3.4).rest(90).weight(12).aim(14).at(3, () -> this.warnCircle(this.at(), 3.6 * this.getScale(), 19)).at(22, () -> {
            double r = 3.6 * this.getScale();
            Vec3 at = this.at();
            this.fx(FxKind.IMPACT, at, r, 18);
            this.playSound(SoundEvents.ANVIL_LAND, 1, 0.5F);
            for (LivingEntity e : Wrath.near(this, this.level(), at, r, 1.6)) this.hit(e, 1.35, 0.6, 0.5);
        });
        this.act("toll").range(0, 15).rest(200).weight(12).aim(18).at(4, () -> this.warnCircle(this.position(), 2.6 * this.getScale(), 20)).at(24, () -> {
            this.playSound(Content.CALM_BELL_RING.get(), 4, 0.5F);
            this.playSound(SoundEvents.BELL_RESONATE, 2, 0.6F);
            this.ripple(this.position(), 15, 0.62, 0.95);
            // whoever is near it is heard by everybody
            if (dragondeep.DragonDeep.here(this.level())) for (ServerPlayer p : this.world().getPlayers(p -> p.distanceToSqr(this) < 400)) Noise.make(p, this.position(), 24);
        }).at(38, () -> this.ripple(this.position(), 11, 0.5, 0.6));
    }

    private Vec3 at() {
        return Wrath.floor(this.level(), this.position().add(this.forward().scale(1.8 * this.getScale())));
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        super.playStepSound(pos, state);
        this.playSound(SoundEvents.IRON_GOLEM_STEP, 1, 0.5F);
    }

    @Override
    protected float stride() {
        return 9;
    }
}
