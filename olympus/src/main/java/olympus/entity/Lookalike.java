package olympus.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.storage.TagValueInput;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** Somebody who looks like a player and is nobody. Only the server knows that; for the clients it is the mannequin of the game. What it wears is only seen, and nothing of it is ever dropped or saved. */
public abstract class Lookalike extends Mannequin {
    protected Lookalike(Player face) {
        super(EntityTypes.MANNEQUIN, face.level());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("hide_description", true);
        this.readAdditionalSaveData(TagValueInput.create(ProblemReporter.DISCARDING, face.level().registryAccess(), tag));
        this.setComponent(DataComponents.PROFILE, ResolvableProfile.createResolved(face.getGameProfile()));
        for (EquipmentSlot slot : EquipmentSlot.values()) this.setItemSlot(slot, face.getItemBySlot(slot).copy());
        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.1);
    }

    /** The fields of players are sacred, whoever falls on them. */
    @Override
    public boolean canTrample(ServerLevel level, net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.BlockPos pos, double fallDistance) {
        return false;
    }

    protected final void smoke() {
        Payloads.fx((ServerLevel) this.level(), FxKind.IMPACT, Theme.GUILE, this.position().add(0, 1, 0), 1.2F, 14);
    }

    /** Nothing is left but smoke. */
    protected final void vanish() {
        this.smoke();
        this.discard();
    }

    @Override
    protected void dropEquipment(ServerLevel level) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
