package dragonlegends.fight;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

/** One of the crystals that feed an eclipse. A few blows of anybody break it, and it does not blow up in their face. */
public final class Shard extends Entity {
    private float left = 3;
    @Nullable
    private Entity owner;

    public Shard(EntityType<? extends Shard> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    void of(Entity owner) {
        this.owner = owner;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;
        if (this.owner == null || !this.owner.isAlive() || this.tickCount > 1200) this.discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (this.isRemoved() || source.getEntity() == this.owner || source.getEntity() == null) return false;
        // three blows, or one that is worth it
        this.left -= damage >= 12 ? 1.5F : 1;
        Payloads.fx(level, FxKind.IMPACT, Theme.VOID, this.position().add(0, 1.2, 0), 1.2F, 12);
        level.playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2, this.left > 0 ? 0.7F : 0.5F);
        if (this.left > 0) return true;
        Payloads.fx(level, FxKind.ERUPT, Theme.VOID, this.position(), 2, 20);
        level.playSound(null, this.blockPosition(), SoundEvents.GLASS.breakSound().orElseThrow().value(), SoundSource.HOSTILE, 2, 0.6F);
        this.discard();
        return true;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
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
}
