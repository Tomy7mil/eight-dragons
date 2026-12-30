package dragonaether.item;

import dragonaether.Content;
import dragonaether.DragonAether;
import dragonaether.effect.Colds;
import krelox.spartanfire.SpartanFire;
import krelox.spartanfire.trait.SpartanFireMeleeTrait;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;
import org.xiyu.spartanweaponryunofficial.api.trait.WeaponTrait;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

/** What fell from the sky and froze: as strong as netherite, bluish, with violet in it. Its blows and its plates are cold. */
@EventBusSubscriber(modid = DragonAether.ID)
public final class Aetherite {
    private static final TagKey<Item> REPAIRS = ItemTags.create(DragonAether.id("aetherite_materials")), CHILLS = ItemTags.create(DragonAether.id("chills")), PLATES = ItemTags.create(DragonAether.id("aetherite_armor"));
    public static final ToolMaterial TOOLS = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2031, 9, 4, 15, REPAIRS);
    public static final ArmorMaterial ARMOR = new ArmorMaterial(37, defense(), 15, SoundEvents.ARMOR_EQUIP_NETHERITE, 3, 0.1F, REPAIRS, ResourceKey.create(EquipmentAssets.ROOT_ID, DragonAether.id("aetherite")));

    public static final DeferredItem<Item> SCRAP = simple("aetherite_scrap", UnaryOperator.identity()), INGOT = simple("aetherite_ingot", p -> p.trimMaterial(Carried.trim("aetherite")));
    public static final DeferredItem<SmithingTemplateItem> TEMPLATE = Content.ITEMS.registerItem("aetherite_upgrade_smithing_template", Aetherite::template, p -> p.rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SWORD = simple("aetherite_sword", p -> p.sword(TOOLS, 3, -2.4F)), PICKAXE = simple("aetherite_pickaxe", p -> p.pickaxe(TOOLS, 1, -2.8F)), AXE = simple("aetherite_axe", p -> p.axe(TOOLS, 5, -3)), SHOVEL = simple("aetherite_shovel", p -> p.shovel(TOOLS, 1.5F, -3)), HOE = simple("aetherite_hoe", p -> p.hoe(TOOLS, -4, 0)),
            SPEAR = simple("aetherite_spear", p -> p.spear(TOOLS, 1.15F, 1.2F, 0.4F, 2.5F, 9, 5.5F, 5.1F, 8.75F, 4.6F)), HORSE = simple("aetherite_horse_armor", p -> p.horseArmor(ARMOR)), NAUTILUS = simple("aetherite_nautilus_armor", p -> p.nautilusArmor(ARMOR));
    public static final Map<ArmorType, DeferredItem<Item>> WORN = new EnumMap<>(ArmorType.class);

    static {
        for (ArmorType type : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS)) WORN.put(type, simple("aetherite_" + type.getName(), p -> p.humanoidArmor(ARMOR, type)));
    }

    private Aetherite() {
    }

    private static Map<ArmorType, Integer> defense() {
        Map<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, 3);
        map.put(ArmorType.LEGGINGS, 6);
        map.put(ArmorType.CHESTPLATE, 8);
        map.put(ArmorType.HELMET, 3);
        map.put(ArmorType.BODY, 19);
        return map;
    }

    private static DeferredItem<Item> simple(String name, UnaryOperator<Item.Properties> how) {
        return Content.ITEMS.registerItem(name, Item::new, p -> how.apply(p.fireResistant()));
    }

    private static SmithingTemplateItem template(Item.Properties properties) {
        Component[] text = Stream.of("applies_to", "ingredients", "base_slot_description", "additions_slot_description").map(s -> (Component) Component.translatable("item." + DragonAether.ID + ".smithing_template.aetherite_upgrade." + s).withStyle(s.endsWith("description") ? ChatFormatting.GRAY : ChatFormatting.BLUE)).toArray(Component[]::new);
        List<Identifier> gear = Stream.of("helmet", "sword", "chestplate", "pickaxe", "leggings", "axe", "boots", "hoe", "shovel").map(s -> Identifier.withDefaultNamespace("container/slot/" + s)).toList();
        return new SmithingTemplateItem(text[0], text[1], text[2], text[3], gear, List.of(Identifier.withDefaultNamespace("container/slot/ingot")), properties);
    }

    /** The arms of Spartan Weaponry, and what they do. */
    public static void register() {
        SpartanFire.TRAITS.register("aether_chill", Chill::new);
        SpartanFire.addMaterial("aetherite", TOOLS, DragonAether.ID + ":aetherite_materials", false);
    }

    private static final class Chill extends SpartanFireMeleeTrait {
        Chill() {
            super("aether_chill", WeaponTrait.TraitQuality.POSITIVE);
        }

        @Override
        public void onHitEntity(WeaponMaterial material, ItemStack stack, LivingEntity target, LivingEntity attacker, Entity projectile) {
            Colds.chill(target, 50, 0);
        }

        @Override
        public ParticleOptions getTrailParticle() {
            return ParticleTypes.SNOWFLAKE;
        }
    }

    @SubscribeEvent
    public static void onBlow(LivingDamageEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || event.getInflictedDamage() <= 0 || !(event.getSource().getEntity() instanceof LivingEntity who) || event.getSource().getDirectEntity() != who) return;
        LivingEntity hurt = event.getEntity();
        if (hurt.isAlive() && who.getMainHandItem().is(CHILLS)) Colds.chill(hurt, 50, 0);
        // whoever lays hands on this armour feels it: each piece adds to the chance
        int plates = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) if (slot.isArmor() && hurt.getItemBySlot(slot).is(PLATES)) plates++;
        if (plates > 0 && hurt.getRandom().nextFloat() < plates * 0.12F) {
            Colds.chill(who, 60, 1);
            level.sendParticles(ParticleTypes.SNOWFLAKE, who.getX(), who.getY(0.6), who.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
        }
    }
}
