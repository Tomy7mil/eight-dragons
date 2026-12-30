package dragonrealms.faith;

import dragonrealms.DragonRealms;
import dragonrealms.faith.block.Fitting;
import dragonrealms.faith.block.Role;
import dragonrealms.faith.block.ShrineEntity;
import dragonrealms.faith.item.Arm;
import dragonrealms.faith.item.Doll;
import dragonrealms.faith.item.Flask;
import dragonrealms.faith.item.Garment;
import dragonrealms.faith.item.Lored;
import dragonrealms.faith.item.Symbol;
import dragonrealms.faith.item.Tome;
import dragonrealms.faith.mob.Actor;
import dragonrealms.faith.mob.Imp;
import dragonrealms.faith.mob.Knight;
import dragonrealms.faith.mob.Sign;
import dragonrealms.realm.Faith;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/** Everything that the faiths register. */
public final class FaithContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonRealms.ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonRealms.ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonRealms.ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DragonRealms.ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, DragonRealms.ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, DragonRealms.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonRealms.ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Devotion>> DEVOTION = ATTACHMENTS.register("devotion",
            () -> AttachmentType.builder(() -> Devotion.NONE).serialize(Devotion.CODEC).copyOnDeath().sync((holder, to) -> holder == to, Devotion.STREAM_CODEC).build());

    // ---- blessings and curses

    public static final DeferredHolder<MobEffect, Favour> BLESSED = EFFECTS.register("blessed", () -> new Favour("blessed", true, 0xF2D58A).with(Attributes.MAX_HEALTH, 4, Operation.ADD_VALUE).with(Attributes.ARMOR, 3, Operation.ADD_VALUE)),
            FERVOUR = EFFECTS.register("dark_fervour", () -> new Favour("dark_fervour", true, 0xC8202C).with(Attributes.ATTACK_DAMAGE, 0.15, Operation.ADD_MULTIPLIED_BASE).with(Attributes.ATTACK_SPEED, 0.08, Operation.ADD_MULTIPLIED_BASE)),
            FAVOUR = EFFECTS.register("old_favour", () -> new Favour("old_favour", true, 0x8AC88A).with(Attributes.MOVEMENT_SPEED, 0.1, Operation.ADD_MULTIPLIED_BASE).with(Attributes.LUCK, 1, Operation.ADD_VALUE).with(Attributes.ARMOR, 1, Operation.ADD_VALUE)),
            CURSED = EFFECTS.register("cursed", () -> new Favour("cursed", false, 0x6A1420).with(Attributes.MOVEMENT_SPEED, -0.15, Operation.ADD_MULTIPLIED_TOTAL).with(Attributes.ATTACK_DAMAGE, -0.2, Operation.ADD_MULTIPLIED_TOTAL)),
            OUTCAST = EFFECTS.register("outcast", () -> new Favour("outcast", false, 0x5A5660).with(Attributes.LUCK, -2, Operation.ADD_VALUE));

    // ---- blocks

    private static final Map<String, DeferredBlock<Fitting>> FITTINGS = new LinkedHashMap<>();
    /** what stands for each part in every faith; the same block may do for two */
    private static final Map<Faith, Map<String, String>> ROLES = new EnumMap<>(Faith.class);

    static {
        for (Faith faith : Faith.values()) ROLES.put(faith, new LinkedHashMap<>());
        fit(Faith.CATHOLIC, "altar", "holy_altar", Role.ALTAR);
        fit(Faith.CATHOLIC, "font", "holy_font", Role.FONT);
        fit(Faith.CATHOLIC, "confessional", "confessional", Role.CONFESSIONAL);
        fit(Faith.CATHOLIC, "bell", "church_bell", Role.BELL);
        fit(Faith.CATHOLIC, "pentagram", "holy_seal", Role.PENTAGRAM);
        fit(Faith.CATHOLIC, "pulpit", "pulpit", Role.PULPIT);
        fit(Faith.CATHOLIC, "brazier", "holy_brazier", Role.BRAZIER);
        fit(Faith.CATHOLIC, "statue", "angel_statue", Role.STATUE);
        fit(Faith.CATHOLIC, "candelabra", "candelabra", Role.CANDELABRA);
        fit(Faith.CATHOLIC, "crucifix", "crucifix", Role.CRUCIFIX);
        fit(Faith.CATHOLIC, "glass", "stained_glass_cross", Role.GLASS);
        fit(Faith.CATHOLIC, "glass2", "stained_glass_rose", Role.GLASS);
        fit(Faith.CATHOLIC, "glass3", "stained_glass_lily", Role.GLASS);
        fit(Faith.SATANIC, "altar", "black_altar", Role.ALTAR);
        fit(Faith.SATANIC, "font", "ember_font", Role.FONT);
        fit(Faith.SATANIC, "confessional", "pact_stele", Role.CONFESSIONAL);
        fit(Faith.SATANIC, "bell", "black_bell", Role.BELL);
        fit(Faith.SATANIC, "pentagram", "pentagram", Role.PENTAGRAM);
        fit(Faith.SATANIC, "pulpit", "bone_pulpit", Role.PULPIT);
        fit(Faith.SATANIC, "brazier", "black_brazier", Role.BRAZIER);
        fit(Faith.SATANIC, "statue", "demon_statue", Role.STATUE);
        fit(Faith.SATANIC, "candelabra", "black_candelabra", Role.CANDELABRA);
        fit(Faith.SATANIC, "crucifix", "black_star", Role.CRUCIFIX);
        fit(Faith.SATANIC, "glass", "stained_glass_ember", Role.GLASS);
        fit(Faith.SATANIC, "glass2", "stained_glass_eye", Role.GLASS);
        fit(Faith.SATANIC, "glass3", "stained_glass_ember", Role.GLASS);
        fit(Faith.OLD, "altar", "shrine_altar", Role.ALTAR);
        fit(Faith.OLD, "font", "shrine_font", Role.FONT);
        fit(Faith.OLD, "confessional", "shrine_stele", Role.CONFESSIONAL);
        fit(Faith.OLD, "bell", "shrine_chimes", Role.BELL);
        fit(Faith.OLD, "pentagram", "shrine_circle", Role.PENTAGRAM);
        fit(Faith.OLD, "pulpit", "shrine_stele", Role.CONFESSIONAL);
        fit(Faith.OLD, "brazier", "shrine_brazier", Role.BRAZIER);
        fit(Faith.OLD, "statue", "shrine_totem", Role.STATUE);
        fit(Faith.OLD, "candelabra", "shrine_brazier", Role.BRAZIER);
        fit(Faith.OLD, "crucifix", "shrine_totem", Role.STATUE);
        fit(Faith.OLD, "glass", "stained_glass_leaf", Role.GLASS);
    }

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShrineEntity>> SHRINE = BLOCK_ENTITIES.register("shrine",
            () -> new BlockEntityType<>(ShrineEntity::new, FITTINGS.values().stream().map(DeferredBlock::get).filter(f -> f.role == Role.ALTAR || f.role == Role.BELL).collect(Collectors.toSet())));

    // ---- those who fight, and what they throw and draw

    public static final Map<Knight.Order, DeferredHolder<EntityType<?>, EntityType<Knight>>> KNIGHTS = new EnumMap<>(Knight.Order.class);

    static {
        for (Knight.Order order : Knight.Order.values()) KNIGHTS.put(order, ENTITIES.register(order.id(), id -> {
            EntityType.Builder<Knight> builder = EntityType.Builder.<Knight>of((type, level) -> new Knight(type, level, order), MobCategory.MISC).sized(order.width, order.height).eyeHeight(order.height * 0.9F).clientTrackingRange(8).updateInterval(2);
            return (order.faith == Faith.SATANIC ? builder.fireImmune() : builder).build(ResourceKey.create(Registries.ENTITY_TYPE, id));
        }));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<Imp>> IMP = ENTITIES.register("imp",
            id -> EntityType.Builder.<Imp>of(Imp::new, MobCategory.MONSTER).sized(0.6F, 1.2F).clientTrackingRange(8).updateInterval(2).fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Sign>> SIGN = ENTITIES.register("sign",
            id -> EntityType.Builder.<Sign>of(Sign::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave().fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Flask.Shot>> FLASK = ENTITIES.register("holy_water",
            id -> EntityType.Builder.<Flask.Shot>of(Flask.Shot::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).noLootTable().build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    // ---- things

    public static final TagKey<Item> MENDS_HOLY = TagKey.create(Registries.ITEM, DragonRealms.id("repairs_templar")), MENDS_HELL = TagKey.create(Registries.ITEM, DragonRealms.id("repairs_infernal")), MENDS_CLOTH = TagKey.create(Registries.ITEM, DragonRealms.id("repairs_vestments"));
    private static final ToolMaterial HOLY = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1900, 9, 0, 18, MENDS_HOLY), HELL = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1900, 9, 0, 18, MENDS_HELL);

    public static final DeferredItem<Item> CRUSADER_SEAL = ITEMS.registerItem("crusader_seal", Lored::new, p -> p.rarity(Rarity.UNCOMMON)), INFERNAL_SEAL = ITEMS.registerItem("infernal_seal", Lored::new, p -> p.rarity(Rarity.UNCOMMON).fireResistant());
    public static final DeferredItem<Flask> HOLY_WATER = ITEMS.registerItem("holy_water", Flask::new, p -> p.stacksTo(16));
    public static final Map<Faith, DeferredItem<Tome>> BOOKS = new EnumMap<>(Map.of(Faith.CATHOLIC, ITEMS.registerItem("prayer_book", p -> new Tome(p, Faith.CATHOLIC), p -> p.durability(160).rarity(Rarity.UNCOMMON)),
            Faith.SATANIC, ITEMS.registerItem("black_grimoire", p -> new Tome(p, Faith.SATANIC), p -> p.durability(160).rarity(Rarity.UNCOMMON).fireResistant()), Faith.OLD, ITEMS.registerItem("book_of_songs", p -> new Tome(p, Faith.OLD), p -> p.durability(160).rarity(Rarity.UNCOMMON))));
    public static final Map<Faith, DeferredItem<Symbol>> SYMBOLS = new EnumMap<>(Map.of(Faith.CATHOLIC, ITEMS.registerItem("rosary", p -> new Symbol(p, Faith.CATHOLIC), p -> p.stacksTo(1).rarity(Rarity.UNCOMMON)),
            Faith.SATANIC, ITEMS.registerItem("inverted_pendant", p -> new Symbol(p, Faith.SATANIC), p -> p.stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant()), Faith.OLD, ITEMS.registerItem("old_talisman", p -> new Symbol(p, Faith.OLD), p -> p.stacksTo(1).rarity(Rarity.UNCOMMON))));
    public static final DeferredItem<Doll> DOLL = ITEMS.registerItem("cursed_doll", Doll::new, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Map<Arm.Kind, DeferredItem<Arm>> ARMS = new EnumMap<>(Arm.Kind.class);
    public static final Map<Garment.Suit, Map<ArmorType, DeferredItem<Garment>>> GARMENTS = new EnumMap<>(Garment.Suit.class);
    private static final List<DeferredItem<SpawnEggItem>> EGGS = new ArrayList<>();
    /** set by the client: who reads the texts of the items */
    public static Supplier<Player> reader = () -> null;

    static {
        for (Arm.Kind kind : Arm.Kind.values())
            ARMS.put(kind, ITEMS.registerItem(kind.id(), p -> new Arm(p.sword(kind.faith == Faith.CATHOLIC ? HOLY : HELL, kind.damage - 1, kind.speed - 4), kind), p -> kind.faith == Faith.SATANIC ? p.rarity(Rarity.RARE).fireResistant() : p.rarity(Rarity.RARE)));
        for (Garment.Suit suit : Garment.Suit.values()) {
            ArmorMaterial material = new ArmorMaterial(suit.plate ? 36 : 14, Map.of(ArmorType.BOOTS, 3, ArmorType.LEGGINGS, 6, ArmorType.CHESTPLATE, suit.plate ? 8 : 4, ArmorType.HELMET, suit.plate ? 3 : 2), suit.plate ? 16 : 24,
                    suit.plate ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_LEATHER, suit.plate ? 2.5F : 0, suit.plate ? 0.05F : 0, !suit.plate ? MENDS_CLOTH : suit.faith == Faith.CATHOLIC ? MENDS_HOLY : MENDS_HELL, ResourceKey.create(EquipmentAssets.ROOT_ID, DragonRealms.id("suit_" + suit.id())));
            Map<ArmorType, DeferredItem<Garment>> pieces = new EnumMap<>(ArmorType.class);
            for (ArmorType type : suit.plate ? List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS) : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE))
                pieces.put(type, ITEMS.registerItem(suit.id() + "_" + type.getName(), p -> new Garment(p, material, type, suit), p -> p.rarity(suit.plate ? Rarity.RARE : Rarity.UNCOMMON)));
            GARMENTS.put(suit, pieces);
        }
        for (Knight.Order order : Knight.Order.values()) EGGS.add(ITEMS.registerItem(order.id() + "_spawn_egg", p -> new SpawnEggItem(p.spawns(KNIGHTS.get(order).get()))));
        EGGS.add(ITEMS.registerItem("imp_spawn_egg", p -> new SpawnEggItem(p.spawns(IMP.get()))));
        TABS.register("faith", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonRealms.ID + ".faith")).icon(() -> new ItemStack(GARMENTS.get(Garment.Suit.TEMPLAR).get(ArmorType.HELMET).get())).displayItems((_, out) -> {
            ARMS.values().forEach(out::accept);
            dragonrealms.people.GuardArms.all().forEach(out::accept);
            GARMENTS.values().forEach(m -> m.values().forEach(out::accept));
            BOOKS.values().forEach(out::accept);
            SYMBOLS.values().forEach(out::accept);
            for (DeferredItem<?> item : List.of(HOLY_WATER, DOLL, CRUSADER_SEAL, INFERNAL_SEAL)) out.accept(item);
            FITTINGS.values().forEach(out::accept);
            EGGS.forEach(out::accept);
        }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_realms", "bonds")).build());
    }

    private FaithContent() {
    }

    private static void fit(Faith faith, String part, String name, Role role) {
        ROLES.get(faith).put(part, name);
        if (FITTINGS.containsKey(name)) return;
        DeferredBlock<Fitting> block = BLOCKS.registerBlock(name, p -> faith == Faith.OLD && role != Role.GLASS ? new Fitting.Old(p, role) : new Fitting(p, faith, role), p -> stuff(p, faith, role));
        FITTINGS.put(name, block);
        ITEMS.registerSimpleBlockItem(name, block);
    }

    private static BlockBehaviour.Properties stuff(BlockBehaviour.Properties p, Faith faith, Role role) {
        p.noOcclusion().mapColor(faith == Faith.CATHOLIC ? MapColor.QUARTZ : faith == Faith.SATANIC ? MapColor.COLOR_BLACK : MapColor.STONE).lightLevel(_ -> role(role, faith)).isSuffocating((_, _, _) -> false).isViewBlocking((_, _, _, _) -> false).isRedstoneConductor((_, _, _) -> false);
        return switch (role) {
            case GLASS -> p.strength(0.4F).sound(BlockSoundSets.GLASS);
            case PENTAGRAM -> p.strength(0.6F).noCollision().sound(BlockSoundSets.STONE);
            case CONFESSIONAL, PULPIT -> faith == Faith.CATHOLIC ? p.strength(2).sound(BlockSoundSets.WOOD) : p.strength(2.5F, 8).sound(BlockSoundSets.DEEPSLATE_BRICKS);
            case BELL, CANDELABRA, BRAZIER, CRUCIFIX -> p.strength(2.5F, 8).sound(BlockSoundSets.LANTERN);
            default -> p.strength(2.5F, 8).sound(faith == Faith.SATANIC ? BlockSoundSets.DEEPSLATE_BRICKS : BlockSoundSets.STONE);
        };
    }

    private static int role(Role role, Faith faith) {
        return switch (role) {
            case BRAZIER -> faith == Faith.SATANIC ? 11 : 14;
            case CANDELABRA -> 13;
            case PENTAGRAM -> faith == Faith.CATHOLIC ? 0 : 9;
            case GLASS -> 4;
            case ALTAR -> 7;
            case FONT -> faith == Faith.CATHOLIC ? 3 : 8;
            default -> faith == Faith.OLD ? 5 : 0;
        };
    }

    /** The block of a part of a temple; what a faith does not have is a candelabra or a brazier. */
    static Fitting fitting(Faith faith, String part) {
        Map<String, String> own = ROLES.get(faith);
        String name = own.get(part);
        if (name == null) name = part.startsWith("glass") ? own.get("glass") : own.get("candelabra");
        return FITTINGS.get(name).get();
    }

    public static Item symbol(Faith faith) {
        return SYMBOLS.get(faith).get();
    }

    /** What the knights of a faith leave, and what their armour is made with. The old ones have none: theirs is honeycomb, for those who ask without looking. */
    public static Item seal(Faith faith) {
        return faith == Faith.CATHOLIC ? CRUSADER_SEAL.get() : faith == Faith.SATANIC ? INFERNAL_SEAL.get() : net.minecraft.world.item.Items.HONEYCOMB;
    }

    /** Gives an advancement of data/dragon_realms/advancement/faith. */
    static void award(ServerPlayer player, String name) {
        AdvancementHolder advancement = player.level().getServer().getAdvancements().get(DragonRealms.id("faith/" + name));
        if (advancement != null) for (String left : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) player.getAdvancements().award(advancement, left);
    }

    public static void register(IEventBus bus) {
        for (DeferredRegister<?> register : List.of(BLOCKS, ITEMS, BLOCK_ENTITIES, ENTITIES, EFFECTS, ATTACHMENTS, TABS)) register.register(bus);
        ModLoadingContext.get().getActiveContainer().registerConfig(ModConfig.Type.LOCAL, FaithConfig.SPEC, "dragon_realms-faith.toml");
        bus.addListener(EntityAttributeCreationEvent.class, event -> {
            for (Knight.Order order : Knight.Order.values()) event.put(KNIGHTS.get(order).get(), order.attributes().build());
            event.put(IMP.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FLYING_SPEED, 0.55).add(Attributes.FOLLOW_RANGE, 28).build());
        });
    }
}
