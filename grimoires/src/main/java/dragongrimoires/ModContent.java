package dragongrimoires;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dragongrimoires.entity.SpellEntity;
import dragongrimoires.item.CodexUpgradeRecipe;
import dragongrimoires.item.GrimoireItem;
import dragongrimoires.item.GrimoireItem.Stats;
import dragongrimoires.item.RobeItem;
import dragongrimoires.item.ScrollItem;
import dragongrimoires.item.WandItem;
import dragongrimoires.loot.RandomScroll;
import dragongrimoires.loot.ScrollLoot;
import dragongrimoires.spell.Inscription;
import dragongrimoires.spell.Rune;
import dragongrimoires.spell.Spells;
import dragongrimoires.table.SorceryMenu;
import dragongrimoires.table.SorceryTableBlock;
import dragongrimoires.table.SorceryTableBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Everything the mod registers. */
public final class ModContent {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonGrimoires.ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonGrimoires.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonGrimoires.ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(Registries.RECIPE_SERIALIZER, DragonGrimoires.ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, DragonGrimoires.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, DragonGrimoires.ID);
    private static final DeferredRegister<MapCodec<? extends LootItemFunction>> LOOT_FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, DragonGrimoires.ID);
    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DragonGrimoires.ID);
    private static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, DragonGrimoires.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonGrimoires.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonGrimoires.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonGrimoires.ID);

    public static final DeferredHolder<Attribute, Attribute> MAX_MANA = attribute("max_mana", 100, 10000);
    /** mana regenerated per second */
    public static final DeferredHolder<Attribute, Attribute> MANA_REGEN = attribute("mana_regen", 5, 1000);
    /** damage multipliers, 1 = 100% */
    public static final DeferredHolder<Attribute, Attribute> FIRE_POWER = attribute("fire_power", 1, 100);
    public static final DeferredHolder<Attribute, Attribute> ICE_POWER = attribute("ice_power", 1, 100);
    public static final DeferredHolder<Attribute, Attribute> LIGHTNING_POWER = attribute("lightning_power", 1, 100);
    public static final DeferredHolder<Attribute, Attribute> WATER_POWER = attribute("water_power", 1, 100);
    public static final DeferredHolder<Attribute, Attribute> PLANT_POWER = attribute("plant_power", 1, 100);
    public static final DeferredHolder<Attribute, Attribute> EARTH_POWER = attribute("earth_power", 1, 100);
    public static final DeferredHolder<Attribute, Attribute> WIND_POWER = attribute("wind_power", 1, 100);

    public static final DeferredHolder<Attribute, Attribute> ARCANE_POWER = attribute("arcane_power", 1, 100);

    /** what a scroll says */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Inscription>> INSCRIPTION = component("inscription", Inscription.CODEC, Inscription.STREAM_CODEC);
    /** what the owner of a grimoire wrote in it */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Inscription>>> PAGES = component("pages", Inscription.CODEC.listOf(), Inscription.STREAM_CODEC.apply(ByteBufCodecs.list(32)));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<School>>> GEMS = component("gems", School.CODEC.listOf(), School.STREAM_CODEC.apply(ByteBufCodecs.list(8)));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> MANA = ATTACHMENTS.register("mana",
            () -> AttachmentType.builder(() -> 100F).serialize(Codec.FLOAT.fieldOf("mana")).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<String>> SELECTED = ATTACHMENTS.register("selected_spell",
            () -> AttachmentType.builder(() -> "").serialize(Codec.STRING.fieldOf("spell")).copyOnDeath().build());

    public static final DeferredHolder<EntityType<?>, EntityType<SpellEntity>> SPELL_ENTITY = ENTITIES.register("spell",
            key -> EntityType.Builder.<SpellEntity>of(SpellEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).noSave().fireImmune().clientTrackingRange(8).updateInterval(1)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, key)));

    public static final DeferredItem<GrimoireItem> NOVICE_GRIMOIRE = grimoire("novice_grimoire", Rarity.COMMON, new Stats(0, 0, 0, 1, 0), null,
            List.of("ember_lance", "frost_shards", "chain_spark", "tide_blades", "razor_leaves", "boulder_toss", "feather_storm"));
    public static final DeferredItem<GrimoireItem> FIRE_GRIMOIRE = grimoire("fire_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.FIRE,
            List.of("ember_lance", "dragon_breath", "phoenix_rise", "falling_star"));
    public static final DeferredItem<GrimoireItem> ICE_GRIMOIRE = grimoire("ice_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.ICE,
            List.of("frost_shards", "glacier_burst", "frozen_tomb", "blizzard"));
    public static final DeferredItem<GrimoireItem> LIGHTNING_GRIMOIRE = grimoire("lightning_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.LIGHTNING,
            List.of("chain_spark", "storm_step", "tempest_orb", "thunder_judgement"));
    public static final DeferredItem<GrimoireItem> WATER_GRIMOIRE = grimoire("water_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.WATER,
            List.of("tide_blades", "bubble_prison", "tidal_wave", "leviathan"));
    public static final DeferredItem<GrimoireItem> PLANT_GRIMOIRE = grimoire("plant_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.PLANT,
            List.of("razor_leaves", "strangling_vines", "life_bloom", "devourer"));
    public static final DeferredItem<GrimoireItem> EARTH_GRIMOIRE = grimoire("earth_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.EARTH,
            List.of("boulder_toss", "stone_jaws", "crystal_bulwark", "colossus"));
    public static final DeferredItem<GrimoireItem> WIND_GRIMOIRE = grimoire("wind_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.WIND,
            List.of("feather_storm", "skyfall", "zephyr_mantle", "great_roc"));
    public static final DeferredItem<GrimoireItem> ARCANE_GRIMOIRE = grimoire("arcane_grimoire", Rarity.RARE, new Stats(60, 0.15F, 0, 3, 1), School.ARCANE,
            List.of("arcane_bolts", "blink", "healing_light", "spectral_swords"));
    public static final DeferredItem<GrimoireItem> DRACONIC_GRIMOIRE = grimoire("draconic_grimoire", Rarity.EPIC, new Stats(150, 0.25F, 2, 8, 2), null,
            List.of("ember_lance", "dragon_breath", "phoenix_rise", "falling_star", "frost_shards", "glacier_burst", "frozen_tomb", "blizzard", "chain_spark", "storm_step", "tempest_orb", "thunder_judgement",
                    "tide_blades", "bubble_prison", "tidal_wave", "leviathan", "razor_leaves", "strangling_vines", "life_bloom", "devourer", "boulder_toss", "stone_jaws", "crystal_bulwark", "colossus",
                    "feather_storm", "skyfall", "zephyr_mantle", "great_roc"));

    /** blank books, to be filled at the sorcery table, from the cheapest to the one that takes everything to make */
    public static final List<DeferredItem<GrimoireItem>> CODICES = List.of(
            codex("leather_codex", Rarity.COMMON, new Stats(40, 0, 0, 3, 1)), codex("gilded_codex", Rarity.UNCOMMON, new Stats(100, 0, 1, 5, 1)),
            codex("dragonbone_codex", Rarity.RARE, new Stats(180, 0.05F, 2, 7, 2)), codex("dragonsteel_codex", Rarity.RARE, new Stats(280, 0.10F, 3, 9, 3)),
            codex("celestial_codex", Rarity.EPIC, new Stats(420, 0.20F, 5, 12, 4)), codex("eternal_codex", Rarity.EPIC, new Stats(650, 0.35F, 8, 16, 5)));
    public static final DeferredItem<ScrollItem> SPELL_SCROLL = ITEMS.registerItem("spell_scroll", ScrollItem::new, p -> p.stacksTo(16));
    /** what is set in the covers */
    public static final Map<School, DeferredItem<Item>> GEM_ITEMS = new EnumMap<>(School.class);

    static {
        for (School school : School.values()) GEM_ITEMS.put(school, ITEMS.registerSimpleItem(school.id + "_gem"));
        RECIPES.register("codex_upgrade", () -> CodexUpgradeRecipe.TYPE);
    }

    public static final DeferredItem<Item> BLANK_SCROLL = ITEMS.registerSimpleItem("blank_scroll"), ARCANE_INK = ITEMS.registerSimpleItem("arcane_ink");
    public static final DeferredBlock<SorceryTableBlock> SORCERY_TABLE = BLOCKS.registerBlock("sorcery_table", SorceryTableBlock::new,
            p -> p.mapColor(MapColor.COLOR_PURPLE).strength(4, 1200).requiresCorrectToolForDrops().lightLevel(s -> 10).noOcclusion().sound(BlockSoundSets.DEEPSLATE_BRICKS));
    public static final DeferredItem<BlockItem> SORCERY_TABLE_ITEM = ITEMS.registerSimpleBlockItem("sorcery_table", SORCERY_TABLE, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SorceryTableBlockEntity>> SORCERY_TABLE_ENTITY = BLOCK_ENTITIES.register("sorcery_table", () -> new BlockEntityType<>(SorceryTableBlockEntity::new, SORCERY_TABLE.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<SorceryMenu>> SORCERY_MENU = MENUS.register("sorcery_table", () -> new MenuType<>(SorceryMenu::new, FeatureFlags.VANILLA_SET));

    public static final DeferredItem<WandItem> APPRENTICE_WAND = ITEMS.registerItem("apprentice_wand", p -> new WandItem(p.stacksTo(1), null, 0F));
    public static final Map<School, DeferredItem<WandItem>> WANDS = new EnumMap<>(School.class);
    /** "apprentice" or a school id, then the four pieces */
    public static final Map<String, Map<ArmorType, DeferredItem<RobeItem>>> ROBES = new LinkedHashMap<>();

    static {
        for (School school : School.values())
            WANDS.put(school, ITEMS.registerItem(school.id + "_wand", p -> new WandItem(p.stacksTo(1).rarity(Rarity.RARE), school, 0.35F)));
        robes("apprentice", null, 15, 0F, new int[]{1, 2, 3, 1}, 12, Rarity.COMMON);
        for (School school : School.values()) robes(school.id, school, 35, 0.10F, new int[]{3, 6, 7, 3}, 30, Rarity.RARE);
    }

    static {
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonGrimoires.ID))
                .icon(() -> new ItemStack(DRACONIC_GRIMOIRE.get()))
                .displayItems((parameters, output) -> {
                    ITEMS.getEntries().stream().filter(i -> i != SPELL_SCROLL).forEach(i -> output.accept(i.get()));
                    scrolls().forEach(output::accept);
                    for (Rune rune : Rune.values()) Spells.all().stream().filter(s -> s.runes().contains(rune)).findFirst().ifPresent(s -> output.accept(ScrollItem.of(new Inscription(s.id, 1, List.of(rune)))));
                    // the best scroll of the greatest spell of every element
                    for (School school : School.values()) Spells.all().stream().filter(s -> s.school == school).max(java.util.Comparator.comparingInt(s -> s.mana))
                            .ifPresent(s -> output.accept(ScrollItem.of(new Inscription(s.id, 5, s.runes().contains(Rune.TRIPLE) ? List.of(Rune.TRIPLE, Rune.MIGHTY, Rune.VAST) : List.of(Rune.MIGHTY, Rune.VAST)))));
                }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("spartan_weaponry_unofficial", "arrows_bolts")).build());
        LOOT_FUNCTIONS.register("random_scroll", () -> RandomScroll.CODEC);
        LOOT_MODIFIERS.register("add_scrolls", () -> ScrollLoot.CODEC);
    }

    private ModContent() {
    }

    /** what can be set in the cover of a grimoire to strengthen an element */
    public static TagKey<Item> focus(School school) {
        return TagKey.create(Registries.ITEM, DragonGrimoires.id("focus/" + school.id));
    }

    private static DeferredHolder<Attribute, Attribute> attribute(String name, double base, double max) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute("attribute." + DragonGrimoires.ID + "." + name, base, 0, max).setSyncable(true));
    }

    private static DeferredItem<GrimoireItem> grimoire(String name, Rarity rarity, Stats stats, School school, List<String> spells) {
        return ITEMS.registerItem(name, p -> new GrimoireItem(p.stacksTo(1).rarity(rarity), stats, school, spells));
    }

    private static DeferredItem<GrimoireItem> codex(String name, Rarity rarity, Stats stats) {
        return grimoire(name, rarity, stats, null, List.of());
    }

    private static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> component(String name, Codec<T> codec, StreamCodec<? super io.netty.buffer.ByteBuf, T> stream) {
        return COMPONENTS.register(name, () -> DataComponentType.<T>builder().persistent(codec).networkSynchronized(stream).build());
    }

    private static void robes(String name, School school, int mana, float power, int[] defense, int durability, Rarity rarity) {
        ArmorMaterial material = new ArmorMaterial(durability, Map.of(ArmorType.BOOTS, defense[0], ArmorType.LEGGINGS, defense[1], ArmorType.CHESTPLATE, defense[2], ArmorType.HELMET, defense[3]),
                25, SoundEvents.ARMOR_EQUIP_LEATHER, school == null ? 0F : 1.5F, 0F,
                TagKey.create(Registries.ITEM, DragonGrimoires.id("repairs_" + name + "_robes")),
                ResourceKey.create(EquipmentAssets.ROOT_ID, DragonGrimoires.id(name + "_robes")));
        Map<ArmorType, DeferredItem<RobeItem>> pieces = new EnumMap<>(ArmorType.class);
        String[] names = {"hat", "robe", "leggings", "boots"};
        ArmorType[] types = {ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS};
        for (int i = 0; i < 4; i++) {
            ArmorType type = types[i];
            pieces.put(type, ITEMS.registerItem(name + "_" + names[i], p -> new RobeItem(p.rarity(rarity), material, type, school, mana, power)));
        }
        ROBES.put(name, pieces);
    }

    static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        RECIPES.register(bus);
        COMPONENTS.register(bus);
        LOOT_FUNCTIONS.register(bus);
        LOOT_MODIFIERS.register(bus);
        ATTRIBUTES.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        ATTACHMENTS.register(bus);
        bus.addListener((EntityAttributeModificationEvent event) -> ATTRIBUTES.getEntries().forEach(a -> event.add(EntityTypes.PLAYER, a)));
    }

    /** the plain scroll of every spell */
    public static List<ItemStack> scrolls() {
        return Spells.all().stream().sorted(java.util.Comparator.comparing(s -> s.school)).map(s -> ScrollItem.of(Inscription.plain(s.id))).toList();
    }
}
