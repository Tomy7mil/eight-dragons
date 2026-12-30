package dragonpacks;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BasePressurePlateBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.VegetationBlock;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The kinds of things that chests are sorted by, in the order in which they go in one chest. */
public enum Shelf {
    WEAPONS("armas", "weapons"), ARMOR("armaduras", "armadura", "armor", "armour"), TOOLS("herramientas", "tools"), MAGIC("magia", "pociones", "magic", "potions"), MINERALS("minerales", "menas", "minerals", "ores"),
    FOOD("comida", "food"), PLANTS("plantas", "granja", "plants", "farm"), WOOD("madera", "wood"), BLOCKS("bloques", "piedra", "blocks", "stone"), REDSTONE("redstone"), OTHER("varios", "botin", "misc", "loot");

    private static final Set<String> MAGICAL = Set.of("dragon_grimoires", "dragon_relics"), WIRED = Set.of("redstone", "repeater", "comparator", "redstone_torch", "redstone_block", "piston", "sticky_piston", "observer", "hopper", "dispenser", "dropper", "crafter", "lever",
            "target", "daylight_detector", "tripwire_hook", "note_block", "redstone_lamp", "tnt", "minecart", "hopper_minecart", "chest_minecart", "furnace_minecart", "tnt_minecart", "sculk_sensor", "calibrated_sculk_sensor");
    private static final List<TagKey<Item>> ORES = List.of(common("ores"), common("ingots"), common("gems"), common("raw_materials"), common("nuggets"), common("dusts"), common("storage_blocks"), ItemTags.COALS);
    public static final Comparator<ItemStack> ORDER = Comparator.<ItemStack>comparingInt(s -> of(s).ordinal()).thenComparingInt(s -> BuiltInRegistries.ITEM.getId(s.getItem())).thenComparing(s -> s.getHoverName().getString());

    private final Set<String> names;

    Shelf(String... names) {
        this.names = Set.of(names);
    }

    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", path));
    }

    /** The shelf that somebody has written on a chest, or null. */
    public static Shelf named(String name) {
        String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).strip();
        for (Shelf shelf : values()) if (shelf.names.contains(plain)) return shelf;
        return null;
    }

    public static Shelf of(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath();
        if (id.getNamespace().equals("minecraft") && WIRED.contains(path) || stack.is(ItemTags.RAILS)) return REDSTONE;
        if (stack.has(DataComponents.POTION_CONTENTS) || stack.has(DataComponents.STORED_ENCHANTMENTS)) return stack.is(ItemTags.ARROWS) ? WEAPONS : MAGIC;
        if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES) || stack.is(ItemTags.AXES)) return TOOLS;
        var worn = stack.get(DataComponents.EQUIPPABLE);
        if (worn != null && stack.isDamageableItem()) return worn.slot() == EquipmentSlot.OFFHAND ? WEAPONS : ARMOR;
        if (stack.is(ItemTags.ARROWS) || stack.is(ItemTags.WEAPON_ENCHANTABLE) || stack.is(ItemTags.BOW_ENCHANTABLE) || stack.is(ItemTags.CROSSBOW_ENCHANTABLE) || stack.is(ItemTags.TRIDENT_ENCHANTABLE) || stack.has(DataComponents.BLOCKS_ATTACKS)) return WEAPONS;
        if (MAGICAL.contains(id.getNamespace())) return MAGIC;
        if (stack.isDamageableItem()) return id.getNamespace().startsWith("spartan") ? WEAPONS : TOOLS;
        for (TagKey<Item> ore : ORES) if (stack.is(ore)) return MINERALS;
        if (stack.has(DataComponents.FOOD) || path.equals("cake")) return FOOD;
        if (stack.is(ItemTags.SAPLINGS) || stack.is(ItemTags.LEAVES) || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS) || path.endsWith("_seeds") || path.equals("wheat") || path.equals("bone_meal") || path.equals("sugar_cane") || path.equals("cactus")) return PLANTS;
        if (stack.getItem() instanceof BlockItem item) {
            if (item.getBlock() instanceof VegetationBlock) return PLANTS;
            if (item.getBlock() instanceof ButtonBlock || item.getBlock() instanceof BasePressurePlateBlock) return REDSTONE;
            if (stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.WOODEN_STAIRS) || stack.is(ItemTags.WOODEN_SLABS) || stack.is(ItemTags.WOODEN_FENCES) || stack.is(ItemTags.FENCE_GATES) || stack.is(ItemTags.WOODEN_DOORS)
                    || stack.is(ItemTags.WOODEN_TRAPDOORS) || stack.is(ItemTags.SIGNS) || stack.is(ItemTags.HANGING_SIGNS) || stack.is(ItemTags.BAMBOO_BLOCKS)) return WOOD;
            return BLOCKS;
        }
        return OTHER;
    }
}
