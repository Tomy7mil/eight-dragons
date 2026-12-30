package dragondeep;

import dragondeep.block.BloomBlock;
import dragondeep.block.CalmBellBlock;
import dragondeep.block.OrganCoreBlock;
import dragondeep.block.OrganCoreBlockEntity;
import dragondeep.block.OrganCrystalBlock;
import dragondeep.block.PlantBlock;
import dragondeep.block.RingingBlock;
import dragondeep.block.ShellBlock;
import dragondeep.block.VineBlock;
import dragondeep.item.HeartItem;
import dragondeep.item.ReturnChimeItem;
import dragondeep.item.ToldItem;
import dragondeep.portal.EchoPortalBlock;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** Blocks, items, sounds and the rest, except the creatures. */
public final class Content {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonDeep.ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonDeep.ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DragonDeep.ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, DragonDeep.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonDeep.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonDeep.ID);

    // ---- sounds
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_HUM = sound("portal.hum"), PORTAL_OPEN = sound("portal.open"), PORTAL_CROSS = sound("portal.cross"), WHISPER = sound("whisper"), CRYSTAL_RING = sound("crystal.ring"), CHIME = sound("chime"),
            HEARD = sound("noise.heard"), HUSH = sound("noise.hush"), CALM_BELL_RING = sound("calm_bell"), LIGHT_OUT = sound("light.out"), STILL_NEAR = sound("still_one.near"), MUSIC = sound("music.echo"), MUSIC_BOSS = sound("music.hondura"), DISC_SOUND = sound("music_disc.echo");
    /** the step of whoever really walks there (tools/deep_art/fear.py); the other sounds of fear need no place in the registry, only the client knows them */
    public static final DeferredHolder<SoundEvent, SoundEvent> HAND = sound("fear.hand");

    // ---- blocks: stone
    public static final DeferredBlock<Block> ECHO_STONE = stone("echo_stone", Block::new, BlockSoundSets.DEEPSLATE, 2.2F), POLISHED_ECHO_STONE = stone("polished_echo_stone", Block::new, BlockSoundSets.POLISHED_DEEPSLATE, 2.6F), ECHO_BRICKS = stone("echo_bricks", Block::new, BlockSoundSets.DEEPSLATE_BRICKS, 2.6F),
            ECHO_TILES = stone("echo_tiles", Block::new, BlockSoundSets.DEEPSLATE_TILES, 2.6F);
    public static final DeferredBlock<StairBlock> ECHO_STAIRS = stone("echo_brick_stairs", p -> new StairBlock(ECHO_BRICKS.get().defaultBlockState(), p), BlockSoundSets.DEEPSLATE_BRICKS, 2.6F), TILE_STAIRS = stone("echo_tile_stairs", p -> new StairBlock(ECHO_TILES.get().defaultBlockState(), p), BlockSoundSets.DEEPSLATE_TILES, 2.6F);
    public static final DeferredBlock<SlabBlock> ECHO_SLAB = stone("echo_brick_slab", SlabBlock::new, BlockSoundSets.DEEPSLATE_BRICKS, 2.6F), TILE_SLAB = stone("echo_tile_slab", SlabBlock::new, BlockSoundSets.DEEPSLATE_TILES, 2.6F);
    public static final DeferredBlock<WallBlock> ECHO_WALL = stone("echo_brick_wall", WallBlock::new, BlockSoundSets.DEEPSLATE_BRICKS, 2.6F);
    public static final DeferredBlock<RotatedPillarBlock> ECHO_PILLAR = stone("echo_pillar", RotatedPillarBlock::new, BlockSoundSets.POLISHED_DEEPSLATE, 2.6F);
    public static final DeferredBlock<Block> CHISELED_ECHO = block("chiseled_echo", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(2.6F, 7).requiresCorrectToolForDrops().sound(BlockSoundSets.POLISHED_DEEPSLATE)),
            VEIN = block("resonant_vein", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(3.4F, 4).requiresCorrectToolForDrops().sound(BlockSoundSets.DEEPSLATE));

    // ---- blocks: ground
    public static final DeferredBlock<Block> ECHO_SOIL = block("echo_soil", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(0.6F).sound(BlockSoundSets.ROOTED_DIRT)), MURMUR_MOSS = block("murmur_moss", Block::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(0.6F).sound(BlockSoundSets.MOSS)),
            TITAN_DUST = block("titan_dust", Block::new, p -> p.mapColor(MapColor.SAND).strength(0.6F).sound(BlockSoundSets.SOUL_SAND)), SINGING_SAND = block("singing_sand", Block::new, p -> p.mapColor(MapColor.COLOR_PINK).strength(0.6F).sound(BlockSoundSets.SUSPICIOUS_SAND));
    public static final DeferredBlock<RotatedPillarBlock> TITAN_BONE = block("titan_bone", RotatedPillarBlock::new, p -> p.mapColor(MapColor.SAND).strength(1.8F, 5).requiresCorrectToolForDrops().sound(BlockSoundSets.BONE_BLOCK));
    public static final DeferredBlock<RingingBlock> CRYSTAL = block("singing_crystal", RingingBlock::new, p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(1.2F).requiresCorrectToolForDrops().noOcclusion().sound(BlockSoundSets.AMETHYST_BLOCK).isValidSpawn((_, _, _, _) -> false)
            .isSuffocating((_, _, _) -> false).isViewBlocking((_, _, _, _) -> false).isRedstoneConductor((_, _, _) -> false));
    public static final DeferredBlock<dragondeep.block.RingingLampBlock> CRYSTAL_LAMP = block("crystal_lamp", dragondeep.block.RingingLampBlock::new, p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(1.2F).requiresCorrectToolForDrops().noOcclusion().sound(BlockSoundSets.AMETHYST_BLOCK).lightLevel(lit(6, 10)));
    public static final DeferredBlock<AmethystClusterBlock> CRYSTAL_CLUSTER = block("crystal_cluster", p -> new AmethystClusterBlock(9, 10, p), p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(1).forceSolidOn().noOcclusion().sound(BlockSoundSets.AMETHYST_CLUSTER).pushReaction(PushReaction.POPPED));

    // ---- blocks: the lamp trees and the vault
    public static final DeferredBlock<RotatedPillarBlock> LAMP_STEM = wood("lamp_stem", RotatedPillarBlock::new);
    public static final DeferredBlock<Block> LAMP_PLANKS = wood("lamp_planks", Block::new);
    public static final DeferredBlock<StairBlock> LAMP_STAIRS = wood("lamp_stairs", p -> new StairBlock(LAMP_PLANKS.get().defaultBlockState(), p));
    public static final DeferredBlock<SlabBlock> LAMP_SLAB = wood("lamp_slab", SlabBlock::new);
    public static final DeferredBlock<FenceBlock> LAMP_FENCE = wood("lamp_fence", FenceBlock::new);
    public static final DeferredBlock<FenceGateBlock> LAMP_GATE = wood("lamp_fence_gate", p -> new FenceGateBlock(WoodType.WARPED, p));
    public static final DeferredBlock<DoorBlock> LAMP_DOOR = block("lamp_door", p -> new DoorBlock(BlockSetType.WARPED, p), p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.4F, 3).sound(BlockSoundSets.NETHER_WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<TrapDoorBlock> LAMP_TRAPDOOR = block("lamp_trapdoor", p -> new TrapDoorBlock(BlockSetType.WARPED, p), p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.4F, 3).sound(BlockSoundSets.NETHER_WOOD).noOcclusion().isValidSpawn((_, _, _, _) -> false));
    public static final DeferredBlock<Block> TEAL_CAP = cap("teal_cap", MapColor.COLOR_BLACK), ROSE_CAP = cap("rose_cap", MapColor.TERRACOTTA_WHITE), AMBER_CAP = cap("amber_cap", MapColor.TERRACOTTA_RED);
    public static final DeferredBlock<RotatedPillarBlock> SKY_ROOT = block("sky_root", RotatedPillarBlock::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(1.6F, 3).sound(BlockSoundSets.MANGROVE_ROOTS));
    public static final DeferredBlock<Block> HUSH_LEAVES = block("hush_leaves", Block::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.2F).sound(BlockSoundSets.CHERRY_LEAVES).noOcclusion().isSuffocating((_, _, _) -> false).isViewBlocking((_, _, _, _) -> false).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<dragondeep.block.LampBlock> STAR = block("star_crystal", dragondeep.block.LampBlock::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1).sound(BlockSoundSets.SCULK).lightLevel(lit(0, 8)));
    public static final DeferredBlock<dragondeep.block.WindowBlock> EMBER_STAR = block("ember_star", dragondeep.block.WindowBlock::new, p -> p.mapColor(MapColor.COLOR_BROWN).strength(1).sound(BlockSoundSets.GLASS).lightLevel(lit(4, 7)));
    public static final DeferredBlock<dragondeep.block.PaleLanternBlock> PALE_LANTERN = block("pale_lantern", dragondeep.block.PaleLanternBlock::new, p -> p.mapColor(MapColor.METAL).strength(3.5F).noOcclusion().sound(BlockSoundSets.LANTERN).lightLevel(lit(7, 13)).pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<dragondeep.block.LighthouseBlock> LIGHTHOUSE = block("lighthouse_lamp", dragondeep.block.LighthouseBlock::new, p -> p.mapColor(MapColor.METAL).strength(2, 8).noOcclusion().sound(BlockSoundSets.GLASS).lightLevel(_ -> 11));
    /** crystal in which somebody stands */
    public static final DeferredBlock<dragondeep.block.FrozenBlock> FROZEN = block("frozen_crystal", dragondeep.block.FrozenBlock::new, p -> p.mapColor(MapColor.COLOR_GRAY).strength(1.4F).requiresCorrectToolForDrops().sound(BlockSoundSets.AMETHYST_BLOCK));
    /** lights that have been blown out: only the eyes of players see them, they never stand in the world itself ({@link dragondeep.noise.Dark}) */
    public static final DeferredBlock<net.minecraft.world.level.block.WallTorchBlock> DEAD_WALL_TORCH = BLOCKS.registerBlock("dead_wall_torch", p -> new net.minecraft.world.level.block.WallTorchBlock(net.minecraft.core.particles.ParticleTypes.SMOKE, p) {
        @Override
        public void animateTick(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos b, net.minecraft.util.RandomSource r) {
        }
    }, p -> p.noCollision().instabreak().noLootTable().sound(BlockSoundSets.WOOD));
    public static final DeferredBlock<net.minecraft.world.level.block.TorchBlock> DEAD_TORCH = BLOCKS.registerBlock("dead_torch", p -> new net.minecraft.world.level.block.TorchBlock(net.minecraft.core.particles.ParticleTypes.SMOKE, p) {
        @Override
        public void animateTick(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.Level l, net.minecraft.core.BlockPos b, net.minecraft.util.RandomSource r) {
        }
    }, p -> p.noCollision().instabreak().noLootTable().sound(BlockSoundSets.WOOD));
    public static final DeferredBlock<net.minecraft.world.level.block.LanternBlock> DEAD_LANTERN = BLOCKS.registerBlock("dead_lantern", net.minecraft.world.level.block.LanternBlock::new, p -> p.strength(3.5F).noLootTable().noOcclusion().sound(BlockSoundSets.LANTERN));
    /** the light in somebody's hand */
    public static final DeferredBlock<dragondeep.block.GlimmerBlock> GLIMMER = BLOCKS.registerBlock("glimmer", dragondeep.block.GlimmerBlock::new, p -> p.replaceable().noCollision().noLootTable().noOcclusion().lightLevel(s -> s.getValue(dragondeep.block.GlimmerBlock.LEVEL)));
    public static final DeferredBlock<VineBlock> LIGHT_VINE = block("light_vine", VineBlock::new, p -> plant(p).lightLevel(s -> s.getValue(VineBlock.TIP) && s.getValue(VineBlock.LIT) ? 7 : 0).sound(BlockSoundSets.HANGING_ROOTS));

    // ---- blocks: silence
    public static final DeferredBlock<Block> FELT = block("hush_felt", Block::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(0.8F).sound(BlockSoundSets.WOOL).ignitedByLava());
    public static final DeferredBlock<CarpetBlock> FELT_CARPET = block("hush_carpet", CarpetBlock::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(0.1F).sound(BlockSoundSets.WOOL).ignitedByLava());
    public static final DeferredBlock<PlantBlock> MURMUR_GRASS = block("murmur_grass", PlantBlock::new, p -> plant(p).replaceable().offsetType(BlockBehaviour.OffsetType.XYZ)), LAMP_SPROUT = block("lamp_sprout", PlantBlock::new, p -> plant(p).sound(BlockSoundSets.FUNGUS).offsetType(BlockBehaviour.OffsetType.XZ)),
            PALE_REED = block("pale_reed", PlantBlock::new, p -> plant(p).offsetType(BlockBehaviour.OffsetType.XZ));
    public static final DeferredBlock<BloomBlock> BLOOM = block("hush_bloom", BloomBlock::new, p -> plant(p).offsetType(BlockBehaviour.OffsetType.XZ).randomTicks());
    public static final DeferredBlock<CalmBellBlock> CALM_BELL = block("calm_bell", CalmBellBlock::new, p -> p.mapColor(MapColor.GOLD).strength(2.5F, 1200).noOcclusion().sound(BlockSoundSets.LANTERN).lightLevel(_ -> 14));
    public static final DeferredBlock<ShellBlock> SHELL = BLOCKS.registerBlock("echo_shell", ShellBlock::new, p -> p.mapColor(MapColor.TERRACOTTA_WHITE).strength(-1, 3600000).noLootTable().noOcclusion().sound(BlockSoundSets.CALCITE).lightLevel(_ -> 6));
    public static final DeferredBlock<EchoPortalBlock> PORTAL = BLOCKS.registerBlock("echo_portal", EchoPortalBlock::new, p -> p.mapColor(MapColor.COLOR_CYAN).strength(-1, 3600000).noCollision().noLootTable().sound(BlockSoundSets.GLASS).lightLevel(_ -> 11).pushReaction(PushReaction.IMMOVEABLE));

    public static final DeferredBlock<OrganCrystalBlock> ORGAN_CRYSTAL = BLOCKS.registerBlock("organ_crystal", OrganCrystalBlock::new, p -> p.mapColor(MapColor.COLOR_MAGENTA).noOcclusion().strength(-1, 3600000).noLootTable().sound(BlockSoundSets.AMETHYST_BLOCK).lightLevel(s -> s.getValue(OrganCrystalBlock.LIT) ? 14 : 3));
    public static final DeferredBlock<OrganCoreBlock> ORGAN_CORE = BLOCKS.registerBlock("organ_core", OrganCoreBlock::new, p -> p.mapColor(MapColor.COLOR_BLUE).strength(-1, 3600000).noLootTable().sound(BlockSoundSets.LODESTONE).lightLevel(_ -> 6));
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonDeep.ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OrganCoreBlockEntity>> ORGAN_ENTITY = ENTITIES.register("organ_core", () -> new BlockEntityType<>(OrganCoreBlockEntity::new, java.util.Set.of(ORGAN_CORE.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dragondeep.block.LighthouseBlockEntity>> LIGHTHOUSE_ENTITY = ENTITIES.register("lighthouse_lamp", () -> new BlockEntityType<>(dragondeep.block.LighthouseBlockEntity::new, java.util.Set.of(LIGHTHOUSE.get())));

    // ---- items
    static {
        // for those who build with everything: they cannot be taken from the world
        ITEMS.registerSimpleBlockItem(SHELL);
        ITEMS.registerSimpleBlockItem(ORGAN_CRYSTAL);
        ITEMS.registerSimpleBlockItem(ORGAN_CORE);
    }

    public static final DeferredItem<HeartItem> HEART = ITEMS.registerItem("warden_heart", HeartItem::new, p -> p.stacksTo(16).rarity(Rarity.EPIC).fireResistant());
    public static final DeferredItem<Item> DISC = ITEMS.registerItem("disc_echo", Item::new, p -> p.stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, DragonDeep.id("echo"))));
    public static final DeferredItem<ReturnChimeItem> RETURN_CHIME = ITEMS.registerItem("return_chime", ReturnChimeItem::new, p -> p.stacksTo(1).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<ToldItem> SHARD = ITEMS.registerItem("resonant_shard", ToldItem::new), SILK = ITEMS.registerItem("hush_silk", ToldItem::new), NOTE = ITEMS.registerItem("pure_note", ToldItem::new, p -> p.rarity(Rarity.RARE)), FORK = ITEMS.registerItem("tuning_fork", ToldItem::new, p -> p.rarity(Rarity.RARE)),
            FRUIT = ITEMS.registerItem("lamp_fruit", ToldItem::new, p -> p.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.8F).alwaysEdible().build()));

    // ---- what is remembered of each player
    /** a piece of the Echo that has been made, or made over, since it is dark ({@link dragondeep.world.Dusk}) */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> DUSK = ATTACHMENTS.register("dusk", () -> AttachmentType.builder(() -> false).serialize(com.mojang.serialization.Codec.BOOL.fieldOf("dark")).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Visitor>> VISITOR = ATTACHMENTS.register("visitor", () -> AttachmentType.builder(() -> Visitor.NONE).serialize(Visitor.CODEC).copyOnDeath().sync(Visitor.STREAM_CODEC).build());

    /** Where the lights are that may go out: the game keeps a list of such places by itself. */
    private static final DeferredRegister<net.minecraft.world.entity.ai.village.poi.PoiType> POINTS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, DragonDeep.ID);
    public static final DeferredHolder<net.minecraft.world.entity.ai.village.poi.PoiType, net.minecraft.world.entity.ai.village.poi.PoiType> LIGHTS = POINTS.register("lights", () -> new net.minecraft.world.entity.ai.village.poi.PoiType(java.util.stream.Stream.<Block>of(STAR.get(), EMBER_STAR.get(), CRYSTAL_LAMP.get(), PALE_LANTERN.get())
            .flatMap(b -> b.getStateDefinition().getPossibleStates().stream()).filter(s -> !s.getValue(dragondeep.block.Shy.STEADY)).collect(java.util.stream.Collectors.toUnmodifiableSet()), 0, 1));

    /** how many pure notes a thing has in it */
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, DragonDeep.ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TUNED = COMPONENTS.registerComponentType("tuned", b -> b.persistent(com.mojang.serialization.Codec.INT).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT));
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, DragonDeep.ID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MOTE = PARTICLES.register("mote", () -> new SimpleParticleType(false)), SHAPE = PARTICLES.register("shape", () -> new SimpleParticleType(false)), EYES = PARTICLES.register("eyes", () -> new SimpleParticleType(true)), TRACK = PARTICLES.register("track", () -> new SimpleParticleType(true));

    static {
        RECIPES.register("tune", () -> dragondeep.item.TuneRecipe.SERIALIZER);
        TABS.register("deep", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonDeep.ID)).icon(() -> HEART.get().getDefaultInstance())
                .displayItems(new com.iafenvoy.iceandfire.registry.TabOrder().shelf("(?!.*_spawn_egg).*").of(DragonDeep.ID)).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_aether", "aether")).build());
    }

    private Content() {
    }

    public static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, id -> SoundEvent.createVariableRangeEvent(id));
    }

    private static <T extends Block> DeferredBlock<T> block(String name, Function<Properties, T> make, UnaryOperator<Properties> how) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, make, how);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    private static <T extends Block> DeferredBlock<T> stone(String name, Function<Properties, T> make, ResourceKey<BlockSoundSet> sound, float hard) {
        return block(name, make, p -> p.mapColor(MapColor.COLOR_BLUE).strength(hard, 7).requiresCorrectToolForDrops().sound(sound));
    }

    private static <T extends Block> DeferredBlock<T> wood(String name, Function<Properties, T> make) {
        return block(name, make, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2, 3).sound(BlockSoundSets.NETHER_WOOD));
    }

    private static DeferredBlock<Block> cap(String name, MapColor colour) {
        return block(name, Block::new, p -> p.mapColor(colour).strength(0.6F).sound(BlockSoundSets.FUNGUS));
    }

    /** light that goes out with the block */
    /** The Echo is dark: what was always there gives little light or none, what somebody has set up or lit there gives what it can. */
    private static java.util.function.ToIntFunction<net.minecraft.world.level.block.state.BlockState> lit(int found, int kept) {
        return s -> !s.getValue(dragondeep.block.Shy.LIT) ? 0 : s.getValue(dragondeep.block.Shy.STEADY) ? kept : found;
    }

    private static Properties plant(Properties p) {
        return p.mapColor(MapColor.COLOR_CYAN).noCollision().instabreak().noOcclusion().sound(BlockSoundSets.NETHER_SPROUTS).pushReaction(PushReaction.POPPED);
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        COMPONENTS.register(bus);
        RECIPES.register(bus);
        SOUNDS.register(bus);
        PARTICLES.register(bus);
        ATTACHMENTS.register(bus);
        TABS.register(bus);
        POINTS.register(bus);
    }
}
