package dragonrealms.bond;

import dragonrealms.DragonRealms;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The minerals of this world that one can ask for, of the game and of every mod: whatever is in the common tags of ores (c:ores/iron and so on), and besides the blocks
 * of the tag dragon_realms:minerals, each of them for itself.
 */
@EventBusSubscriber(modid = DragonRealms.ID)
public final class Minerals {
    /** @param id the last part of the tag, or the name of the block */
    public record Kind(String id, ItemStack icon, Set<Block> blocks) {
        public Component name() {
            return Component.translatableWithFallback("bond.dragon_realms.mineral." + this.id, this.icon.getHoverName().getString());
        }
    }

    /** the ones that everybody knows come first, in this order */
    private static final List<String> ORDER = List.of("coal", "copper", "iron", "gold", "lapis", "redstone", "diamond", "emerald", "silver", "sapphire", "amethyst_cluster", "quartz", "netherite_scrap", "resonant_vein", "sky_basalt_ore", "aetherite_scrap");
    private static final Map<String, String> ICONS = Map.ofEntries(Map.entry("coal", "coal"), Map.entry("copper", "raw_copper"), Map.entry("iron", "raw_iron"), Map.entry("gold", "raw_gold"), Map.entry("lapis", "lapis_lazuli"), Map.entry("redstone", "redstone"), Map.entry("diamond", "diamond"),
            Map.entry("emerald", "emerald"), Map.entry("quartz", "quartz"), Map.entry("netherite_scrap", "ancient_debris"), Map.entry("silver", "iceandfire:raw_silver"), Map.entry("sapphire", "iceandfire:sapphire_gem"), Map.entry("amethyst_cluster", "amethyst_shard"),
            Map.entry("resonant_vein", "dragon_deep:resonant_shard"), Map.entry("sky_basalt_ore", "dragon_aether:sky_basalt"), Map.entry("aetherite_scrap", "dragon_aether:celestial_debris"));

    @Nullable
    private static List<Kind> all;
    private static Map<Block, Kind> of = Map.of();

    private Minerals() {
    }

    @SubscribeEvent
    static void onTags(TagsUpdatedEvent event) {
        all = null;
    }

    public static synchronized List<Kind> all() {
        if (all != null) return all;
        Map<String, Set<Block>> found = new HashMap<>();
        Set<Block> alone = new HashSet<>();
        BuiltInRegistries.BLOCK.getTags().filter(t -> t.key().location().equals(DragonRealms.id("minerals"))).forEach(t -> t.stream().map(Holder::value).forEach(b -> {
            alone.add(b);
            found.computeIfAbsent(BuiltInRegistries.BLOCK.getKey(b).getPath(), _ -> new HashSet<>()).add(b);
        }));
        BuiltInRegistries.BLOCK.getTags().filter(t -> t.key().location().getNamespace().equals("c") && t.key().location().getPath().startsWith("ores/")).forEach(t -> t.stream().map(Holder::value).filter(b -> !alone.contains(b))
                .forEach(b -> found.computeIfAbsent(t.key().location().getPath().substring(5).replace('/', '_'), _ -> new HashSet<>()).add(b)));
        // raw metal lies in the great veins
        for (String metal : new String[]{"iron", "copper", "gold"}) if (found.containsKey(metal)) BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace("raw_" + metal + "_block")).ifPresent(found.get(metal)::add);
        List<Kind> kinds = new ArrayList<>();
        found.forEach((id, blocks) -> {
            if (!blocks.isEmpty()) kinds.add(new Kind(id, icon(id, blocks), Set.copyOf(blocks)));
        });
        kinds.sort(Comparator.<Kind>comparingInt(k -> ORDER.contains(k.id) ? ORDER.indexOf(k.id) : 100).thenComparing(Kind::id));
        Map<Block, Kind> by = new HashMap<>();
        for (Kind k : kinds) for (Block b : k.blocks) by.putIfAbsent(b, k);
        of = by;
        return all = List.copyOf(kinds);
    }

    private static ItemStack icon(String id, Set<Block> blocks) {
        String name = ICONS.get(id);
        Item item = name == null ? null : BuiltInRegistries.ITEM.getOptional(Identifier.parse(name)).orElse(null);
        if (item == null || item == Items.AIR) item = blocks.iterator().next().asItem();
        return new ItemStack(item);
    }

    /** In which worlds the ones that everybody knows lie; of all others nobody can say. */
    private static final Map<String, List<String>> LIES = Map.of("minecraft:overworld", List.of("coal", "copper", "iron", "gold", "lapis", "redstone", "diamond", "emerald", "silver", "sapphire", "amethyst_cluster"), "minecraft:the_nether", List.of("gold", "quartz", "netherite_scrap"),
            "dragon_aether:aether", List.of("silver", "sky_basalt_ore", "aetherite_scrap"), "dragon_deep:echo", List.of("resonant_vein"));

    /** Those that can be found in a world. */
    public static List<Kind> in(net.minecraft.world.level.Level level) {
        List<String> here = LIES.get(level.dimension().identifier().toString());
        if (here == null) return all();
        return all().stream().filter(k -> here.contains(k.id) || LIES.values().stream().noneMatch(l -> l.contains(k.id))).toList();
    }

    /** What kind of mineral a block is, or null. */
    @Nullable
    public static Kind of(BlockState state) {
        if (state.isAir()) return null;
        all();
        return of.get(state.getBlock());
    }

    @Nullable
    public static Kind of(String id) {
        for (Kind k : all()) if (k.id.equals(id)) return k;
        return null;
    }
}
