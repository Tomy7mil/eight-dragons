package dragonelements;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.data.DragonArmorMaterial;
import com.iafenvoy.iceandfire.data.DragonArmorPart;
import com.iafenvoy.iceandfire.data.DragonColor;
import com.iafenvoy.iceandfire.data.DragonType;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.item.*;
import com.iafenvoy.iceandfire.item.ability.PostHitAbility;
import com.iafenvoy.iceandfire.item.armor.DragonSteelArmorItem;
import com.iafenvoy.iceandfire.item.block.*;
import com.iafenvoy.iceandfire.item.tool.*;
import com.iafenvoy.iceandfire.registry.*;
import com.iafenvoy.iceandfire.render.texture.DragonTextureProvider;
import krelox.spartanfire.SpartanFire;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import org.xiyu.spartanweaponryunofficial.api.WeaponMaterial;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

/** Everything that every element of Ice and Fire has: scales, eggs, dragonsteel, forge, tools, armour and weapons. */
public final class ElementSet {
    /** every element of this mod */
    public static final List<ElementSet> ALL = new ArrayList<>();
    public final String name;
    public final DragonType type;
    public final List<DragonColor> colors = new ArrayList<>();
    public final DeferredBlock<Block> lily;
    public final DeferredItem<Item> stew, blood, heart, skull, crystal, ingot, bloodSword, flesh;
    public final Map<ArmorType, DeferredItem<Item>> armor = new EnumMap<>(ArmorType.class);
    public final DeferredBlock<Block> forgeBrick, forgeInput, forgeCore, forgeCoreDisabled;
    /** by the vanilla block that it covers */
    public final Map<Block, DeferredBlock<Block>> covered = new LinkedHashMap<>();
    public final WeaponMaterial bone, steel;

    public record Color(String name, ChatFormatting color) {
    }

    /**
     * @param cover       prefix of the ground blocks that the breath leaves (charred, frozen, crackled...)
     * @param bloodPower  what the weapons dipped in the blood of the dragon do
     * @param steelPower  what the dragonsteel tools do
     */
    public ElementSet(String name, String lilyName, String cover, List<Color> colorList, boolean piscivore, Function<Level, DragonBaseEntity> hatch,
                      Supplier<? extends EntityType<? extends DragonBaseEntity>> entity, PostHitAbility bloodPower, PostHitAbility steelPower) {
        this(name, lilyName, cover, ElementalFlowerBlock::new, colorList, piscivore, hatch, entity, bloodPower, steelPower);
    }

    public ElementSet(String name, String lilyName, String cover, Supplier<? extends Block> flower, List<Color> colorList, boolean piscivore, Function<Level, DragonBaseEntity> hatch,
                      Supplier<? extends EntityType<? extends DragonBaseEntity>> entity, PostHitAbility bloodPower, PostHitAbility steelPower) {
        this.name = name;
        ALL.add(this);
        Map<String, DeferredItem<Item>> made = new HashMap<>();
        this.type = Registry.register(IafRegistries.DRAGON_TYPE, iaf(name), new DragonType(name, hatch, () -> made.get("skull").get(), () -> made.get("crystal").get(), piscivore));
        for (Color c : colorList)
            this.colors.add(Registry.register(IafRegistries.DRAGON_COLOR, iaf(c.name), new DragonColor(c.name, c.color, this.type, GlowTextures::new,
                    () -> made.get("egg_" + c.name).get(), () -> made.get("scales_" + c.name).get())));

        // blocks
        this.lily = IafBlocks.register(lilyName, flower::get);
        this.cover("dirt", cover, Blocks.DIRT, () -> ReturningStateBlock.builder(0.5F, 0.0F, BlockSoundSets.GRAVEL, MapColor.DIRT, null, null, false, Blocks.DIRT.defaultBlockState()));
        this.cover("grass", cover, Blocks.GRASS_BLOCK, () -> ReturningStateBlock.builder(0.6F, 0.0F, BlockSoundSets.GRASS, MapColor.GRASS, null, null, false, Blocks.GRASS_BLOCK.defaultBlockState()));
        this.cover("stone", cover, Blocks.STONE, () -> ReturningStateBlock.builder(1.5F, 1.0F, BlockSoundSets.STONE, MapColor.STONE, NoteBlockInstrument.BASEDRUM, null, false, Blocks.STONE.defaultBlockState()));
        this.cover("cobblestone", cover, Blocks.COBBLESTONE, () -> ReturningStateBlock.builder(2F, 2F, BlockSoundSets.STONE, MapColor.STONE, NoteBlockInstrument.BASEDRUM, null, false, Blocks.COBBLESTONE.defaultBlockState()));
        this.cover("gravel", cover, Blocks.GRAVEL, () -> new FallingReturningStateBlock(0.6F, 0F, BlockSoundSets.GRAVEL, MapColor.DIRT, Blocks.GRAVEL.defaultBlockState()));
        this.cover("dirt_path", cover, Blocks.DIRT_PATH, () -> new CharedPathBlock(2) {
            @Override
            public BlockState getSmushedState(int dragonType) {
                return ElementSet.this.covered.get(Blocks.DIRT).get().defaultBlockState();
            }
        });
        for (DragonColor c : this.colors) IafBlocks.register("dragonscale_" + c.getName(), () -> new DragonScalesBlock(c));
        this.forgeBrick = IafBlocks.forgeBrick(this.type);
        this.forgeInput = IafBlocks.forgeInput(this.type);
        this.forgeCore = IafBlocks.forgeCore(this.type, true);
        this.forgeCoreDisabled = IafBlocks.forgeCore(this.type, false);
        IafBlocks.register("dragonsteel_" + name + "_block", () -> GenericBlock.builder(10.0F, 1000.0F, BlockSoundSets.METAL, MapColor.METAL, null, null, false));

        // materials
        for (DragonColor c : this.colors) {
            made.put("egg_" + c.getName(), IafItems.registerItem("dragonegg_" + c.getName(), () -> new DragonEggItem(c)));
            made.put("scales_" + c.getName(), IafItems.registerItem("dragonscales_" + c.getName(), () -> new DragonScalesItem(c)));
        }
        this.flesh = IafItems.registerItem(name + "_dragon_flesh", () -> new DragonFleshItem(this.type));
        this.heart = simple(name + "_dragon_heart");
        this.blood = simple(name + "_dragon_blood");
        this.stew = simple(name + "_stew");
        this.skull = IafItems.registerItem("dragon_skull_" + name, () -> new DragonSkullItem(this.type));
        this.crystal = IafItems.registerItem("summoning_crystal_" + name, SummoningCrystalItem::new);
        made.put("skull", this.skull);
        made.put("crystal", this.crystal);
        this.ingot = simple("dragonsteel_" + name + "_ingot");
        IafItems.registerItem("spawn_egg_" + name + "_dragon", () -> new SpawnEggItem(new Item.Properties().spawns(entity.get())));

        // armour
        DragonColor.initArmors(this.colors);
        Holder<ArmorMaterial> armorMaterial = IafArmorMaterials.dragonsteel(name, this.ingot);
        for (ArmorType part : List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS))
            this.armor.put(part, IafItems.registerArmor("dragonsteel_" + name + "_" + part.getName(), () -> new DragonSteelArmorItem(armorMaterial, part)));
        DragonArmorMaterial dragonArmor = new DragonArmorMaterial("dragon_steel_" + name, 10, false, true);
        for (DragonArmorPart part : DragonArmorPart.values()) IafItems.buildDragonArmor(part, dragonArmor);

        // tools and weapons
        ToolMaterial tier = IafTiers.dragonsteel(name);
        this.bloodSword = IafItems.registerToolOrWeapon("dragonbone_sword_" + name, () -> new ActivePostHitSwordItem(IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, new Item.Properties(), bloodPower));
        String steelName = "dragonsteel_" + name;
        IafItems.registerToolOrWeapon(steelName + "_sword", () -> new ActivePostHitSwordItem(tier, new Item.Properties(), steelPower));
        IafItems.registerToolOrWeapon(steelName + "_pickaxe", () -> new ActivePostHitPickaxeItem(tier, new Item.Properties(), steelPower));
        IafItems.registerToolOrWeapon(steelName + "_axe", () -> new ActivePostHitAxeItem(tier, 5.0F, -3.0F, new Item.Properties(), steelPower));
        IafItems.registerToolOrWeapon(steelName + "_shovel", () -> new ActivePostHitShovelItem(tier, 1.5F, -3.0F, new Item.Properties(), steelPower));
        IafItems.registerToolOrWeapon(steelName + "_hoe", () -> new ActivePostHitHoeItem(tier, -4.0F, 0.0F, new Item.Properties(), steelPower));
        this.bone = SpartanFire.addMaterial(name + "_dragon_bone", IafTiers.BLOODED_DRAGONBONE_TOOL_MATERIAL, "c:bones/dragon", true);
        this.steel = SpartanFire.addMaterial(name + "_dragonsteel", tier, "c:ingots/" + name + "_dragonsteel", false);
    }

    private void cover(String id, String cover, Block original, Supplier<Block> block) {
        this.covered.put(original, IafBlocks.register(cover + "_" + id, block));
    }

    private static DeferredItem<Item> simple(String id) {
        return IafItems.registerItem(id, () -> new Item(new Item.Properties()));
    }

    private static Identifier iaf(String path) {
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, path);
    }

    /** The dragons of this mod have parts that glow in the dark. */
    private static final class GlowTextures extends DragonTextureProvider {
        private GlowTextures(DragonType type, String name) {
            super(type, name);
        }

        @Override
        public Identifier getGlowTexture(int stage) {
            return iaf(String.format(Locale.ROOT, "textures/entity/%sdragon/%s_%d_glow.png", this.dragonType.name(), this.name, stage));
        }
    }
}
