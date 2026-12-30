package dragondungeons.mob;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import org.jspecify.annotations.Nullable;

/** Folds up, and unfolds behind you. A circle on the floor says where, a moment before. */
public class VoidStalker extends Creature {
    @Nullable
    private Vec3 there;

    public VoidStalker(EntityType<? extends VoidStalker> type, Level level) {
        super(type, level, "void_stalker", Theme.VOID, new Voice(SoundEvents.ENDERMAN_AMBIENT, SoundEvents.ENDERMAN_HURT, SoundEvents.ENDERMAN_DEATH, 0.6F), false);
        this.act("attack").reach(2.7).aim(13).at(9, () -> this.cut(3.2, 0.2, 0.7, 0.2, 0)).at(16, () -> this.cut(3.2, 0.2, 0.7, 0.5, 1));
        this.act("blink").range(3.2, 14).rest(80).weight(18).aim(18).at(1, () -> {
            LivingEntity prey = this.getTarget();
            this.there = null;
            if (prey == null) return;
            for (float turn : new float[]{0, 0.7F, -0.7F, 1.4F, -1.4F}) {
                this.there = this.footing(prey.position().subtract(Vec3.directionFromRotation(0, prey.getYRot()).yRot(turn).scale(1.7 + this.getBbWidth() / 2)));
                if (this.there != null) break;
            }
            if (this.there != null) this.warnCircle(this.there, 1.1, 11);
        }).at(10, () -> {
            if (this.there == null) return;
            this.fx(FxKind.IMPACT, this.position().add(0, 1.2, 0), 1, 12);
            this.teleportTo(this.there.x, this.there.y, this.there.z);
            this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 0.6F);
            this.fx(FxKind.IMPACT, this.there.add(0, 1.2, 0), 1.3, 14);
        }).at(22, () -> this.cut(3, 0.1, 1.3, 0.5, 2));
    }
}
