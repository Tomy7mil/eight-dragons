package dragonvoid.mob;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** A limb of {@link TheVoid} that can be struck. It goes with the bone that one sees, so a blow on a hand is a blow, wherever the hand is. */
public final class VoidPart extends PartEntity<TheVoid> {
    /** @param at from the pivot of the bone, in units of the rig, down is up; @param wide and @param high in blocks */
    record Limb(String bone, float[] at, float wide, float high) {
    }

    Limb limb;
    int bone;
    private EntityDimensions size;

    VoidPart(TheVoid it, Limb limb) {
        super(it);
        this.size = EntityDimensions.scalable(limb.wide, limb.high);
        this.become(limb);
    }

    void become(Limb limb) {
        if (limb == this.limb) return;
        this.limb = limb;
        this.bone = this.getParent().rig.bone(limb.bone);
        this.size = EntityDimensions.scalable(limb.wide, limb.high);
        this.refreshDimensions();
    }

    /** The trunk is a wall; hands and head sweep over people and must not lock them in. */
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return (this.limb.bone.equals("skirt") || this.limb.bone.equals("body") || this.limb.bone.equals("chest")) && this.getParent().solid(other);
    }

    void follow(Vector3f middle) {
        this.xo = this.xOld = this.getX();
        this.yo = this.yOld = this.getY();
        this.zo = this.zOld = this.getZ();
        Vec3 at = this.getParent().position();
        this.setPos(at.x + middle.x, at.y + middle.y - this.limb.high / 2, at.z + middle.z);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public boolean isPickable() {
        return this.getParent().isPickable();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return this.getParent().hurtServer(level, source, amount);
    }

    @Override
    public Entity getGraphRoot() {
        return this.getParent().getGraphRoot();
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
