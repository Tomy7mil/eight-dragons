package dragonaether.world;

import com.mojang.logging.LogUtils;
import dragonaether.DragonAether;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.slf4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** From the names in the drawings to blocks: aether_bricks, dusk_stem[axis=x], minecraft:chest[facing=north]. */
public final class Palette {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, BlockState> KNOWN = new ConcurrentHashMap<>();

    private Palette() {
    }

    public static BlockState of(String name) {
        return KNOWN.computeIfAbsent(name, Palette::read);
    }

    private static BlockState read(String name) {
        int open = name.indexOf('[');
        String id = open < 0 ? name : name.substring(0, open);
        Block block = BuiltInRegistries.BLOCK.getOptional(id.indexOf(':') < 0 ? DragonAether.id(id) : Identifier.parse(id)).orElse(null);
        if (block == null) {
            LOGGER.error("No block {} for a drawing", name);
            return Blocks.AIR.defaultBlockState();
        }
        BlockState state = block.defaultBlockState();
        if (open > 0) for (String part : name.substring(open + 1, name.length() - 1).split(",")) {
            String[] q = part.split("=");
            Property<?> property = block.getStateDefinition().getProperty(q[0]);
            if (property == null || property.getValue(q[1]).isEmpty()) LOGGER.error("No property {} of {}", part, id);
            else state = with(state, property, q[1]);
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return state.setValue(property, property.getValue(value).orElseThrow());
    }
}
