package dragonaether.block;

import com.mojang.serialization.MapCodec;
import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.boss.Figure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.WallSkullBlock;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.jspecify.annotations.Nullable;

/** The skull of one of the dead who keep the fortresses. It is a skull of the game, as that of a wither skeleton: sixteen turns on the floor, on walls, on heads, on note blocks, out of dispensers. */
public final class Skulls {
    public static final SkullBlock.Type KIND = new SkullBlock.Type() {
        @Override
        public String getSerializedName() {
            return "dragon_aether_hoar";
        }
    };

    static {
        SkullBlock.Type.TYPES.put(KIND.getSerializedName(), KIND);
    }

    public static final DeferredBlock<Floor> FLOOR = Content.BLOCKS.registerBlock("hoar_skull", Floor::new, p -> p.instrument(NoteBlockInstrument.WITHER_SKELETON).strength(1).pushReaction(PushReaction.POPPED).noOcclusion());
    public static final DeferredBlock<Wall> WALL = Content.BLOCKS.registerBlock("hoar_wall_skull", Wall::new, p -> p.strength(1).pushReaction(PushReaction.POPPED).noOcclusion().overrideLootTable(FLOOR.get().getLootTable()).overrideDescription(FLOOR.get().getDescriptionId()));
    public static final DeferredItem<Item> ITEM = Content.ITEMS.registerItem("hoar_skull", p -> new SkullItem(p.useBlockDescriptionPrefix()), p -> p.rarity(Rarity.RARE).equippableUnswappable(EquipmentSlot.HEAD).dispensed(ResourceKey.create(Registries.DISPENSE_BEHAVIOR, DragonAether.id("hoar_skull"))));

    private Skulls() {
    }

    /** It says how the Solstice is called: that is where one looks when one has three of them. */
    private static final class SkullItem extends StandingAndWallBlockItem {
        SkullItem(Properties properties) {
            super(FLOOR.get(), WALL.get(), Direction.DOWN, net.minecraft.world.waypoints.Waypoint.addHideAttribute(properties));
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<net.minecraft.network.chat.Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            dragonaether.item.ToldItem.figure(lines);
        }
    }

    public static void init(IEventBus bus) {
        bus.addListener(BlockEntityTypeAddBlocksEvent.class, event -> event.modify(BlockEntityTypes.SKULL, FLOOR.get(), WALL.get()));
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Load.class, Skulls::mend);
    }

    public static boolean is(BlockState state) {
        return state.is(FLOOR.get()) || state.is(WALL.get());
    }

    /** On the floor. The last two of its states are those of version 26, when one block was both: whoever has them is turned into the right one when its land is loaded. */
    public static final class Floor extends SkullBlock {
        static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        static final BooleanProperty HUNG = BooleanProperty.create("wall");

        Floor(Properties properties) {
            super(KIND, properties);
            this.registerDefaultState(this.defaultBlockState().setValue(FACING, Direction.NORTH).setValue(HUNG, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FACING, HUNG);
        }

        static boolean old(BlockState state) {
            return state.getBlock() instanceof Floor && (state.getValue(HUNG) || state.getValue(FACING) != Direction.NORTH);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
            if (level instanceof ServerLevel server) Figure.check(server, pos, by);
        }
    }

    public static final class Wall extends WallSkullBlock {
        Wall(Properties properties) {
            super(KIND, properties);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
            if (level instanceof ServerLevel server) Figure.check(server, pos, by);
        }
    }

    private static void mend(ChunkEvent.Load event) {
        if (event.isNewChunk() || !(event.getChunk() instanceof LevelChunk chunk) || !(event.getLevel() instanceof ServerLevel level)) return;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            if (!sections[i].maybeHas(Floor::old)) continue;
            int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int x = 0; x < 16; x++) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) {
                BlockState was = sections[i].getBlockState(x, y, z);
                if (!Floor.old(was)) continue;
                Direction to = was.getValue(Floor.FACING);
                BlockState now = was.getValue(Floor.HUNG) ? WALL.get().defaultBlockState().setValue(WallSkullBlock.FACING, to) : FLOOR.get().defaultBlockState().setValue(SkullBlock.ROTATION, RotationSegment.convertToSegment(to));
                BlockPos at = new BlockPos(chunk.getPos().getMinBlockX() + x, y0 + y, chunk.getPos().getMinBlockZ() + z);
                // not while the land is still being put together
                level.getServer().schedule(new net.minecraft.server.TickTask(level.getServer().getTickCount() + 1, () -> level.setBlock(at, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)));
            }
        }
    }

    /** Out of a dispenser: the last one of a figure. Whoever stands before it gets it on the head, as with the others: that is the second line of the file of data. */
    public static final class Dispense implements DispenseBehavior {
        private static final Dispense INSTANCE = new Dispense();
        public static final MapCodec<Dispense> CODEC = MapCodec.unit(INSTANCE);

        private Dispense() {
        }

        @Override
        public DispenseResult execute(BlockSource source, ItemStack stack) {
            ServerLevel level = source.level();
            Direction way = source.state().getValue(DispenserBlock.FACING);
            BlockPos at = source.pos().relative(way);
            if (!level.isEmptyBlock(at) || !Figure.waits(level, at)) return DispenseResult.failure();
            level.setBlockAndUpdate(at, FLOOR.get().defaultBlockState().setValue(SkullBlock.ROTATION, RotationSegment.convertToSegment(way)));
            level.gameEvent(null, GameEvent.BLOCK_PLACE, at);
            Figure.check(level, at, null);
            stack.shrink(1);
            return DispenseResult.success(stack);
        }

        @Override
        public MapCodec<Dispense> codec() {
            return CODEC;
        }
    }
}
