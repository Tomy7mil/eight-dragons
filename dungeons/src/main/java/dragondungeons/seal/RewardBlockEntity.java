package dragondungeons.seal;

import dragondungeons.Content;
import dragondungeons.DragonDungeons;
import dragondungeons.world.Dungeon;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Knows what it holds and who has taken it. */
public class RewardBlockEntity extends BlockEntity {
    private final List<Identifier> tables = new ArrayList<>();
    private final Set<UUID> taken = new HashSet<>();
    /** how far the lid is up, on clients */
    public float lid, lidBefore;
    private int open;

    public RewardBlockEntity(BlockPos pos, BlockState state) {
        super(Content.CHEST_ENTITY.get(), pos, state);
    }

    void fill(SealBlockEntity seal) {
        this.tables.clear();
        this.taken.clear();
        Dungeon dungeon = seal.dungeon();
        this.tables.add(DragonDungeons.id("chests/tier_" + Math.min(6, 1 + seal.strength() / 4)));
        this.tables.add(DragonDungeons.id("chests/" + seal.style().id()));
        if (dungeon.task(seal.floor()) == Dungeon.Task.CHAMPION) this.tables.add(DragonDungeons.id("chests/champion"));
        if (seal.floor() == dungeon.floors - 1) this.tables.add(DragonDungeons.id("chests/conquest"));
        this.setChanged();
    }

    public void open(ServerPlayer player) {
        ServerLevel level = player.level();
        if (!this.taken.add(player.getUUID())) {
            player.sendOverlayMessage(Component.translatable("message.dragon_dungeons.taken"));
            level.playSound(null, this.worldPosition, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.7F, 1);
            return;
        }
        this.setChanged();
        level.blockEvent(this.worldPosition, this.getBlockState().getBlock(), 1, 0);
        level.playSound(null, this.worldPosition, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.4F, 0.8F);
        Vec3 top = Vec3.atCenterOf(this.worldPosition).add(0, 0.5, 0), out = this.getBlockState().getValue(HorizontalDirectionalBlock.FACING).getUnitVec3();
        Payloads.fx(level, FxKind.IMPACT, Theme.GOLD, top, 1.6F, 18);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, top).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
        List<ItemStack> loot = new ArrayList<>();
        for (Identifier table : this.tables) level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, table)).getRandomItems(params, loot::add);
        for (int i = 0; i < loot.size(); i++) {
            double a = (level.getRandom().nextDouble() - 0.5) * 1.6;
            Vec3 way = out.yRot((float) a).scale(0.10 + level.getRandom().nextDouble() * 0.10);
            ItemEntity item = new ItemEntity(level, top.x, top.y, top.z, loot.get(i), way.x, 0.28 + level.getRandom().nextDouble() * 0.1, way.z);
            item.setTarget(player.getUUID());
            item.setPickUpDelay(18);
            item.setUnlimitedLifetime();
            level.addFreshEntity(item);
        }
    }

    @Override
    public boolean triggerEvent(int id, int data) {
        if (id != 1) return super.triggerEvent(id, data);
        this.open = 50;
        return true;
    }

    public void tick() {
        this.lidBefore = this.lid;
        if (this.open > 0) this.open--;
        this.lid = Math.clamp(this.lid + (this.open > 0 ? 0.14F : -0.08F), 0, 1);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.tables.clear();
        this.taken.clear();
        input.read("tables", Identifier.CODEC.listOf()).ifPresent(this.tables::addAll);
        input.read("taken", UUIDUtil.CODEC.listOf()).ifPresent(this.taken::addAll);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("tables", Identifier.CODEC.listOf(), this.tables);
        output.store("taken", UUIDUtil.CODEC.listOf(), List.copyOf(this.taken));
    }
}
