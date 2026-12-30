package dragonrealms;

import dragonrealms.realm.SpotBlock;
import dragonrealms.realm.SpotBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.Set;

/** What the parts of the mod share. People, buildings and faith register their own things in classes of their own (see their packages), called from here. */
public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonRealms.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonRealms.ID);

    /** Cannot be seen nor touched: somebody lives, works or stands guard here. */
    public static final DeferredBlock<SpotBlock> SPOT = BLOCKS.registerBlock("spot", SpotBlock::new, p -> p.noCollision().noOcclusion().noLootTable().strength(-1, 3600000).replaceable());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SpotBlockEntity>> SPOT_ENTITY = BLOCK_ENTITIES.register("spot", () -> new BlockEntityType<>(SpotBlockEntity::new, Set.of(SPOT.get())));

    private Content() {
    }

    static void register(IEventBus bus) {
        for (DeferredRegister<?> register : List.of(BLOCKS, BLOCK_ENTITIES)) register.register(bus);
    }
}
