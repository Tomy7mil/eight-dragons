package olympus.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import olympus.Wrath;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import olympus.item.TomeItem;
import olympus.item.Treasure;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

/** The ritual: the song floats and burns over the altar while the ground opens in front of it, and then somebody comes. */
public class AltarBlockEntity extends BlockEntity {
    public static final int LENGTH = 130;

    private ItemStack tome = ItemStack.EMPTY;
    @Nullable
    private BlockPos place;
    private int time;
    /** ticks, only counted on clients, for the renderer */
    public int age, ritual;

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(Masonry.ALTAR_ENTITY.get(), pos, state);
    }

    public ItemStack tome() {
        return this.tome;
    }

    void begin(Player player, ItemStack stack) {
        if (!this.tome.isEmpty() || !(this.level instanceof ServerLevel level)) return;
        BossKind kind = ((TomeItem) stack.getItem()).kind;
        int price = price(kind);
        BlockPos place = this.placeFor(kind, player.position().vectorTo(Vec3.atCenterOf(this.worldPosition)));
        String wrong = level.getDifficulty() == Difficulty.PEACEFUL ? "peaceful" : place == null ? "room"
                : !level.getEntitiesOfClass(Boss.class, new AABB(this.worldPosition).inflate(64), b -> b.kind == kind).isEmpty() ? "already"
                : !player.isCreative() && player.getInventory().countItem(Treasure.OBOL.get()) < price ? "price" : null;
        if (wrong != null) {
            player.sendOverlayMessage(Component.translatable("message.olympus_wrath.altar." + wrong, kind.title(), price, Mth.ceil(kind.width) + 2, Mth.ceil(kind.height)));
            level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.8F);
            return;
        }
        if (!player.isCreative()) player.getInventory().clearOrCountMatchingItems(s -> s.is(Treasure.OBOL.get()), false, price, player.inventoryMenu.getCraftSlots());
        this.tome = player.isCreative() ? stack.copyWithCount(1) : stack.split(1);
        this.place = place;
        this.time = 0;
        this.sync();
        Vec3 at = Vec3.atBottomCenterOf(place);
        Payloads.fx(level, FxKind.SUMMON, kind.theme, at, kind.width + 3, LENGTH + 10);
        level.playSound(null, this.worldPosition, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 6, 0.6F);
        for (Player p : level.players()) if (p.distanceToSqr(at) < 80 * 80) p.sendOverlayMessage(Component.translatable("message.olympus_wrath.altar.calls", kind.title()));
    }

    /** the coins that a boss asks for */
    public static int price(BossKind kind) {
        return kind.tier == 1 ? 6 : kind.tier == 2 ? 12 : 24;
    }

    /** in front of the altar, on the other side of who reads, or on any other side */
    @Nullable
    private BlockPos placeFor(BossKind kind, Vec3 look) {
        double start = Math.atan2(look.z, look.x);
        for (int far = Mth.ceil(kind.width) + 6; far >= Mth.ceil(kind.width * 0.7) + 2; far--)
            for (int i = 0; i < 8; i++) {
                double a = start + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 4;
                Vec3 at = Wrath.floor(this.level, Vec3.atBottomCenterOf(this.worldPosition).add(Math.cos(a) * far, 0.1, Math.sin(a) * far));
                BlockPos pos = BlockPos.containing(at.x, at.y + 0.01, at.z);
                if (Math.abs(pos.getY() - this.worldPosition.getY()) > 6 || !this.level.getBlockState(pos.below()).isSolid()) continue;
                if (this.level.noCollision(new AABB(Vec3.atBottomCenterOf(pos), Vec3.atBottomCenterOf(pos)).inflate(kind.width / 2 + 0.6, 0, kind.width / 2 + 0.6).expandTowards(0, kind.height, 0).move(0, 0.6, 0))) return pos;
            }
        return null;
    }

    void tick() {
        this.age++;
        if (this.tome.isEmpty()) {
            this.ritual = 0;
            return;
        }
        this.ritual++;
        if (!(this.level instanceof ServerLevel level) || this.place == null) return;
        BossKind kind = ((TomeItem) this.tome.getItem()).kind;
        Vec3 at = Vec3.atBottomCenterOf(this.place), top = Vec3.atCenterOf(this.worldPosition).add(0, 1.1, 0);
        int t = ++this.time;
        if (t % 20 == 10) level.playSound(null, this.place, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 3, 0.6F + t * 0.005F);
        if (t == 40 || t == 70 || t == 95) {
            Payloads.fx(level, FxKind.BEAM, kind.theme, top, at.add(0, 0.4, 0), 0.5F, 0, 22, -1);
            Payloads.fx(level, FxKind.SHOCKWAVE, kind.theme, at, kind.width + 3, 14);
        }
        if (t == LENGTH - 14) Payloads.fx(level, FxKind.PILLAR, kind.theme, at, kind.width * 0.8F, 26);
        if (t < LENGTH) return;
        Payloads.fx(level, FxKind.STRIKE, kind.theme, at, kind.width + 2, 24);
        level.playSound(null, this.place, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 3, 0.6F);
        Boss boss = kind.type.get().create(level, EntitySpawnReason.TRIGGERED);
        if (boss != null) {
            Vec3 look = top.subtract(at);
            boss.snapTo(at.x, at.y, at.z, (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90, 0);
            boss.settle(this.place);
            level.addFreshEntity(boss);
            boss.awaken();
        }
        ItemEntity back = new ItemEntity(level, top.x, top.y - 0.4, top.z, this.tome, 0, 0.2, 0);
        back.setUnlimitedLifetime();
        level.addFreshEntity(back);
        this.tome = ItemStack.EMPTY;
        this.place = null;
        this.sync();
    }

    private void sync() {
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null && !this.tome.isEmpty()) this.level.addFreshEntity(new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, this.tome));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.tome = input.read("tome", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.place = input.read("place", BlockPos.CODEC).orElse(null);
        this.time = input.getIntOr("time", 0);
        this.ritual = this.time;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("tome", ItemStack.OPTIONAL_CODEC, this.tome);
        output.storeNullable("place", BlockPos.CODEC, this.place);
        output.putInt("time", this.time);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
