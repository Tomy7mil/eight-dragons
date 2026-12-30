package olympus.item;

import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.Olympus;
import olympus.block.Masonry;
import olympus.boss.BossKind;
import olympus.mob.Guardian;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/** All that is not a block: books, materials, armour and the gifts of the gods. */
public final class Treasure {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Olympus.ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Olympus.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Olympus.ID);

    /** how angry the sword of Ares is */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FURY = component("fury", Codec.INT, ByteBufCodecs.VAR_INT);
    /** where the thread of Ariadne is tied */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> KNOT = component("knot", GlobalPos.CODEC, GlobalPos.STREAM_CODEC);

    public static final DeferredItem<TomeItem> THEOGONY = ITEMS.registerItem("theogony", p -> new TomeItem(p.stacksTo(1).rarity(Rarity.UNCOMMON), null));
    public static final Map<BossKind, DeferredItem<TomeItem>> TOMES = new EnumMap<>(BossKind.class);

    /** the book about the gods of the North, as the Theogony is about the others */
    public static final DeferredItem<TomeItem> EDDA = ITEMS.registerItem("edda", p -> new TomeItem(p.stacksTo(1).rarity(Rarity.UNCOMMON), null));

    static {
        for (BossKind kind : BossKind.values())
            TOMES.put(kind, ITEMS.registerItem("song_of_" + kind.id(), p -> new TomeItem(p.stacksTo(1).fireResistant().rarity(kind.tier == 1 ? Rarity.UNCOMMON : kind.tier == 2 ? Rarity.RARE : Rarity.EPIC), kind)));
    }

    /** what lies in the ruins and falls from the lesser creatures */
    public static final DeferredItem<Item> OBOL = lored("obol", Rarity.COMMON), FRAGMENT = lored("tablet_fragment", Rarity.UNCOMMON), HORN = lored("satyr_horn", Rarity.COMMON), SHARD = lored("bronze_shard", Rarity.COMMON),
            FEATHER = lored("harpy_feather", Rarity.COMMON), ESSENCE = lored("shade_essence", Rarity.COMMON), EMBER = lored("empusa_ember", Rarity.COMMON), CORE = lored("automaton_core", Rarity.UNCOMMON), SILK = lored("arachne_silk", Rarity.COMMON),
            CELESTIAL_BRONZE = lored("celestial_bronze_ingot", Rarity.UNCOMMON), ICHOR = lored("ichor", Rarity.RARE), OLYMPIAN_GOLD = lored("olympian_gold_ingot", Rarity.RARE),
            RIME = lored("hel_rime", Rarity.COMMON), ARM_RING = lored("silver_arm_ring", Rarity.UNCOMMON);

    public static final DeferredItem<Item> NECTAR = ITEMS.registerItem("nectar", LoredItem::new, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON).component(DataComponents.CONSUMABLE, Consumables.defaultDrink().onConsume(
            new ApplyStatusEffectsConsumeEffect(List.of(new MobEffectInstance(MobEffects.INSTANT_HEALTH, 1, 1), new MobEffectInstance(MobEffects.REGENERATION, 300, 1), new MobEffectInstance(MobEffects.ABSORPTION, 1800, 1), new MobEffectInstance(MobEffects.STRENGTH, 900, 0)))).build()));
    public static final DeferredItem<ThreadItem> THREAD = ITEMS.registerItem("ariadne_thread", p -> new ThreadItem(p.durability(24).rarity(Rarity.RARE)));

    public static final ToolMaterial BRONZE_TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1900, 9, 0, 18, tag("repairs_celestial_bronze")), DIVINE = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2800, 11, 0, 22, tag("repairs_olympian"));
    public static final ArmorMaterial BRONZE_ARMOR = armor("celestial_bronze", 38, 3, 6, 8, 3, 18, 2.5F, 0.05F, "repairs_celestial_bronze"), GOLD_ARMOR = armor("olympian_gold", 52, 4, 7, 9, 4, 25, 4, 0.12F, "repairs_olympian");
    public static final Map<ArmorType, DeferredItem<ArmorItem>> BRONZE_SET = set("celestial_bronze", BRONZE_ARMOR, Rarity.RARE, false), GOLD_SET = set("olympian_gold", GOLD_ARMOR, Rarity.EPIC, true);

    public static final Map<Gift, DeferredItem<? extends Item>> GIFTS = new EnumMap<>(Gift.class);
    private static final List<DeferredItem<SpawnEggItem>> EGGS = new ArrayList<>();

    static {
        for (Gift gift : Gift.values()) GIFTS.put(gift, gift(gift));
        for (Guardian.Kind kind : Guardian.Kind.values()) EGGS.add(ITEMS.registerItem(kind.id() + "_spawn_egg", p -> new SpawnEggItem(p.spawns(kind.type.get()))));
        for (BossKind kind : BossKind.values()) EGGS.add(ITEMS.registerItem(kind.id() + "_spawn_egg", p -> new SpawnEggItem(p.spawns(kind.type.get()).rarity(Rarity.EPIC))));
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.olympus_wrath")).icon(() -> new ItemStack(GIFTS.get(Gift.ZEUS_BOLT).get())).displayItems((_, out) -> {
            out.accept(THEOGONY);
            out.accept(EDDA);
            out.accept(Masonry.ALL.get("altar_of_the_gods"));
            TOMES.values().forEach(out::accept);
            GIFTS.values().forEach(out::accept);
            for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) out.accept(BRONZE_SET.get(type));
            for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) out.accept(GOLD_SET.get(type));
            for (DeferredItem<?> item : List.of(OBOL, FRAGMENT, HORN, SHARD, FEATHER, ESSENCE, EMBER, CORE, SILK, CELESTIAL_BRONZE, ICHOR, OLYMPIAN_GOLD, RIME, ARM_RING, NECTAR, THREAD)) out.accept(item);
            Masonry.ALL.forEach((name, item) -> {
                if (!name.equals("altar_of_the_gods")) out.accept(item);
            });
            EGGS.forEach(out::accept);
        }).withTabsBefore(net.minecraft.resources.Identifier.fromNamespaceAndPath("dragon_dungeons", "dungeons")).build());
    }

    private Treasure() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, Olympus.id(name));
    }

    private static <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> component(String name, Codec<T> codec, StreamCodec<? super io.netty.buffer.ByteBuf, T> stream) {
        return COMPONENTS.register(name, () -> DataComponentType.<T>builder().persistent(codec).networkSynchronized(stream).build());
    }

    private static DeferredItem<Item> lored(String name, Rarity rarity) {
        return ITEMS.registerItem(name, LoredItem::new, p -> p.rarity(rarity));
    }

    private static ArmorMaterial armor(String name, int durability, int boots, int legs, int chest, int helmet, int enchant, float toughness, float heavy, String repairs) {
        return new ArmorMaterial(durability, Map.of(ArmorType.BOOTS, boots, ArmorType.LEGGINGS, legs, ArmorType.CHESTPLATE, chest, ArmorType.HELMET, helmet), enchant, SoundEvents.ARMOR_EQUIP_NETHERITE, toughness, heavy,
                tag(repairs), ResourceKey.create(EquipmentAssets.ROOT_ID, Olympus.id(name)));
    }

    private static Map<ArmorType, DeferredItem<ArmorItem>> set(String name, ArmorMaterial material, Rarity rarity, boolean divine) {
        Map<ArmorType, DeferredItem<ArmorItem>> pieces = new EnumMap<>(ArmorType.class);
        for (ArmorType type : new ArmorType[]{ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS})
            pieces.put(type, ITEMS.registerItem(name + "_" + type.getName(), p -> new ArmorItem(p.rarity(rarity).fireResistant(), material, type, divine)));
        return pieces;
    }

    private static DeferredItem<? extends Item> gift(Gift gift) {
        if (gift.slot != null) return ITEMS.registerItem(gift.id(), p -> new WornItem(p.stacksTo(1).fireResistant().rarity(Rarity.EPIC), gift));
        if (gift.bow()) return ITEMS.registerItem(gift.id(), p -> new HeroBowItem(p.durability(1200).enchantable(18).repairable(tag("repairs_olympian")).fireResistant().rarity(Rarity.EPIC), gift));
        if (gift.shield()) return ITEMS.registerItem(gift.id(), p -> new MirrorItem(p.durability(gift == Gift.AEGIS ? 2400 : 900).enchantable(12).repairable(tag(gift == Gift.AEGIS ? "repairs_olympian" : "repairs_celestial_bronze"))
                .rarity(gift == Gift.AEGIS ? Rarity.EPIC : Rarity.RARE).equippableUnswappable(EquipmentSlot.OFFHAND).component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.1F, gift == Gift.AEGIS ? 0.4F : 0.8F, List.of(new BlocksAttacks.DamageReduction(gift == Gift.AEGIS ? 110 : 90, Optional.empty(), 0, 1)),
                        new BlocksAttacks.ItemDamageFunction(3, 1, 0.6F), Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK))), gift));
        // the numbers of the enum are what the tooltip says: the hand itself adds 1 and 4
        return ITEMS.registerItem(gift.id(), p -> new GiftItem(p.sword(gift.boss.tier == 3 ? DIVINE : BRONZE_TOOLS, gift.damage - 1, gift.speed - 4).fireResistant().rarity(Rarity.EPIC), gift));
    }

    /** the story behind something, in small and slanted letters */
    static void lore(Item item, Consumer<Component> tooltip) {
        tooltip.accept(Component.translatable(item.getDescriptionId() + ".lore").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    static void describe(Gift gift, ItemStack stack, Consumer<Component> tooltip) {
        String key = stack.getItem().getDescriptionId();
        for (int i = 1; net.minecraft.locale.Language.getInstance().has(key + ".power" + i); i++) tooltip.accept(Component.translatable(key + ".power" + i).withStyle(i == 1 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        if (gift == Gift.ARES_SWORD) tooltip.accept(Component.translatable("tooltip.olympus_wrath.fury", stack.getOrDefault(FURY, 0), 12).withStyle(ChatFormatting.RED));
        lore(stack.getItem(), tooltip);
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        COMPONENTS.register(bus);
        TABS.register(bus);
    }
}
