package dragonaether.item;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.block.LiquidAether;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.trim.TrimMaterial;
import net.neoforged.neoforge.registries.DeferredItem;

/** What one brings home from the Aether, apart from its blocks and what is made of aetherite. */
public final class Carried {
    public static final DeferredItem<ToldItem> ICE_FLINT = Content.ITEMS.registerItem("ice_flint", ToldItem::new);
    public static final DeferredItem<IceLighterItem> ICE_LIGHTER = Content.ITEMS.registerItem("ice_lighter", IceLighterItem::new, p -> p.durability(64).dispensed(ResourceKey.create(Registries.DISPENSE_BEHAVIOR, DragonAether.id("ice_lighter"))));
    public static final DeferredItem<FrostChargeItem> FROST_CHARGE = Content.ITEMS.registerItem("frost_charge", FrostChargeItem::new, p -> p.dispensed(ResourceKey.create(Registries.DISPENSE_BEHAVIOR, DragonAether.id("frost_charge"))));
    /** What the dead of the fortresses leave, as the others leave their bones: it can be used for whatever is made of those. */
    public static final DeferredItem<Item> HOAR_BONE = Content.ITEMS.registerItem("hoar_bone", Item::new);
    /** That bone with something wound round it: as good for a weapon of dragon bone or dragonsteel as the dark one. */
    public static final DeferredItem<Item> HANDLE = Content.ITEMS.registerItem("hoar_bone_handle", Item::new), POLE = Content.ITEMS.registerItem("hoar_bone_pole", Item::new);
    public static final DeferredItem<Item> BRICK = Content.ITEMS.registerItem("aether_brick", Item::new);
    public static final DeferredItem<Item> SKY_BASALT = Content.ITEMS.registerItem("sky_basalt", Item::new, p -> p.trimMaterial(ResourceKey.create(Registries.TRIM_MATERIAL, DragonAether.id("sky_basalt"))));
    public static final DeferredItem<Item> STARSTONE_DUST = Content.ITEMS.registerItem("starstone_dust", Item::new), RIME_CREAM = Content.ITEMS.registerItem("rime_cream", Item::new), BLAZE_ROD = Content.ITEMS.registerItem("ice_blaze_rod", Item::new), BLAZE_POWDER = Content.ITEMS.registerItem("ice_blaze_powder", Item::new),
            TEAR = Content.ITEMS.registerItem("skyray_tear", Item::new);
    public static final DeferredItem<ToldItem> STAR = Content.ITEMS.registerItem("solstice_star", ToldItem::new, p -> p.rarity(Rarity.RARE).fireResistant().component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)), TABLET = Content.ITEMS.registerItem("solstice_tablet", ToldItem::new, p -> p.stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BucketItem> BUCKET = Content.ITEMS.registerItem("liquid_aether_bucket", p -> new BucketItem(LiquidAether.SOURCE.get(), p), p -> p.stacksTo(1).craftRemainder(Items.BUCKET));
    public static final DeferredItem<Item> BUD_ON_A_STICK = Content.ITEMS.registerItem("dusk_bud_on_a_stick", BudOnAStickItem::new, p -> p.durability(100));
    public static final DeferredItem<Item> DISC = Content.ITEMS.registerItem("disc_aether", Item::new, p -> p.stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(ResourceKey.create(Registries.JUKEBOX_SONG, DragonAether.id("aether"))));

    private Carried() {
    }

    public static void init() {
    }

    static ResourceKey<TrimMaterial> trim(String name) {
        return ResourceKey.create(Registries.TRIM_MATERIAL, DragonAether.id(name));
    }

    static ItemStack one(DeferredItem<? extends Item> item) {
        return new ItemStack(item.get());
    }
}
