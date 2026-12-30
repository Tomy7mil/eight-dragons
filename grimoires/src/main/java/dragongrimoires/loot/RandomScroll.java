package dragongrimoires.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragongrimoires.ModContent;
import dragongrimoires.School;
import dragongrimoires.spell.Inscription;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Optional;

/** Writes a random spell on a scroll; the tier says how good it can be, and it may be only of one element. */
public class RandomScroll extends LootItemConditionalFunction {
    public static final MapCodec<RandomScroll> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).and(i.group(Codec.intRange(0, 3).fieldOf("tier").forGetter(f -> f.tier),
            School.CODEC.optionalFieldOf("school").forGetter(f -> f.school))).apply(i, RandomScroll::new));
    private final int tier;
    private final Optional<School> school;

    private RandomScroll(Optional<Holder<LootItemCondition>> condition, int tier, Optional<School> school) {
        super(condition);
        this.tier = tier;
        this.school = school;
    }

    @Override
    public MapCodec<RandomScroll> codec() {
        return CODEC;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        stack.set(ModContent.INSCRIPTION.get(), Inscription.random(context.getRandom(), this.tier, this.school.orElse(null)));
        return stack;
    }

    @Override
    protected void validateCustom(ValidationContext context) {
    }
}
