package dragonrealms.build;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The bricks: blocks written as text, and paints that mix several of them. */
final class Kit {
    /** decides which block goes where */
    @FunctionalInterface
    interface Paint {
        BlockState at(int x, int y, int z);
    }

    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    static final Direction N = Direction.NORTH, S = Direction.SOUTH, W = Direction.WEST, E = Direction.EAST;
    static final Direction[] SIDES = {N, E, S, W};
    /** the portcullis; {@link Builds} brings the real one */
    static java.util.function.Supplier<BlockState> gate = () -> of("iron_bars");
    private static final Map<String, BlockState> KNOWN = new ConcurrentHashMap<>();

    private Kit() {
    }

    /** as in commands: {@code oak_log[axis=x]} */
    static BlockState of(String text) {
        BlockState state = KNOWN.get(text);
        if (state != null) return state;
        int open = text.indexOf('[');
        String id = open < 0 ? text : text.substring(0, open);
        Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalArgumentException("No block " + id));
        state = block.defaultBlockState();
        if (open > 0) for (String pair : text.substring(open + 1, text.length() - 1).split(",")) {
            int eq = pair.indexOf('=');
            state = with(state, pair.substring(0, eq), pair.substring(eq + 1));
        }
        KNOWN.put(text, state);
        return state;
    }

    /** the same with another value for a property, if it has it at all */
    static BlockState with(BlockState state, String name, String value) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        return property == null ? state : set(state, property, value);
    }

    private static <T extends Comparable<T>> BlockState set(BlockState state, Property<T> property, String value) {
        return state.setValue(property, property.getValue(value).orElseThrow(() -> new IllegalArgumentException(state + " " + property.getName() + "=" + value)));
    }

    static String get(BlockState state, String name) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        return property == null ? "" : text(state, property);
    }

    private static <T extends Comparable<T>> String text(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    static BlockState facing(BlockState state, Direction d) {
        return with(state, "facing", d.getSerializedName());
    }

    /** the block of a family: {@code of("oak", "stairs")}; stone families lose their plural */
    static String kin(String family, String part) {
        String root = family.endsWith("_planks") ? family.substring(0, family.length() - 7) : family.endsWith("bricks") || family.endsWith("tiles") ? family.substring(0, family.length() - 1) : family.endsWith("_block") ? family.substring(0, family.length() - 6) : family;
        return root + "_" + part;
    }

    /** {@code "stone_bricks*3,cobblestone"} */
    static List<BlockState> list(String text) {
        List<BlockState> all = new ArrayList<>();
        int depth = 0, from = 0;
        for (int i = 0; i <= text.length(); i++) {
            char c = i == text.length() ? ',' : text.charAt(i);
            if (c == '[') depth++;
            else if (c == ']') depth--;
            else if (c == ',' && depth == 0) {
                String one = text.substring(from, i);
                int star = one.indexOf('*'), n = star < 0 ? 1 : Integer.parseInt(one.substring(star + 1));
                for (int k = 0; k < n; k++) all.add(of(star < 0 ? one : one.substring(0, star)));
                from = i + 1;
            }
        }
        return all;
    }
}
