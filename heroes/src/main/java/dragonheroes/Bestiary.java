package dragonheroes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Who has fought a kind of creature often knows how to fight it. What is counted is in the Chronicle. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Bestiary {
    public static final int MOST = 4;
    /** for each tier: more damage to them, less from them, and the chance of one more of each thing they drop */
    public static final float GIVEN = 0.04F, TAKEN = 0.02F, LOOT = 0.08F;
    private static final Map<EntityType<?>, Optional<Chronicle.Entry>> ENTRIES = new HashMap<>();

    private Bestiary() {
    }

    static Chronicle.@Nullable Entry entry(LivingEntity e) {
        return ENTRIES.computeIfAbsent(e.getType(), t -> Optional.ofNullable(Chronicle.about(t))).orElse(null);
    }

    public static int tier(Chronicle.Entry entry, int kills) {
        int tier = 0;
        for (int need : entry.tiers()) if (kills >= need) tier++;
        return Math.min(MOST, tier);
    }

    private static int tier(ServerPlayer player, LivingEntity e) {
        Chronicle.Entry entry = entry(e);
        return entry == null || entry.tiers().isEmpty() ? 0 : tier(entry, Chronicle.of(player).kills().getOrDefault(entry.id(), 0));
    }

    /** One more was counted: something to say if it was the one that was missing. */
    static void counted(ServerPlayer player, Chronicle.Entry entry, int kills) {
        List<Integer> tiers = entry.tiers();
        if (!tiers.contains(kills)) return;
        int tier = tier(entry, kills);
        Payloads.news(player, "bestiary", net.minecraft.network.chat.Component.translatable("gui." + DragonHeroes.ID + ".news.bestiary", entry.title(), "I".repeat(Math.min(3, tier)).replace("III", tier == 4 ? "IV" : "III")), entry.icon(), Chimes.PAGE);
        Dealings.teach(player, "story", 4 + 4 * tier);
    }

    static float given(ServerPlayer player, LivingEntity target) {
        return 1 + tier(player, target) * GIVEN;
    }

    static float taken(ServerPlayer player, @Nullable LivingEntity attacker) {
        return attacker == null ? 1 : 1 - tier(player, attacker) * TAKEN;
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() instanceof Player) return;
        float chance = tier(player, event.getEntity()) * LOOT;
        if (chance > 0) for (ItemEntity drop : event.getDrops()) if (drop.getItem().getMaxStackSize() > 1 && player.getRandom().nextFloat() < chance) drop.getItem().grow(1);
    }
}
