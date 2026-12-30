package dragonrealms.build;

import dragonrealms.DragonRealms;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/** Signs, signposts and boards in the registries. */
public final class Ways {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonRealms.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonRealms.ID);

    public static final DeferredBlock<WayBlock.Stand> NOTICE_BOARD = BLOCKS.registerBlock("notice_board", p -> new WayBlock.Stand(p, true), Ways::wood);
    /** the name of the place and who may come in */
    public static final DeferredBlock<WayBlock.Stand> CITY_BOARD = BLOCKS.registerBlock("city_board", p -> new WayBlock.Stand(p, false), Ways::wood);
    public static final DeferredBlock<WayBlock.Post> SIGNPOST = BLOCKS.registerBlock("signpost", WayBlock.Post::new, Ways::wood);
    public static final DeferredBlock<WayBlock.Hanging> TRADE_SIGN = BLOCKS.registerBlock("trade_sign", WayBlock.Hanging::new, Ways::wood);
    public static final DeferredBlock<WayBlock.Hanging> TAVERN_SIGN = BLOCKS.registerBlock("tavern_sign", WayBlock.Hanging::new, p -> wood(p).lightLevel(_ -> 14));
    public static final DeferredBlock<WayBlock.Plate> PLATE = BLOCKS.registerBlock("door_plate", WayBlock.Plate::new, Ways::wood);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WayEntity>> ENTITY = ENTITIES.register("way", () -> new BlockEntityType<>(WayEntity::new, Set.of(NOTICE_BOARD.get(), CITY_BOARD.get(), SIGNPOST.get(), TRADE_SIGN.get(), TAVERN_SIGN.get(), PLATE.get())));

    private Ways() {
    }

    private static BlockBehaviour.Properties wood(BlockBehaviour.Properties p) {
        return p.mapColor(MapColor.WOOD).sound(BlockSoundSets.WOOD).strength(2.5F).noLootTable().noOcclusion().pushReaction(PushReaction.IMMOVEABLE);
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ENTITIES.register(bus);
    }
}
