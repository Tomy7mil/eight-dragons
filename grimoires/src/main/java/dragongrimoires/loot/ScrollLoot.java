package dragongrimoires.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragongrimoires.School;
import dragongrimoires.item.ScrollItem;
import dragongrimoires.spell.Inscription;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.Map;
import java.util.Optional;

/** Hides scrolls in the chests and creatures of any mod: loot tables by name, each with its chance; above 1, several scrolls. */
public class ScrollLoot extends LootModifier {
    public static final MapCodec<ScrollLoot> CODEC = RecordCodecBuilder.mapCodec(i -> codecStart(i).and(i.group(Codec.intRange(0, 3).fieldOf("tier").forGetter(m -> m.tier),
            School.CODEC.optionalFieldOf("school").forGetter(m -> m.school),
            Codec.unboundedMap(Identifier.CODEC, Codec.FLOAT).fieldOf("tables").forGetter(m -> m.tables))).apply(i, ScrollLoot::new));
    private final int tier;
    private final Optional<School> school;
    private final Map<Identifier, Float> tables;

    private ScrollLoot(Optional<Holder<LootItemCondition>> condition, int priority, int tier, Optional<School> school, Map<Identifier, Float> tables) {
        super(condition, priority);
        this.tier = tier;
        this.school = school;
        this.tables = tables;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        float chance = this.tables.getOrDefault(context.getQueriedLootTableId(), 0F);
        for (; chance > 0; chance--)
            if (context.getRandom().nextFloat() < chance) loot.add(ScrollItem.of(Inscription.random(context.getRandom(), this.tier, this.school.orElse(null))));
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
