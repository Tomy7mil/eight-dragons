package dragonheroes.tomb;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonheroes.Content;
import dragonheroes.DragonHeroes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** What somebody had when they died, and in which slot each thing was. */
public class TombBlockEntity extends BlockEntity {
    /** @param place "i" and the slot of the inventory, "c", the kind of Curios slot and its number, or nothing */
    public record Kept(ItemStack stack, String place) {
        static final Codec<Kept> CODEC = RecordCodecBuilder.create(i -> i.group(ItemStack.CODEC.fieldOf("item").forGetter(Kept::stack), Codec.STRING.optionalFieldOf("place", "").forGetter(Kept::place)).apply(i, Kept::new));
    }

    @Nullable
    private UUID owner;
    private String name = "", race = "";
    private int experience;
    private List<Kept> things = new ArrayList<>();

    public TombBlockEntity(BlockPos pos, BlockState state) {
        super(Content.TOMB_ENTITY.get(), pos, state);
    }

    void fill(ServerPlayer owner, String race, List<Kept> things, int experience) {
        this.owner = owner.getUUID();
        this.name = owner.getGameProfile().name();
        this.race = race;
        this.things = new ArrayList<>(things);
        this.experience = experience;
        this.setChanged();
        this.copy();
    }

    /** the same again from the second copy */
    void fill(Graves.Grave grave) {
        this.owner = grave.owner();
        this.name = grave.name();
        this.race = grave.race();
        this.things = new ArrayList<>(grave.things());
        this.experience = grave.experience();
        this.setChanged();
        this.copy();
    }

    /** Writes the second copy. */
    void copy() {
        if (this.owner != null && this.level instanceof ServerLevel server) Graves.of(server).keep(new Graves.Grave(this.worldPosition.immutable(), this.owner, this.name, this.race, this.experience, List.copyOf(this.things)));
    }

    public String name() {
        return this.name;
    }

    /** for the emblem on the stone; may be empty */
    public String race() {
        return this.race;
    }

    boolean belongsTo(Player player) {
        return player.getUUID().equals(this.owner);
    }

    /** Everything goes back to where it was if that place is free, or else wherever there is room. What does not fit waits here. */
    void giveBack(ServerPlayer player) {
        boolean own = this.belongsTo(player);
        List<Kept> left = new ArrayList<>();
        // first those that were worn or had a place, so that others do not take it
        for (boolean placed : new boolean[]{true, false}) for (Kept kept : placed ? this.things : List.copyOf(left)) {
            if (placed) {
                if (!own || !put(player, kept)) left.add(kept);
                continue;
            }
            ItemStack stack = kept.stack.copy();
            player.getInventory().add(stack);
            left.remove(kept);
            if (!stack.isEmpty()) left.add(new Kept(stack, ""));
        }
        int came = this.things.size() - left.size();
        this.things = left;
        if (this.experience > 0) player.giveExperiencePoints(this.experience);
        this.experience = 0;
        this.setChanged();
        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, this.worldPosition, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 2, 1);
        player.level().sendParticles(ParticleTypes.SOUL, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.7, this.worldPosition.getZ() + 0.5, 24, 0.4, 0.4, 0.4, 0.05);
        if (!left.isEmpty()) {
            this.copy();
            player.sendOverlayMessage(Component.translatable("message." + DragonHeroes.ID + ".tomb.full", left.size()).withColor(0xE8B860));
            return;
        }
        player.sendOverlayMessage(Component.translatable("message." + DragonHeroes.ID + ".tomb.back", came).withColor(0xFFE08A));
        Graves.of(player.level()).drop(this.worldPosition);
        player.level().removeBlock(this.worldPosition, false);
        Tombs.forget(player.level(), this.owner, this.worldPosition);
    }

    private static boolean put(ServerPlayer player, Kept kept) {
        String[] place = kept.place.split(" ");
        try {
            if (place[0].equals("i")) {
                int slot = Integer.parseInt(place[1]);
                if (!player.getInventory().getItem(slot).isEmpty()) return false;
                player.getInventory().setItem(slot, kept.stack.copy());
                return true;
            }
            if (place[0].equals("c")) {
                var inventory = CuriosApi.getCuriosInventoryOrNull(player);
                var handler = inventory == null ? null : inventory.getStacksHandler(place[1]).orElse(null);
                int slot = Integer.parseInt(place[2]);
                if (handler == null || slot >= handler.getSlots() || !handler.getStacks().getStackInSlot(slot).isEmpty()) return false;
                handler.getStacks().setStackInSlot(slot, kept.stack.copy());
                return true;
            }
        } catch (RuntimeException e) {
            // a slot that is not there any more: like something without a place
        }
        return false;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.owner = input.read("owner", UUIDUtil.CODEC).orElse(null);
        this.name = input.getStringOr("name", "");
        this.race = input.getStringOr("race", "");
        this.experience = input.getIntOr("experience", 0);
        this.things = new ArrayList<>(input.read("things", Kept.CODEC.listOf()).orElse(List.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.owner != null) output.store("owner", UUIDUtil.CODEC, this.owner);
        output.putString("name", this.name);
        output.putString("race", this.race);
        output.putInt("experience", this.experience);
        output.store("things", Kept.CODEC.listOf(), this.things);
    }

    /** Others only see whose it is. */
    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("name", this.name);
        tag.putString("race", this.race);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
