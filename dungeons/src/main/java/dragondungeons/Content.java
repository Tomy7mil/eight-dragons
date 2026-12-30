package dragondungeons;

import com.mojang.serialization.Codec;
import dragondungeons.block.CrystalBlock;
import dragondungeons.block.GateBlock;
import dragondungeons.block.RewardBlock;
import dragondungeons.block.SealBlock;
import dragondungeons.block.TrapBlock;
import dragondungeons.block.WaystoneBlock;
import dragondungeons.item.CacheItem;
import dragondungeons.item.RopeItem;
import dragondungeons.item.SeekerItem;
import dragondungeons.item.TipItem;
import dragondungeons.seal.RewardBlockEntity;
import dragondungeons.seal.SealBlockEntity;
import dragondungeons.world.DungeonStructure;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

/** Blocks, items and the rest of what this mod adds, except its creatures. */
public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonDungeons.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonDungeons.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonDungeons.ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DragonDungeons.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonDungeons.ID);

    public static final DeferredBlock<SealBlock> SEAL = BLOCKS.registerBlock("dungeon_seal", SealBlock::new, p -> eternal(p).noOcclusion().lightLevel(_ -> 10).sound(BlockSoundSets.LODESTONE));
    public static final DeferredBlock<GateBlock> BARRIER = BLOCKS.registerBlock("seal_barrier", GateBlock::new, p -> eternal(p).noOcclusion().lightLevel(_ -> 9).sound(BlockSoundSets.GLASS).isValidSpawn((_, _, _, _) -> false).isSuffocating((_, _, _) -> false).isViewBlocking((_, _, _, _) -> false));
    public static final DeferredBlock<WaystoneBlock> WAYSTONE = BLOCKS.registerBlock("dungeon_waystone", WaystoneBlock::new, p -> eternal(p).noOcclusion().lightLevel(_ -> 12).sound(BlockSoundSets.LODESTONE));
    public static final DeferredBlock<RewardBlock> CHEST = BLOCKS.registerBlock("reward_chest", RewardBlock::new, p -> eternal(p).noOcclusion().lightLevel(_ -> 9).sound(BlockSoundSets.VAULT));
    public static final DeferredBlock<TrapBlock> SPIKES = BLOCKS.registerBlock("spike_trap", p -> new TrapBlock(p, false), p -> p.mapColor(MapColor.STONE).strength(2.5F, 8).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE)),
            VENT = BLOCKS.registerBlock("fire_vent", p -> new TrapBlock(p, true), p -> p.mapColor(MapColor.COLOR_BLACK).strength(2.5F, 8).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE_TILES).lightLevel(s -> s.getValue(TrapBlock.STAGE) == 2 ? 14 : 3));
    public static final DeferredBlock<CrystalBlock> CRYSTAL = BLOCKS.registerBlock("dark_crystal", CrystalBlock::new, p -> p.mapColor(MapColor.COLOR_PURPLE).strength(3.5F, 1200).noOcclusion().noLootTable().lightLevel(_ -> 11).sound(BlockSoundSets.AMETHYST_BLOCK));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SealBlockEntity>> SEAL_ENTITY = ENTITIES.register("dungeon_seal", () -> new BlockEntityType<>(SealBlockEntity::new, Set.of(SEAL.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RewardBlockEntity>> CHEST_ENTITY = ENTITIES.register("reward_chest", () -> new BlockEntityType<>(RewardBlockEntity::new, Set.of(CHEST.get())));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SOUGHT = COMPONENTS.registerComponentType("sought", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<TipItem> SHARD = ITEMS.registerItem("dungeon_shard", TipItem::new), KEY = ITEMS.registerItem("dungeon_key", TipItem::new, p -> p.stacksTo(16).rarity(Rarity.RARE));
    public static final DeferredItem<RopeItem> ROPE = ITEMS.registerItem("escape_rope", RopeItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<SeekerItem> SEEKER = ITEMS.registerItem("dungeon_seeker", SeekerItem::new, p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));

    /** from a poor sailor, from a merchant, from a king */
    public static final java.util.List<DeferredItem<dragondungeons.wild.TreasureMapItem>> MAPS = java.util.stream.IntStream.rangeClosed(1, 3)
            .mapToObj(n -> ITEMS.registerItem("treasure_map_" + n, p -> new dragondungeons.wild.TreasureMapItem(p, n), p -> p.stacksTo(16).rarity(n == 3 ? Rarity.EPIC : n == 2 ? Rarity.RARE : Rarity.UNCOMMON))).toList();

    static {
        for (String tier : new String[]{"rare", "epic", "legendary"}) ITEMS.registerItem(tier + "_casket", p -> new CacheItem(p, tier), p -> p.stacksTo(16).rarity(tier.equals("rare") ? Rarity.RARE : Rarity.EPIC));
        ITEMS.registerSimpleBlockItem(SPIKES);
        ITEMS.registerSimpleBlockItem(VENT);
        TABS.register("dungeons", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonDungeons.ID)).icon(() -> KEY.get().getDefaultInstance())
                .displayItems(new com.iafenvoy.iceandfire.registry.TabOrder().shelf("(?!.*_spawn_egg).*").of(DragonDungeons.ID)).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_realms", "faith")).build());
    }

    private Content() {
    }

    private static Properties eternal(Properties p) {
        return p.mapColor(MapColor.GOLD).strength(-1, 3600000).noLootTable();
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        COMPONENTS.register(bus);
        TABS.register(bus);
        DungeonStructure.TYPES.register(bus);
        DungeonStructure.PIECES.register(bus);
    }
}
