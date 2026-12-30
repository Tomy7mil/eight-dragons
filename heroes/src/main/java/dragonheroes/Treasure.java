package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One treasure for all the mods: every chest of the world, whoever made it, may hold something of each of them, according to what kind of place
 * it is. Written by tools/loot/treasure.py: pools of things, and for every loot table how likely each pool is.
 */
public class Treasure extends LootModifier {
    /** @param text part of the name of loot tables; the first that fits counts @param pools chance of each pool, above 1 several times */
    public record Place(String text, Map<String, Float> pools) {
        static final Codec<Place> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("text").forGetter(Place::text), Codec.unboundedMap(Codec.STRING, Codec.FLOAT).fieldOf("pools").forGetter(Place::pools)).apply(i, Place::new));
    }

    /** "mod:thing*2-5@8": from two to five, with a weight of eight. What belongs to a mod that is not there does not count. */
    public record Good(String id, int least, int most, int weight) {
        static final Codec<Good> CODEC = Codec.STRING.comapFlatMap(Good::read, g -> g.id + "*" + g.least + "-" + g.most + "@" + g.weight);

        private static DataResult<Good> read(String text) {
            try {
                String[] weight = text.split("@"), count = weight[0].split("\\*"), range = count.length > 1 ? count[1].split("-") : new String[]{"1"};
                int least = Integer.parseInt(range[0]);
                return DataResult.success(new Good(count[0], least, range.length > 1 ? Integer.parseInt(range[1]) : least, weight.length > 1 ? Integer.parseInt(weight[1]) : 1));
            } catch (RuntimeException e) {
                return DataResult.error(() -> "Not a good: " + text);
            }
        }
    }

    private record Choice(Item item, Good good) {
    }

    public static final MapCodec<Treasure> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(i.group(Codec.unboundedMap(Codec.STRING, Good.CODEC.listOf()).fieldOf("pools").forGetter(m -> m.pools),
            Place.CODEC.listOf().fieldOf("places").forGetter(m -> m.places))).apply(i, Treasure::new));

    private final Map<String, List<Good>> pools;
    private final List<Place> places;
    private final Map<String, List<Choice>> choices = new HashMap<>();

    public Treasure(Optional<Holder<LootItemCondition>> condition, int priority, Map<String, List<Good>> pools, List<Place> places) {
        super(condition, priority);
        this.pools = pools;
        this.places = places;
        pools.forEach((name, goods) -> {
            List<Choice> there = new ArrayList<>();
            for (Good good : goods) BuiltInRegistries.ITEM.getOptional(Identifier.parse(good.id)).ifPresent(item -> there.add(new Choice(item, good)));
            this.choices.put(name, there);
        });
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        String table = context.getQueriedLootTableId().toString();
        RandomSource dice = context.getRandom();
        for (Place place : this.places) {
            if (!table.contains(place.text)) continue;
            place.pools.forEach((name, chance) -> {
                for (float left = chance; left > 0; left--) if (dice.nextFloat() < left) this.one(name, dice, loot);
            });
            break;
        }
        return loot;
    }

    private void one(String pool, RandomSource dice, List<ItemStack> loot) {
        List<Choice> all = this.choices.getOrDefault(pool, List.of());
        int sum = all.stream().mapToInt(c -> c.good.weight).sum();
        if (sum <= 0) return;
        int at = dice.nextInt(sum);
        for (Choice c : all) {
            at -= c.good.weight;
            if (at >= 0) continue;
            loot.add(new ItemStack(c.item, Math.min(c.item.getDefaultMaxStackSize(), dice.nextIntBetweenInclusive(c.good.least, c.good.most))));
            return;
        }
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
