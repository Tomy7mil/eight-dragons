package dragondungeons.wild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragondungeons.DragonDungeons;
import dragondungeons.mob.Creatures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/** The chests that treasure maps lead to. They are dug in when somebody comes near, and whoever opens one is not alone for long. */
@EventBusSubscriber(modid = DragonDungeons.ID)
public final class Treasures extends SavedData {
    /** @param pos the cross, at any height until it is dug in; then the chest */
    record Hoard(BlockPos pos, int tier, boolean dug) {
        static final Codec<Hoard> CODEC = RecordCodecBuilder.create(i -> i.group(BlockPos.CODEC.fieldOf("pos").forGetter(Hoard::pos), Codec.INT.fieldOf("tier").forGetter(Hoard::tier), Codec.BOOL.fieldOf("dug").forGetter(Hoard::dug)).apply(i, Hoard::new));
    }

    private static final Codec<Treasures> CODEC = Hoard.CODEC.listOf().xmap(Treasures::new, t -> List.copyOf(t.hoards));
    private static final SavedDataType<Treasures> TYPE = new SavedDataType<>(DragonDungeons.id("treasures"), Treasures::new, CODEC, null);

    private final List<Hoard> hoards = new ArrayList<>();

    Treasures() {
    }

    private Treasures(List<Hoard> hoards) {
        this.hoards.addAll(hoards);
    }

    static Treasures of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    void add(BlockPos cross, int tier) {
        this.hoards.add(new Hoard(cross, tier, false));
        this.setDirty();
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 11) return;
        ServerLevel level = player.level();
        Treasures all = of(level);
        for (int i = 0; i < all.hoards.size(); i++) {
            Hoard hoard = all.hoards.get(i);
            double dx = hoard.pos.getX() - player.getX(), dz = hoard.pos.getZ() - player.getZ();
            if (hoard.dug || dx * dx + dz * dz > 56 * 56 || !level.hasChunksAt(hoard.pos.offset(-4, 0, -4), hoard.pos.offset(4, 0, 4))) continue;
            all.hoards.set(i, new Hoard(dig(level, hoard), hoard.tier, true));
            all.setDirty();
        }
    }

    /** The chest three blocks down, a cross over it and what is left of the last one who came looking. */
    private static BlockPos dig(ServerLevel level, Hoard hoard) {
        RandomSource random = level.getRandom();
        BlockPos top = ground(level, hoard.pos);
        BlockPos chest = top.below(3);
        if (chest.getY() <= level.getMinY() + 1) chest = top;
        level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)), Block.UPDATE_ALL);
        if (level.getBlockEntity(chest) instanceof RandomizableContainerBlockEntity box) box.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, DragonDungeons.id("chests/treasure_" + hoard.tier)), random.nextLong());
        for (int d = -2; d <= 2; d++) for (int side = -1; side <= 1; side += 2) {
            BlockPos p = ground(level, top.offset(d, 0, d * side));
            BlockState old = level.getBlockState(p);
            if (Math.abs(p.getY() - top.getY()) <= 2 && natural(old)) level.setBlock(p, (old.is(BlockTags.SAND) ? Blocks.RED_SAND : Blocks.COARSE_DIRT).defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockPos post = ground(level, top.offset(3, 0, 1)).above();
        if (level.getBlockState(post).canBeReplaced() && level.getBlockState(post.above()).canBeReplaced()) {
            level.setBlock(post, Blocks.OAK_FENCE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(post.above(), Blocks.SKELETON_SKULL.defaultBlockState(), Block.UPDATE_ALL);
        }
        return chest;
    }

    private static boolean natural(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA) || state.is(Blocks.GRAVEL) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SNOW_BLOCK);
    }

    private static BlockPos ground(ServerLevel level, BlockPos at) {
        BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at).below();
        for (int i = 0; i < 24 && p.getY() > level.getMinY() && (level.getBlockState(p).is(BlockTags.LOGS) || level.getBlockState(p).canBeReplaced()); i++) p = p.below();
        return p;
    }

    @SubscribeEvent
    public static void onOpen(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().getBlockState(event.getPos()).is(Blocks.CHEST)) found(player, event.getPos());
    }

    @SubscribeEvent
    public static void onBreak(BreakBlockEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player && event.getState().is(Blocks.CHEST)) found(player, event.getPos());
    }

    private static void found(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.level();
        Treasures all = of(level);
        Hoard hoard = all.hoards.stream().filter(h -> h.dug && h.pos.equals(pos)).findFirst().orElse(null);
        if (hoard == null) return;
        all.hoards.remove(hoard);
        all.setDirty();
        Wild.award(player, "treasure");
        player.sendOverlayMessage(Component.translatable("message." + DragonDungeons.ID + ".treasure"));
        level.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE, 3, 0.6F);
        int count = 1 + hoard.tier + level.getRandom().nextInt(2);
        List<EntityType<? extends Mob>> crew = List.of(Creatures.BONE_GUARD.get(), Creatures.GHOUL.get(), Creatures.ROGUE_MAGE.get());
        for (int i = 0; i < count; i++) {
            boolean captain = i == 0 && hoard.tier > 1;
            BlockPos at = null;
            for (int tries = 0; tries < 12 && at == null; tries++) {
                BlockPos p = ground(level, pos.offset(level.getRandom().nextIntBetweenInclusive(-7, 7), 0, level.getRandom().nextIntBetweenInclusive(-7, 7))).above();
                if (p.distSqr(pos) > 9 && level.getBlockState(p).canBeReplaced() && level.getBlockState(p.above()).canBeReplaced() && level.getFluidState(p).isEmpty()) at = p;
            }
            if (at == null) continue;
            BlockPos where = at;
            Mob mob = crew.get(captain ? 0 : i % crew.size()).spawn(level, where, EntitySpawnReason.EVENT);
            if (mob == null) continue;
            Wild.strengthen(mob, captain ? 1.2 + hoard.tier * 0.4 : (hoard.tier - 1) * 0.35, captain ? 0.5 : (hoard.tier - 1) * 0.15);
            if (captain) mob.setCustomName(Component.translatable("entity." + DragonDungeons.ID + ".captain", Component.translatable("map." + DragonDungeons.ID + ".owner." + level.getRandom().nextInt(TreasureMapItem.OWNERS))).withColor(0xFFC24C));
            mob.setTarget(player);
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL, where.getX() + 0.5, where.getY() + 0.5, where.getZ() + 0.5, 14, 0.3, 0.6, 0.3, 0.03);
        }
    }
}
