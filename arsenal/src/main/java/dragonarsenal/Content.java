package dragonarsenal;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.registry.TabOrder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class Content {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonArsenal.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DragonArsenal.ID);
    public static final List<ArmorType> PIECES = List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS);

    public static final Map<Suit, Map<ArmorType, DeferredItem<? extends Item>>> CLOTHES = new IdentityHashMap<>();
    public static final Map<Guard, DeferredItem<GuardItem>> GUARDS = new IdentityHashMap<>();
    /** What the light clothes have where the body bends: dried, with scales, or with the breath of a dragon in it. */
    public static final List<DeferredItem<Item>> LEATHERS = new ArrayList<>();

    static {
        LEATHERS.add(ITEMS.registerSimpleItem("dried_leather"));
        LEATHERS.add(ITEMS.registerSimpleItem("feathered_leather"));
        for (String kind : List.of("scaled", "breath", "feathered_scaled", "feathered_breath"))
            for (DragonElement element : DragonElement.values())
                LEATHERS.add(ITEMS.registerItem(element.id() + "_" + kind + "_leather", p -> new Item(kind.endsWith("breath") ? p.fireResistant().rarity(Rarity.UNCOMMON) : p)));
        for (Suit suit : Suit.ALL) {
            int[] a = suit.armor();
            ArmorMaterial material = new ArmorMaterial(suit.durability(), Map.of(ArmorType.BOOTS, a[0], ArmorType.LEGGINGS, a[1], ArmorType.CHESTPLATE, a[2], ArmorType.HELMET, a[3]), suit.enchanting(),
                    sound(suit), suit.toughness(), suit.knockback(), repairs(suit.id()), ResourceKey.create(EquipmentAssets.ROOT_ID, DragonArsenal.id(suit.look())));
            Map<ArmorType, DeferredItem<? extends Item>> pieces = new EnumMap<>(ArmorType.class);
            for (ArmorType type : PIECES)
                pieces.put(type, ITEMS.registerItem(suit.id() + "_" + type.getName(), p -> {
                    Item.Properties how = (suit.fireproof() ? p.fireResistant() : p).rarity(rarity(Math.max(0, suit.tier() - 2)));
                    return switch (suit.line()) {
                        case LIGHT -> new LightItem(how, material, suit, type);
                        case ARCHER -> new ArcherItem(how, material, suit, type);
                        case MAGE -> new MageItem(how, material, suit, type);
                    };
                }));
            CLOTHES.put(suit, pieces);
        }
        for (Guard guard : Guard.ALL)
            GUARDS.put(guard, ITEMS.registerItem(guard.id(), p -> new GuardItem((guard.grade().fireproof() || guard.grade() == Guard.Grade.DRAGONSTEEL ? p.fireResistant() : p).durability(guard.durability()).enchantable(guard.grade().spirit())
                    .repairable(repairs(guard.id())).rarity(rarity(guard.grade() == Guard.Grade.DRAGONSTEEL ? 3 : guard.grade() == Guard.Grade.SCALE ? 2 : 0)).equippableUnswappable(EquipmentSlot.OFFHAND).component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
                    .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> GuardItem.blocks(guard, context)), guard)));

        TabOrder order = new TabOrder().shelf("dried_leather").elements("[a-z]*_scaled_leather").elements("[a-z]*_breath_leather").shelf("feathered_leather").elements(".*_feathered_scaled_leather").elements(".*_feathered_breath_leather")
                .shelf("leather_light_.*").shelf("copper_light_.*").shelf("scout_.*").shelf("gold_light_.*").shelf("shade_.*").shelf("netherite_light_.*").shelf("aetherite_light_.*").elements("[a-z]*_hide_.*").elements("[a-z]*_mail_.*")
                .shelf("leather_archer_.*").shelf("copper_archer_.*").shelf("iron_archer_.*").shelf("gold_archer_.*").shelf("diamond_archer_.*").shelf("netherite_archer_.*").shelf("aetherite_archer_.*").elements(".*_archer_hide_.*").elements(".*_archer_mail_.*")
                .shelf("(copper|iron|gold|diamond|netherite|aetherite)_tower").shelf("(copper|iron|gold|diamond|netherite|aetherite)_buckler").shelf("(apprentice|copper|iron|gold|diamond|netherite|aetherite)_ward")
                .elements(".*_scale_tower").elements(".*_scale_buckler").elements(".*_scale_ward").elements(".*_dragonsteel_tower").elements(".*_dragonsteel_buckler").elements(".*_dragonsteel_ward");
        List<DeferredItem<? extends Item>> mine = new ArrayList<>(LEATHERS);
        for (Suit suit : Suit.ALL) if (suit.line() != Suit.Line.MAGE) for (ArmorType type : PIECES) mine.add(CLOTHES.get(suit).get(type));
        for (Guard guard : Guard.ALL) mine.add(GUARDS.get(guard));
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + DragonArsenal.ID)).icon(() -> new ItemStack(CLOTHES.get(Suit.of("shade")).get(ArmorType.HELMET).get()))
                .displayItems(order.of(mine)).withTabsBefore(Identifier.fromNamespaceAndPath("iceandfire", "armors")).withTabsAfter(Identifier.fromNamespaceAndPath("spartanfire", "spartanfire")).build());
    }

    private Content() {
    }

    private static TagKey<Item> repairs(String id) {
        return TagKey.create(Registries.ITEM, DragonArsenal.id("repairs/" + id));
    }

    private static Holder<SoundEvent> sound(Suit suit) {
        if (suit.line() == Suit.Line.MAGE || suit.material() == null) return suit.steel() && suit.line() != Suit.Line.MAGE ? SoundEvents.ARMOR_EQUIP_CHAIN : SoundEvents.ARMOR_EQUIP_LEATHER;
        return switch (suit.material()) {
            case "copper" -> SoundEvents.ARMOR_EQUIP_COPPER;
            case "iron" -> SoundEvents.ARMOR_EQUIP_IRON;
            case "gold" -> SoundEvents.ARMOR_EQUIP_GOLD;
            case "diamond" -> SoundEvents.ARMOR_EQUIP_DIAMOND;
            case "netherite", "aetherite" -> SoundEvents.ARMOR_EQUIP_NETHERITE;
            default -> SoundEvents.ARMOR_EQUIP_LEATHER;
        };
    }

    private static Rarity rarity(int step) {
        return switch (step) {
            case 0 -> Rarity.COMMON;
            case 1 -> Rarity.UNCOMMON;
            case 2 -> Rarity.RARE;
            default -> Rarity.EPIC;
        };
    }

    static void register(IEventBus bus) {
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener(BuildCreativeModeTabContentsEvent.class, Content::robes);
    }

    /** The robes stand with those of the grimoires, each after the step before. */
    private static void robes(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().identifier().equals(Identifier.fromNamespaceAndPath("dragon_grimoires", "main"))) return;
        after(event, dragongrimoires.ModContent.ROBES.get("apprentice").get(ArmorType.BOOTS).toStack(), List.of(Suit.SORCERER));
        after(event, dragongrimoires.ModContent.ROBES.get("arcane").get(ArmorType.BOOTS).toStack(), Suit.ALL.stream().filter(s -> s.line() == Suit.Line.MAGE && s.steel()).toList());
    }

    private static void after(BuildCreativeModeTabContentsEvent event, ItemStack last, List<Suit> suits) {
        for (Suit suit : suits)
            for (ArmorType type : PIECES) {
                ItemStack next = CLOTHES.get(suit).get(type).toStack();
                event.insertAfter(last, next, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                last = next;
            }
    }
}
