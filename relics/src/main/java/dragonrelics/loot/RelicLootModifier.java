package dragonrelics.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrelics.Config;
import dragonrelics.DragonRelics;
import dragonrelics.Tier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Adds relics to the loot tables of a list: each kind of place or creature has its own chance for every tier. Tables that do not exist do no harm. */
public class RelicLootModifier extends LootModifier {
    /**
     * @param creature multiplied by the setting for creatures instead of the one for chests
     * @param own      another loot table that only these have, with its chance
     */
    public record Source(List<Identifier> tables, boolean creature, float common, float rare, float epic, float legendary, Optional<ResourceKey<LootTable>> own, float chance) {
        static final Codec<Source> CODEC = RecordCodecBuilder.create(i -> i.group(Identifier.CODEC.listOf().fieldOf("tables").forGetter(Source::tables), Codec.BOOL.optionalFieldOf("creature", false).forGetter(Source::creature),
                Codec.FLOAT.optionalFieldOf("common", 0F).forGetter(Source::common), Codec.FLOAT.optionalFieldOf("rare", 0F).forGetter(Source::rare),
                Codec.FLOAT.optionalFieldOf("epic", 0F).forGetter(Source::epic), Codec.FLOAT.optionalFieldOf("legendary", 0F).forGetter(Source::legendary),
                ResourceKey.codec(Registries.LOOT_TABLE).optionalFieldOf("own").forGetter(Source::own), Codec.FLOAT.optionalFieldOf("chance", 0F).forGetter(Source::chance)).apply(i, Source::new));

        float chance(Tier tier) {
            return switch (tier) {
                case COMMON -> this.common;
                case RARE -> this.rare;
                case EPIC -> this.epic;
                case LEGENDARY -> this.legendary;
            };
        }
    }

    public static final MapCodec<RelicLootModifier> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(Source.CODEC.listOf().fieldOf("sources").forGetter(m -> m.sources)).apply(i, RelicLootModifier::new));

    private final List<Source> sources;
    private final Map<Identifier, List<Source>> byTable = new HashMap<>();

    public RelicLootModifier(Optional<Holder<LootItemCondition>> condition, int priority, List<Source> sources) {
        super(condition, priority);
        this.sources = sources;
        for (Source source : sources) for (Identifier table : source.tables) this.byTable.computeIfAbsent(table, _ -> new ArrayList<>()).add(source);
    }

    public static ResourceKey<LootTable> table(Tier tier) {
        return ResourceKey.create(Registries.LOOT_TABLE, DragonRelics.id("relics/" + tier.id()));
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        for (Source source : this.byTable.getOrDefault(context.getQueriedLootTableId(), List.of())) {
            double factor = (source.creature ? Config.CREATURE_CHANCE : Config.CHEST_CHANCE).get();
            for (Tier tier : Tier.values()) add(loot, context, table(tier), source.chance(tier) * factor);
            source.own.ifPresent(own -> add(loot, context, own, source.chance * factor));
        }
        return loot;
    }

    private static void add(ObjectArrayList<ItemStack> loot, LootContext context, ResourceKey<LootTable> table, double chance) {
        if (context.getRandom().nextFloat() < chance)
            context.getResolver().lookupOrThrow(Registries.LOOT_TABLE).get(table).ifPresent(t -> t.value().getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), loot::add)));
    }

    @Override
    public MapCodec<RelicLootModifier> codec() {
        return CODEC;
    }
}
