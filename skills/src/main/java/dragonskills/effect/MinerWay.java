package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import java.util.ArrayList;
import java.util.List;

/** The prospector, who gets more out of the ground, and the caver, who lives in it. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class MinerWay {
    private static final TagKey<Block> CRYSTALS = tag("crystals"), SIFTED = tag("sifted"), SOIL = tag("soil"), TUNNELS = tag("tunnels");
    private static final Item[] GRIT = {Items.IRON_NUGGET, Items.IRON_NUGGET, Items.IRON_NUGGET, Items.GOLD_NUGGET, Items.GOLD_NUGGET, Items.FLINT, Items.FLINT, Items.LAPIS_LAZULI, Items.AMETHYST_SHARD, Items.EMERALD};
    private static final Item[] ROOTS = {Items.BROWN_MUSHROOM, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.CARROT, Items.POTATO, Items.POTATO, Items.BEETROOT, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.HANGING_ROOTS};
    private static boolean tunnelling;

    private MinerWay() {
    }

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, DragonSkills.id(name));
    }

    static boolean dark(ServerPlayer player) {
        return Skill.DARK_DWELLER.has(player) && player.level().getMaxLocalRawBrightness(player.blockPosition()) <= 5;
    }

    /** Durability that a tool keeps below ground. */
    static float kept(Player player, ItemStack stack) {
        return Skill.PICK_CARE.has(player) && stack.has(DataComponents.TOOL) && MinerSkills.underground(player) ? Skill.PICK_CARE.percent(player) : 0;
    }

    @SubscribeEvent
    public static void onSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        BlockState state = event.getState();
        if (Skill.SAPPER.has(player) && state.is(BlockTags.MINEABLE_WITH_SHOVEL)) event.setNewSpeed(event.getNewSpeed() * (1 + Skill.SAPPER.percent(player)));
        if (Skill.HARD_BREAKER.has(player) && state.getDestroySpeed(player.level(), event.getPosition().orElse(player.blockPosition())) >= 20) event.setNewSpeed(event.getNewSpeed() * (1 + Skill.HARD_BREAKER.percent(player)));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player && (event.getPlacedBlock().is(SIFTED) || event.getPlacedBlock().is(SOIL) || event.getPlacedBlock().is(Tags.BlockItems.ORES.block()))) Memory.of(player).place(event.getPos().immutable());
    }

    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || event.isCanceled()) return;
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = event.getState();
        Memory memory = Memory.of(player);
        boolean whole = event.getDrops().stream().anyMatch(d -> d.getItem().is(state.getBlock().asItem())), own = memory.placed(pos);
        if (state.is(Tags.BlockItems.ORES.block())) {
            if (event.getDrops().isEmpty() || whole) return;
            if (Skill.GEOLOGIST.has(player)) event.setDroppedExperience(more(level.getRandom(), event.getDroppedExperience() * (1 + Skill.GEOLOGIST.percent(player))));
            if (own) return;
            if (Skill.MOTHER_LODE.has(player) && memory.every(Skill.MOTHER_LODE, 40)) {
                for (ItemEntity drop : event.getDrops()) drop.getItem().grow(Math.min(drop.getItem().getCount() * 5, drop.getItem().getMaxStackSize() - drop.getItem().getCount()));
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 60, 0.5, 0.5, 0.5, 0.3);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.5F, 0.6F);
            }
            if (Skill.GROWING_VEIN.roll(player)) grow(level, pos, state);
        } else if (state.is(CRYSTALS)) {
            if (!whole) for (ItemEntity drop : event.getDrops()) if (Skill.CRYSTAL_HAND.roll(player)) drop.getItem().grow(drop.getItem().getCount());
        } else if (!own && state.is(SIFTED) && Skill.SIFTER.roll(player)) Block.popResource(level, pos, new ItemStack(GRIT[level.getRandom().nextInt(GRIT.length)]));
        else if (!own && state.is(SOIL) && Skill.FORAGER.roll(player)) Block.popResource(level, pos, new ItemStack(ROOTS[level.getRandom().nextInt(ROOTS.length)]));
    }

    private static int more(RandomSource random, float amount) {
        return (int) amount + (random.nextFloat() < amount % 1 ? 1 : 0);
    }

    /** The vein goes on where there was only stone. */
    private static void grow(ServerLevel level, BlockPos pos, BlockState ore) {
        List<BlockPos> stones = new ArrayList<>();
        for (Direction side : Direction.values()) {
            BlockState next = level.getBlockState(pos.relative(side));
            if (next.is(BlockTags.BASE_STONE_OVERWORLD) || next.is(BlockTags.BASE_STONE_NETHER)) stones.add(pos.relative(side));
        }
        if (stones.isEmpty()) return;
        BlockPos to = stones.get(level.getRandom().nextInt(stones.size()));
        level.setBlockAndUpdate(to, ore);
        level.sendParticles(ParticleTypes.WAX_OFF, to.getX() + 0.5, to.getY() + 0.5, to.getZ() + 0.5, 16, 0.4, 0.4, 0.4, 0.1);
        level.playSound(null, to, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.2F);
    }

    /** Crouching, a tunnel instead of a hole: first above and below, then the sides, then the corners. Only what the world is made of, never what somebody built with it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (tunnelling || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player) || !player.isCrouching() || !Skill.TUNNEL_KING.has(player) || !event.getState().is(TUNNELS) || !player.hasCorrectToolForDrops(event.getState())) return;
        Direction look = Direction.getApproximateNearest(player.getLookAngle()), up = look.getAxis().isVertical() ? player.getDirection() : Direction.UP, side = look.getAxis().isVertical() ? up.getClockWise() : look.getClockWise();
        BlockPos at = event.getPos().immutable();
        List<BlockPos> all = List.of(at.relative(up), at.relative(up, -1), at.relative(side), at.relative(side, -1), at.relative(up).relative(side), at.relative(up).relative(side, -1), at.relative(up, -1).relative(side), at.relative(up, -1).relative(side, -1));
        float hard = event.getState().getDestroySpeed(player.level(), at) * 2 + 1;
        tunnelling = true;
        try {
            for (BlockPos pos : all.subList(0, Math.round(Skill.TUNNEL_KING.value(player)))) {
                BlockState state = player.level().getBlockState(pos);
                if (state.is(TUNNELS) && state.getDestroySpeed(player.level(), pos) <= hard && player.hasCorrectToolForDrops(state) && !player.getMainHandItem().isEmpty()) player.gameMode.destroyBlock(pos);
            }
        } finally {
            tunnelling = false;
        }
    }

    static void tick(ServerLevel level, ServerPlayer player) {
        if (player.tickCount % 20 != 4 || !player.isCrouching() || !Skill.BAT_EARS.has(player) || !MinerSkills.underground(player)) return;
        for (LivingEntity e : Ways.foes(player, player.position(), Skill.BAT_EARS.value(player))) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
    }
}
