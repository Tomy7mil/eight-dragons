package dragonaether;

import dragonaether.item.Aetherite;
import dragonaether.item.Carried;
import dragonaether.mob.Creatures;
import dragonaether.portal.MapDoors;
import dragonaether.world.AetherFeature;
import dragonaether.world.AetherStructure;
import dragonaether.world.RuinStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** The Aether: the white and frozen twin of the Nether, behind a frame of snow. */
@Mod(DragonAether.ID)
public final class DragonAether {
    public static final String ID = "dragon_aether";
    public static final ResourceKey<Level> AETHER = ResourceKey.create(Registries.DIMENSION, id("aether"));

    public DragonAether(IEventBus bus, ModContainer container) {
        Creatures.register(bus);
        Content.register(bus);
        // our handle and our pole stand beside those of the dark bone, too
        bus.addListener(net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTab() != krelox.spartanfire.SpartanFire.SPARTAN_FIRE_TAB.get()) return;
            ItemStack last = new ItemStack(krelox.spartanfire.SpartanFire.WITHERBONE_POLE.get());
            for (var item : java.util.List.of(Carried.HANDLE, Carried.POLE)) {
                event.insertAfter(last, item.toStack(), net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                last = item.toStack();
            }
        });
        Aetherite.register();
        AetherFeature.register(bus);
        AetherStructure.register(bus);
        RuinStructure.register(bus);
        bus.addListener(net.neoforged.neoforge.registries.RegisterEvent.class, event -> event.register(Registries.DISPENSE_BEHAVIOR_TYPE, helper -> {
            helper.register(id("cold_light"), dragonaether.item.ColdLight.CODEC);
            helper.register(id("hoar_skull"), dragonaether.block.Skulls.Dispense.CODEC);
        }));
        MapDoors.register();
        bus.addListener(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class, event -> event.enqueueWork(() -> {
            dragonaether.block.LiquidAether.meets();
            if (net.neoforged.fml.ModList.get().isLoaded("dragon_beasts")) dragonaether.compat.Tricks.load();
        }));
        container.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    public static boolean here(Level level) {
        return level.dimension() == AETHER;
    }
}
