package dragonrealms.bond;

import dragonrealms.realm.Realms;
import dragonrealms.roam.Parties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

/** What one has to know before taking a pick to the rock: what belongs to somebody, what would come down or run in, and where to stand for it. */
final class Rock {
    /** how far a hand with a pick reaches, from the eyes to the middle of the block */
    static final double REACH = 4.6;
    /** stones that nobody misses, to shore up with */
    private static final Set<Block> PLAIN = Set.of(Blocks.COBBLESTONE, Blocks.COBBLED_DEEPSLATE, Blocks.STONE, Blocks.DEEPSLATE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.TUFF, Blocks.DIRT, Blocks.NETHERRACK, Blocks.BLACKSTONE, Blocks.BASALT,
            Blocks.END_STONE, Blocks.SANDSTONE, Blocks.RED_SANDSTONE, Blocks.CALCITE);
    /** the same of other worlds, by name */
    private static final Set<String> OTHER = Set.of("aetherrack", "whitestone", "echo_stone", "echo_soil", "smooth_basalt", "red_sandstone", "terracotta", "packed_mud", "mud");
    /** besides these: what nobody carries home from a tunnel */
    private static final Set<String> RUBBISH = Set.of("gravel", "sand", "red_sand", "dripstone_block", "pointed_dripstone", "moss_block", "soul_sand", "soul_soil", "magma_block", "coarse_dirt", "rooted_dirt", "hanging_roots", "glow_lichen", "snowball", "snow_block", "crimson_nylium", "warped_nylium", "anima_sand", "anima_soil", "silvered_whitestone", "singing_sand", "infested_stone", "ice", "packed_ice");
    /** what miners leave behind: it does not make a place a house */
    private static final String[] LITTER = {"torch", "lantern", "ladder", "rail", "scaffolding"};

    private Rock() {
    }

    /** Nothing that a pick has to be raised for. */
    static boolean open(ServerLevel level, BlockPos at, BlockState state) {
        return state.isAir() || state.getFluidState().isEmpty() && state.canBeReplaced() || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.FLOWERS);
    }

    static boolean wet(BlockState state) {
        return !state.getFluidState().isEmpty() && (state.canBeReplaced() || state.is(BlockTags.ICE) || state.is(Blocks.BUBBLE_COLUMN) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS) || state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT));
    }

    static boolean litter(BlockState state) {
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        for (String word : LITTER) if (id.contains(word)) return true;
        return false;
    }

    /** It lights the way of somebody, and is in the way: it is taken along. */
    static boolean torch(BlockState state) {
        return litter(state) && state.getBlock().defaultDestroyTime() == 0;
    }

    /** Part of a house, or of something that people live or work in: around it nobody digs. Loose cobblestone and torches do not count. */
    static boolean house(BlockState state) {
        return state.hasBlockEntity() || Parties.made(state) && !litter(state) && !state.is(Blocks.COBBLESTONE) && !state.is(Blocks.COBBLED_DEEPSLATE) && !state.is(Blocks.MOSSY_COBBLESTONE);
    }

    /** Whether this very block may be broken at all: nobody has put it there, there is nothing in it, and it can be broken. */
    static boolean mine(ServerLevel level, BlockPos at, BlockState state) {
        return state.getDestroySpeed(level, at) >= 0 && !state.hasBlockEntity() && (!Parties.built(level, at, state) || torch(state));
    }

    static boolean ore(BlockState state) {
        return state.is(Tags.BlockItems.ORES.block()) || Minerals.of(state) != null;
    }

    /** Stone to shore something up with. */
    static boolean plain(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && (PLAIN.contains(item.getBlock()) || OTHER.contains(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(item.getBlock()).getPath()));
    }

    static boolean rubbish(ItemStack stack) {
        return plain(stack) || RUBBISH.contains(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) || stack.getItem() instanceof BlockItem item && (item.getBlock().defaultBlockState().is(BlockTags.BASE_STONE_OVERWORLD) || item.getBlock().defaultBlockState().is(BlockTags.BASE_STONE_NETHER) || item.getBlock().defaultBlockState().is(BlockTags.DIRT) || item.getBlock().defaultBlockState().is(BlockTags.TERRACOTTA));
    }

    /** Rock or earth: what one digs into, and not what grows or stands on it. */
    static boolean digs(BlockState state) {
        return stone(state) || state.is(BlockTags.MINEABLE_WITH_SHOVEL);
    }

    /** Stone of any kind, ore too. */
    static boolean stone(BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.isAir();
    }

    /** Rock or earth that one cannot walk through: no tree, and nothing that somebody has made. */
    static boolean ground(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return !state.getCollisionShape(level, at).isEmpty() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !Parties.built(level, at, state);
    }

    /** Land of somebody else, or a ruin. @return what to say about it, or null if it is anybody's */
    @Nullable
    static String whose(ServerLevel level, @Nullable Soul soul, BlockPos at) {
        if (Realms.of(level).at(Vec3.atCenterOf(at)) != null && !Hearths.own(soul, level, at)) return "others";
        for (var e : level.structureManager().getAllStructuresAt(at).entrySet()) {
            var start = level.structureManager().getStructureWithPieceAt(at.getX(), at.getY(), at.getZ(), e.getKey());
            if (start != null && !start.getPieces().isEmpty()) return "ruin";
        }
        return null;
    }

    /** Somebody stands on it, or would fall into the hole. */
    static boolean carries(ServerLevel level, BlockPos at, LivingEntity who) {
        return !level.getEntitiesOfClass(LivingEntity.class, new AABB(at).expandTowards(0, 1.2, 0).deflate(0.05, 0, 0.05), e -> e.isAlive() && (e instanceof Player p ? !p.isSpectator() : e instanceof Companion) && e.getY() > at.getY() + 0.9).isEmpty();
    }

    // ---- shoring up

    /** Which stack of the pack is stone for this. */
    static int filler(Soul soul) {
        for (int i = 0; i < soul.pack.getContainerSize(); i++) if (plain(soul.pack.getItem(i))) return i;
        // in the desert there is only sand: four of them make a stone
        for (int i = 0; i < soul.pack.getContainerSize(); i++) {
            ItemStack stack = soul.pack.getItem(i);
            boolean red = stack.is(net.minecraft.world.item.Items.RED_SAND);
            if (stack.getCount() < 4 || !red && !stack.is(net.minecraft.world.item.Items.SAND)) continue;
            int many = Math.min(8, stack.getCount() / 4);
            stack.shrink(many * 4);
            ItemStack made = new ItemStack(red ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE, many);
            if (!soul.pack.addItem(made).isEmpty()) return -1;
            for (int j = 0; j < soul.pack.getContainerSize(); j++) if (plain(soul.pack.getItem(j))) return j;
        }
        return -1;
    }

    /** Puts a stone of the pack there. @return whether there was one */
    static boolean fill(ServerLevel level, Companion who, BlockPos at) {
        int i = filler(who.bond());
        if (i < 0) return false;
        BlockState stone = ((BlockItem) who.bond().pack.getItem(i).getItem()).getBlock().defaultBlockState();
        who.bond().pack.getItem(i).shrink(1);
        level.setBlock(at, stone, Block.UPDATE_ALL);
        Parties.shore(level, at);
        stone.getSounds(level).placeSound().ifPresent(h -> level.playSound(null, at, h.value(), SoundSource.BLOCKS, 0.9F, 0.8F));
        who.swingForAttack(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    /**
     * Before a block is broken: whatever would run in through the hole is stopped up, and so is what would come down from above.
     *
     * @param room whether a place is going to be dug out as well: gravel in there is not held up
     * @return null if it can be broken now, "" if somebody has just stopped something up, or what it is that there is no stone for
     */
    @Nullable
    static String seal(ServerLevel level, Companion who, BlockPos at, java.util.function.Predicate<BlockPos> room) {
        for (Direction d : Direction.values()) {
            BlockPos side = at.relative(d);
            BlockState state = level.getBlockState(side);
            boolean falls = d == Direction.UP && state.getBlock() instanceof FallingBlock && !room.test(side);
            if (!wet(state) && !falls) continue;
            ItemStack loose = falls ? new ItemStack(state.getBlock()) : ItemStack.EMPTY;
            if (!fill(level, who, side)) return falls ? "sand" : state.getFluidState().is(FluidTags.LAVA) ? "lava" : "water";
            if (falls) who.chores.keep(loose);
            return "";
        }
        return null;
    }

    // ---- where to stand

    /** A place to work from. @param sees whether nothing is in the way from there */
    record Spot(BlockPos at, boolean sees) {
    }

    static Vec3 eyes(ServerLevel level, BlockPos feet, Companion who) {
        return new Vec3(feet.getX() + 0.5, feet.getY() + who.getEyeHeight(), feet.getZ() + 0.5);
    }

    /** The block that the eye meets on the way to another one: that one itself if nothing is before it. */
    static BlockPos first(ServerLevel level, Companion who, Vec3 eye, BlockPos to) {
        Vec3 middle = Vec3.atCenterOf(to);
        var hit = level.clip(new ClipContext(eye, middle, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, who));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? to : hit.getBlockPos();
    }

    /** From which of these places one gets at a block: the first from which it can be seen, or else the first within reach. Never from on top of it. */
    @Nullable
    static Spot spot(ServerLevel level, Companion who, List<BlockPos> floor, BlockPos to) {
        Spot second = null;
        Vec3 middle = Vec3.atCenterOf(to);
        for (BlockPos p : floor) {
            if (p.getX() == to.getX() && p.getZ() == to.getZ() && p.getY() > to.getY() || p.equals(to) || p.above().equals(to)) continue;
            Vec3 eye = eyes(level, p, who);
            if (eye.distanceToSqr(middle) > (REACH - 0.3) * (REACH - 0.3)) continue;
            BlockPos before = first(level, who, eye, to);
            if (before.equals(to)) return new Spot(p, true);
            // nobody digs away what they stand on
            if (second == null && !before.equals(p.below())) second = new Spot(p, false);
        }
        return second;
    }
}
