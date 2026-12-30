package dragondungeons.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import olympus.Theme;
import olympus.net.FxKind;

/** There is nobody inside. The first time that it is beaten it only falls in pieces, and puts itself together again. */
public class LivingArmor extends Creature {
    private static final int LIES = 64;
    private boolean fell, lies, struck;

    public LivingArmor(EntityType<? extends LivingArmor> type, Level level) {
        super(type, level, "living_armor", Theme.THUNDER, new Voice(SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundEvents.IRON_GOLEM_HURT, SoundEvents.IRON_GOLEM_DEATH, 1.2F), false);
        this.act("combo").reach(2.5).aim(36).calm(24).at(8, () -> this.dash(0.35, 0)).at(12, () -> this.cut(2.9, 0, 0.55, 0.2, 0)).at(20, () -> this.dash(0.35, 0)).at(24, () -> this.cut(2.9, 0, 0.55, 0.2, 1))
                .at(35, () -> this.dash(0.45, 0)).at(41, () -> {
                    this.cut(3.1, 0.5, 1.1, 0.9, 2);
                    this.fx(FxKind.IMPACT, this.spot(2.1, 0, 0), 1, 12);
                });
        this.act("thrust").range(3, 7).rest(80).aim(12).at(1, () -> this.warnLane(6, 0.6, 14)).at(14, () -> {
            this.struck = false;
            this.dash(1.5, 0.05);
            this.playSound(SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7F, 1.2F);
        }).during(14, 22, _ -> {
            if (!this.struck) for (LivingEntity e : this.lane(2.4 * this.getScale(), 0.5)) this.struck |= this.hit(e, 1.1, 0.7, 0.15);
        });
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return !(this.lies && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (this.fell || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !(this.level() instanceof ServerLevel)) {
            super.die(source);
            return;
        }
        this.fell = this.lies = true;
        this.setHealth(1);
        this.stopAct();
        this.play("fall");
        this.still(LIES);
        this.playSound(SoundEvents.ANVIL_LAND, 0.8F, 1.3F);
        this.fx(FxKind.IMPACT, this.position().add(0, 0.6, 0), 1.2, 14);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel) || !this.lies || this.isStill()) return;
        if (this.getHealth() <= 1) {
            this.setHealth(this.getMaxHealth() * 0.5F);
            this.play("stand");
            this.still(Math.round(this.rig.move("stand").length));
            this.fx(FxKind.SUMMON, this.position(), 1.4, 26);
            this.playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.6F, 0.6F);
        } else this.lies = false;
    }

    /** Nobody should see hearts over a heap of iron. */
    @Override
    public boolean isInvisibleTo(Player player) {
        return super.isInvisibleTo(player) || "fall".equals(this.playing());
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ARMOR_EQUIP_IRON.value(), 0.5F, 0.7F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("fell", this.fell);
        output.putBoolean("lies", this.lies);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.fell = input.getBooleanOr("fell", false);
        this.lies = input.getBooleanOr("lies", false);
    }
}
