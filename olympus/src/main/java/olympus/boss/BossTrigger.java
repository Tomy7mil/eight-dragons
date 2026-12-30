package olympus.boss;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import olympus.Olympus;

import java.util.Optional;

/** For the advancements: a boss, or a number of different ones of the Greeks or of the North, beaten together with others too. */
public final class BossTrigger extends SimpleCriterionTrigger<BossTrigger.Instance> {
    public static final DeferredRegister<CriterionTrigger<?>> REGISTER = DeferredRegister.create(Registries.TRIGGER_TYPE, Olympus.ID);
    private static final DeferredHolder<CriterionTrigger<?>, BossTrigger> DEFEATED = REGISTER.register("defeated", BossTrigger::new);

    public record Instance(Optional<Holder<LootItemCondition>> player, String boss, int count, boolean north) implements SimpleInstance {
        static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(LootItemCondition.CODEC.optionalFieldOf("player").forGetter(Instance::player), Codec.STRING.optionalFieldOf("boss", "").forGetter(Instance::boss),
                Codec.INT.optionalFieldOf("count", 0).forGetter(Instance::count), Codec.BOOL.optionalFieldOf("north", false).forGetter(Instance::north)).apply(i, Instance::new));
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    static void fire(ServerPlayer player) {
        DEFEATED.get().trigger(player, i -> i.boss.isEmpty() ? Defeated.total(player, i.north) >= i.count : BossKind.byId(i.boss) != null && Defeated.count(player, BossKind.byId(i.boss)) > 0);
    }
}
