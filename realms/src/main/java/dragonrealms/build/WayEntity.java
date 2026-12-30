package dragonrealms.build;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** What is written on a sign, a signpost or a board, and of which place it is. */
public final class WayEntity extends BlockEntity {
    private static final Codec<Mark.Arm> ARM = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("to").forGetter(Mark.Arm::to), Codec.FLOAT.fieldOf("turn").forGetter(Mark.Arm::turn)).apply(i, Mark.Arm::new));

    @Nullable
    private Realm realm;
    private String text = "";
    private List<Mark.Arm> arms = List.of();

    public WayEntity(BlockPos pos, BlockState state) {
        super(Ways.ENTITY.get(), pos, state);
    }

    void write(Realm realm, String text, List<Mark.Arm> arms) {
        this.realm = realm;
        this.text = text;
        this.arms = List.copyOf(arms);
        this.setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
    }

    @Nullable
    public Realm realm() {
        return this.realm;
    }

    /** id of a building, or of the words */
    public String text() {
        return this.text;
    }

    public List<Mark.Arm> arms() {
        return this.arms;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.realm = input.read("realm", Realm.CODEC).orElse(null);
        this.text = input.getStringOr("text", "");
        this.arms = input.read("arms", ARM.listOf()).orElse(List.of());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.realm != null) output.store("realm", Realm.CODEC, this.realm);
        output.putString("text", this.text);
        if (!this.arms.isEmpty()) output.store("arms", ARM.listOf(), this.arms);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
