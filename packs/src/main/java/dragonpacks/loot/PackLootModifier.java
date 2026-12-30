package dragonpacks.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonpacks.Config;
import dragonpacks.DragonPacks;
import dragonpacks.PackItem;
import dragonpacks.Store;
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
import java.util.function.Consumer;

/** Adds packs and upgrades to the chests of a list. Packs are not empty: something of who lost them is still inside. Tables that do not exist do no harm. */
public class PackLootModifier extends LootModifier {
    /** @param add another loot table that these chests get, with its chance */
    public record Source(List<Identifier> tables, ResourceKey<LootTable> add, float chance) {
        static final Codec<Source> CODEC = RecordCodecBuilder.create(i -> i.group(Identifier.CODEC.listOf().fieldOf("tables").forGetter(Source::tables), ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("add").forGetter(Source::add),
                Codec.FLOAT.fieldOf("chance").forGetter(Source::chance)).apply(i, Source::new));
    }

    public static final MapCodec<PackLootModifier> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(Source.CODEC.listOf().fieldOf("sources").forGetter(m -> m.sources)).apply(i, PackLootModifier::new));

    private final List<Source> sources;
    private final Map<Identifier, List<Source>> byTable = new HashMap<>();

    public PackLootModifier(Optional<Holder<LootItemCondition>> condition, int priority, List<Source> sources) {
        super(condition, priority);
        this.sources = sources;
        for (Source source : sources) for (Identifier table : source.tables) this.byTable.computeIfAbsent(table, _ -> new ArrayList<>()).add(source);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        for (Source source : this.byTable.getOrDefault(context.getQueriedLootTableId(), List.of())) {
            if (context.getRandom().nextFloat() >= source.chance * Config.CHEST_CHANCE.get()) continue;
            roll(context, source.add, stack -> {
                fill(context, stack);
                loot.add(stack);
            });
        }
        return loot;
    }

    private static void fill(LootContext context, ItemStack stack) {
        if (!(stack.getItem() instanceof PackItem item)) return;
        Store store = new Store(stack, item.pack.slots());
        roll(context, ResourceKey.create(Registries.LOOT_TABLE, DragonPacks.id("inside/" + item.pack.id())), thing -> {
            // thrown in anywhere
            for (int i = 0; i < 8; i++) {
                int slot = context.getRandom().nextInt(store.getContainerSize());
                if (!store.getItem(slot).isEmpty()) continue;
                store.setItem(slot, thing);
                return;
            }
        });
    }

    private static void roll(LootContext context, ResourceKey<LootTable> table, Consumer<ItemStack> to) {
        context.getResolver().lookupOrThrow(Registries.LOOT_TABLE).get(table).ifPresent(t -> t.value().getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), to)));
    }

    @Override
    public MapCodec<PackLootModifier> codec() {
        return CODEC;
    }
}
