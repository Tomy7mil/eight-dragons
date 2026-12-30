package dragonmotion.combat;

import dragonmotion.anim.WeaponKind;
import net.minecraft.core.component.DataComponents;
import dragonmotion.DragonMotion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.LanternBlock;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Finds out how each item is held and used. */
public final class Kinds {
    /** What is held in a way of its own: solid books that open when they are read, and thin things that the fist closes around. Any mod may add its own. */
    public static final TagKey<Item> BOOKS = TagKey.create(Registries.ITEM, DragonMotion.id("held/books")), RODS = TagKey.create(Registries.ITEM, DragonMotion.id("held/rods"));
    private static final Map<Item, WeaponKind> CACHE = new ConcurrentHashMap<>();

    private Kinds() {
    }

    /** Tags may have come late or changed. */
    public static void forget() {
        CACHE.clear();
    }

    public static WeaponKind of(ItemStack stack) {
        return stack.isEmpty() ? WeaponKind.NONE : CACHE.computeIfAbsent(stack.getItem(), item -> find(stack));
    }

    private static WeaponKind find(ItemStack stack) {
        Item item = stack.getItem();
        String name = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (item instanceof BlockItem block) {
            if (block.getBlock() instanceof BaseTorchBlock) return WeaponKind.TORCH;
            if (block.getBlock() instanceof LanternBlock) return WeaponKind.LANTERN;
            return block.getBlock().defaultBlockState().isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) ? WeaponKind.BLOCK : WeaponKind.ITEM;
        }
        if (item instanceof MapItem) return WeaponKind.MAP;
        if (stack.is(BOOKS)) return WeaponKind.BOOK;
        if (item instanceof ShieldItem || name.contains("shield") && stack.has(DataComponents.BLOCKS_ATTACKS)) return WeaponKind.SHIELD;
        if (item instanceof CrossbowItem || name.contains("crossbow")) return WeaponKind.CROSSBOW;
        if (item instanceof BowItem) return WeaponKind.BOW;
        boolean[] hurts = {stack.has(DataComponents.WEAPON) || stack.has(DataComponents.TOOL)};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> hurts[0] |= attribute.is(Attributes.ATTACK_DAMAGE));
        if (hurts[0]) {
            WeaponKind kind = WeaponKind.byName(name);
            if (kind != null) return kind;
            if (stack.is(ItemTags.SWORDS)) return WeaponKind.SWORD;
            if (stack.is(ItemTags.AXES)) return WeaponKind.AXE;
            if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)) return WeaponKind.TOOL;
        }
        if (name.equals("fishing_spear")) return WeaponKind.SPEAR;
        if (name.contains("wand") || name.contains("staff") || name.contains("scepter")) return WeaponKind.WAND;
        if (hurts[0]) return WeaponKind.SWORD;
        return stack.is(ItemTags.ARROWS) || stack.is(RODS) ? WeaponKind.ROD : WeaponKind.ITEM;
    }

    /** One weapon for each hand. */
    public static boolean dual(LivingEntity entity) {
        return dragonmotion.Settings.DUAL.get() && of(entity.getMainHandItem()).oneHanded() && of(entity.getOffhandItem()).oneHanded();
    }

    private static final Object[][] ELEMENTS = {{"flamed", 0xFF7A26}, {"fire", 0xFF7A26}, {"iced", 0x8FE4FF}, {"ice", 0x8FE4FF}, {"lightning", 0xB48CFF}, {"water", 0x3E8BFF}, {"plant", 0x7CE05A},
            {"earth", 0xD9A35B}, {"wind", 0xC9FFE8}, {"arcane", 0xD28CFF}, {"blood", 0xE02838}, {"phantasmal", 0xA9C6FF}, {"amphithere", 0x6FE0C0}, {"hydra", 0x9BD04A}, {"diamond", 0x9FF5EC}, {"netherite", 0xC9A0B8}, {"gold", 0xFFE27A}, {"copper", 0xFFB48A}};

    /** Colour of what the blade leaves in the air. */
    public static int color(ItemStack stack) {
        String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for (Object[] element : ELEMENTS) if (name.contains((String) element[0])) return (int) element[1];
        return stack.isEnchanted() ? 0xD9B8FF : 0xE8F0FF;
    }
}
