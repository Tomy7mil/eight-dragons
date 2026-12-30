package dragonaether.block;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.effect.Colds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

import java.util.Locale;
import java.util.function.Supplier;

/** Counts its pyramid, and gives. */
public class DaystarBlockEntity extends BlockEntity {
    /** What it can give, from which height of the pyramid on, and the colour of its beam. */
    public enum Gift {
        SHELTER(1, 0x9CD8FF, () -> Colds.RESISTANCE, 0), LIGHT_STEP(1, 0xF4FBFF, () -> MobEffects.SLOW_FALLING, 0), HASTE(2, 0xFFE6A0, () -> MobEffects.HASTE, 1), GUARD(3, 0xC8B4FF, () -> MobEffects.RESISTANCE, 0), DAWN(4, 0xFFB08C, () -> MobEffects.REGENERATION, 0);

        public final int height, colour, amplifier;
        final Supplier<Holder<MobEffect>> effect;

        Gift(int height, int colour, Supplier<Holder<MobEffect>> effect, int amplifier) {
            this.height = height;
            this.colour = colour;
            this.effect = effect;
            this.amplifier = amplifier;
        }

        public Component title() {
            return Component.translatable("daystar." + DragonAether.ID + "." + this.name().toLowerCase(Locale.ROOT));
        }
    }

    private static final int EVERY = 80;
    private int height;
    private Gift gift = Gift.SHELTER;

    public DaystarBlockEntity(BlockPos pos, BlockState state) {
        super(Works.DAYSTAR_ENTITY.get(), pos, state);
    }

    /** 0 when there is no pyramid below it, or no way up for its light */
    public int height() {
        return this.height;
    }

    public Gift gift() {
        return this.gift;
    }

    void choose(Player player) {
        if (this.height == 0) {
            player.sendOverlayMessage(Component.translatable("daystar." + DragonAether.ID + ".no_base"));
            return;
        }
        Gift[] all = Gift.values();
        do this.gift = all[(this.gift.ordinal() + 1) % all.length]; while (this.gift.height > this.height);
        player.sendOverlayMessage(Component.translatable("daystar." + DragonAether.ID + ".gives", this.gift.title()));
        if (this.level != null) this.level.playSound(null, this.worldPosition, Content.DAYSTAR.get(), SoundSource.BLOCKS, 1, 0.9F + this.gift.ordinal() * 0.1F);
        this.send();
    }

    private void send() {
        this.setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    static void tick(Level level, BlockPos pos, BlockState state, DaystarBlockEntity star) {
        if (!(level instanceof ServerLevel server) || Math.floorMod(level.getGameTime() + pos.asLong(), EVERY) != 0) return;
        int before = star.height;
        star.height = measure(server, pos);
        while (star.height > 0 && star.gift.height > star.height) star.gift = Gift.values()[star.gift.ordinal() - 1];
        if (before != star.height) star.send();
        if (star.height == 0) return;
        double far = 12 + star.height * 12;
        AABB box = new AABB(pos).inflate(far).setMaxY(level.getMaxY()).setMinY(pos.getY() - far);
        for (LivingEntity who : server.getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && (e instanceof Player || e instanceof OwnableEntity pet && pet.getOwner() instanceof Player)))
            who.addEffect(new MobEffectInstance(star.gift.effect.get(), EVERY * 3 + 20, star.gift.amplifier, true, true));
    }

    private static int measure(ServerLevel level, BlockPos pos) {
        // it needs a way up for its light; the vault of the Aether, and bedrock, do not count
        if (!DragonAether.here(level)) for (BlockPos p = pos.above(); p.getY() < level.getMaxY(); p = p.above()) {
            BlockState s = level.getBlockState(p);
            if (s.isSolidRender() && !s.is(Blocks.BEDROCK)) return 0;
        }
        for (int layer = 1; layer <= 4; layer++) for (int x = -layer; x <= layer; x++) for (int z = -layer; z <= layer; z++) if (!level.getBlockState(pos.offset(x, -layer, z)).is(BlockTags.BEACON_BASE_BLOCKS)) return layer - 1;
        return 4;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("height", this.height);
        output.putInt("gift", this.gift.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.height = input.getIntOr("height", 0);
        this.gift = Gift.values()[Math.floorMod(input.getIntOr("gift", 0), Gift.values().length)];
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveCustomOnly(registries);
    }
}
