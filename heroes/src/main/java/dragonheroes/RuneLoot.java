package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.List;
import java.util.Optional;

/** Golden runes in chests of any mod: the first source whose text is in the name of the loot table counts. */
public class RuneLoot extends LootModifier {
    /** @param chances for each size of golden rune; mirror: for the mirror of fate */
    public record Source(String text, List<Float> chances, float mirror) {
        static final Codec<Source> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("text").forGetter(Source::text), Codec.FLOAT.listOf().fieldOf("chances").forGetter(Source::chances),
                Codec.FLOAT.optionalFieldOf("mirror", 0F).forGetter(Source::mirror)).apply(i, Source::new));
    }

    public static final MapCodec<RuneLoot> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(Source.CODEC.listOf().fieldOf("sources").forGetter(m -> m.sources)).apply(i, RuneLoot::new));

    private final List<Source> sources;

    public RuneLoot(Optional<Holder<LootItemCondition>> condition, int priority, List<Source> sources) {
        super(condition, priority);
        this.sources = sources;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        String table = context.getQueriedLootTableId().toString();
        for (Source source : this.sources) {
            if (!table.contains(source.text)) continue;
            for (int i = 0; i < Math.min(source.chances.size(), Content.RUNES.size()); i++)
                if (context.getRandom().nextFloat() < source.chances.get(i)) loot.add(new ItemStack(Content.RUNES.get(i).get(), 1 + context.getRandom().nextInt(i == 0 ? 3 : i == 1 ? 2 : 1)));
            if (context.getRandom().nextFloat() < source.mirror) loot.add(new ItemStack(Content.MIRROR.get()));
            break;
        }
        return loot;
    }

    @Override
    public MapCodec<RuneLoot> codec() {
        return CODEC;
    }
}
