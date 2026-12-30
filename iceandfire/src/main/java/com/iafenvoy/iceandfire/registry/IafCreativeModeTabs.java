package com.iafenvoy.iceandfire.registry;

import com.iafenvoy.iceandfire.IceAndFire;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedList;
import java.util.List;
import java.util.function.Supplier;

@SuppressWarnings("unused")
public final class IafCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IceAndFire.MOD_ID);

    public static final List<Holder<Item>> BLOCKS_LIST = new LinkedList<>(), ITEMS_LIST = new LinkedList<>(), TOOLS_WEAPONS_LIST = new LinkedList<>(), ARMORS_LIST = new LinkedList<>();

    private static final TabOrder BLOCK_ORDER = new TabOrder()
            .shelf("lectern|podium_.*|nest|egginice")
            .elements("dragonscale_.*").shelf("dragon_bone_.*")
            .elements("dragonsteel_.*").elements("dragonforge_.*").elements(".*_lily")
            .elements("(chared|frozen|crackled|soaked|overgrown|petrified|windswept|starlit)_.*|ash|dragon_ice.*")
            // the mausoleum of ice is built of dread stone
            .elements("mausoleum_(fire|lightning|water|plant|earth|wind|arcane)_.*|dread_stone.*").shelf("mausoleum_.*")
            .shelf("dread.*|burnt_torch").shelf(".*_pile").shelf(".*silver.*").shelf(".*sapphire.*").shelf("sea_serpent_.*").shelf("pixie_.*"),
            ITEM_ORDER = new TabOrder()
            .shelf("bestiary|manuscript")
            .elements("dragonegg_.*").elements("dragonscales_.*").shelf("dragonbone|witherbone|wither_shard").elements("dragon_skull_.*")
            .elements(".*_dragon_flesh").elements(".*_dragon_heart").elements(".*_dragon_blood").elements("dragonsteel_.*_ingot").elements("summoning_crystal_.*")
            .shelf(".*dragon_meal").shelf("dragon_(stick|horn|flute)").shelf(".*dragon_seeker")
            .shelf("dragonarmor_(iron|copper|silver|gold|diamond|netherite)_.*").elements("dragonarmor_.*")
            .elements(".*_stew").elements("cooked_rice_.*").shelf("ambrosia|cannoli|ghost_cream|pixie_dust_milky_tea")
            .shelf("sapphire_gem|raw_silver|silver_.*").shelf(".*hippogryph_(egg|armor|talon)").shelf("pixie_.*").shelf("hippocampus_fin|siren_tear|earplugs|shiny_scales")
            .shelf("sea_serpent_.*").shelf("deathworm_.*").shelf("cockatrice_eye|rotten_egg").shelf("stymphalian_bird_feather").shelf("troll_(tusk|leather.*)").shelf("amphithere_(feather|arrow)")
            .shelf("hydra_(fang|heart|arrow)").shelf("ectoplasm|ghost_ingot").shelf("dread_.*").shelf("stone_statue|blindfold|chain.*").shelf(".*_skull")
            .elements("banner_pattern_(fire|ice|lightning).*").shelf("banner_pattern_.*").elements("spawn_egg_.*_dragon").shelf("spawn_egg_.*"),
            TOOL_ORDER = new TabOrder()
            .shelf("silver_.*").shelf("dragonbone_(sword|shovel|pickaxe|axe|hoe|bow|arrow)").elements("dragonbone_sword_.*").elements("dragonsteel_.*")
            .shelf("dread_.*|lich_staff").shelf("hippogryph_sword").shelf("gorgon_head|cyclops_eye|cockatrice_scepter").shelf("pixie_wand|siren_flute").shelf("hippocampus_slapper|fishing_spear|tide_trident")
            .shelf("deathworm_.*").shelf("stymphalian_.*").shelf("amphithere_.*").shelf("ghost_sword").shelf("troll_.*"),
            ARMOR_ORDER = new TabOrder()
            .shelf("armor_silver_metal_.*").elements("armor_.*").elements("dragonsteel_.*").shelf("tide_.*").shelf(".*troll.*").shelf("deathworm_.*").shelf("sheep_.*");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BLOCKS = register("blocks", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + IceAndFire.MOD_ID + ".blocks")).icon(() -> new ItemStack(IafBlocks.DRAGON_SCALE_RED.get())).displayItems(BLOCK_ORDER.of(BLOCKS_LIST)).withTabsBefore(IceAndFire.id("items")).build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEMS = register("items", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + IceAndFire.MOD_ID + ".items")).icon(() -> new ItemStack(IafItems.DRAGON_SKULL_FIRE.get())).displayItems(ITEM_ORDER.of(ITEMS_LIST)).build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TOOLS_WEAPONS = register("tools_weapons", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + IceAndFire.MOD_ID + ".tools_weapons")).icon(() -> new ItemStack(IafItems.DRAGONSTEEL_LIGHTNING_SWORD.get())).displayItems(TOOL_ORDER.of(TOOLS_WEAPONS_LIST)).withTabsBefore(IceAndFire.id("blocks")).build());
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ARMORS = register("armors", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup." + IceAndFire.MOD_ID + ".armors")).icon(() -> new ItemStack(IafItems.DRAGONSTEEL_FIRE_HELMET.get())).displayItems(ARMOR_ORDER.of(ARMORS_LIST)).withTabsBefore(IceAndFire.id("tools_weapons")).build());

    private static DeferredHolder<CreativeModeTab, CreativeModeTab> register(String name, Supplier<CreativeModeTab> group) {
        return REGISTRY.register(name, group);
    }
}
