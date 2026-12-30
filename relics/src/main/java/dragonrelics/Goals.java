package dragonrelics;

import com.iafenvoy.iceandfire.element.DragonElement;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Advancements that no condition of the game can ask for. Their files wait for the trigger "impossible". */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Goals {
    private Goals() {
    }

    public static void reach(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(DragonRelics.id(name));
        if (advancement == null) return;
        var progress = player.getAdvancements().getOrStartProgress(advancement);
        if (!progress.isDone()) for (String criterion : progress.getRemainingCriteria()) player.getAdvancements().award(advancement, criterion);
    }

    public static void upgraded(ServerPlayer player, int level) {
        reach(player, "upgraded");
        if (level == Relic.MAX_LEVEL) reach(player, "perfect");
    }

    public static void tempered(ServerPlayer player, Tier tier) {
        reach(player, "tempered");
        if (tier == Tier.LEGENDARY) reach(player, "legendary_gear");
    }

    /** What is worn, looked at every two seconds. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 7 || Worn.of(player).isEmpty()) return;
        Worn worn = Worn.of(player);
        reach(player, "first_relic");
        int count = 0;
        for (Relic relic : worn.relics()) {
            count++;
            if (relic.tier == Tier.LEGENDARY) reach(player, "legendary");
        }
        if (count >= 8) reach(player, "dressed_up");
        for (DragonElement element : DragonElement.values()) if (worn.pieces(element) >= 4) reach(player, "full_set");
    }
}
