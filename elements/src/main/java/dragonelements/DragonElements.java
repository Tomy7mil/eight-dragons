package dragonelements;

import com.iafenvoy.iceandfire.registry.IafBlockEntities;
import dragonelements.arcane.ArcaneElement;
import dragonelements.earth.EarthElement;
import dragonelements.plant.PlantElement;
import dragonelements.tomb.Leaders;
import dragonelements.tomb.TombBlocks;
import dragonelements.tomb.TombStructure;
import dragonelements.water.WaterElement;
import dragonelements.wind.WindElement;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * New elements for Ice and Fire. What belongs to an element (items, blocks, dragon) is registered with the ids that
 * Ice and Fire gives to its own ones, next to them; what is only of this mod uses its own namespace.
 */
@Mod(DragonElements.ID)
public final class DragonElements {
    public static final String ID = "dragon_elements";

    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ID);
    public static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ID);

    public DragonElements(IEventBus bus) {
        WaterElement.init();
        PlantElement.init();
        EarthElement.init();
        WindElement.init();
        ArcaneElement.init();
        TombBlocks.init();
        TombStructure.init();
        // the caves had another name in the first versions
        for (String element : new String[]{"water", "plant"}) PIECES.addAlias(id(element + "_dragon_lair"), id(element + "_dragon_cave"));
        bus.addListener(DragonElements::forgeBlocks);
        bus.addListener(Leaders::places);
        for (DeferredRegister<?> register : new DeferredRegister<?>[]{ENTITIES, EFFECTS, PARTICLES, STRUCTURES, PIECES}) register.register(bus);
    }

    private static void forgeBlocks(BlockEntityTypeAddBlocksEvent event) {
        for (ElementSet set : ElementSet.ALL) {
            event.modify(IafBlockEntities.DRAGONFORGE_CORE.get(), set.forgeCore.get(), set.forgeCoreDisabled.get());
            event.modify(IafBlockEntities.DRAGONFORGE_BRICK.get(), set.forgeBrick.get());
            event.modify(IafBlockEntities.DRAGONFORGE_INPUT.get(), set.forgeInput.get());
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
