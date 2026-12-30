package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;

/** The scholar gets more out of every orb. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class MageOrbs {
    private MageOrbs() {
    }

    @SubscribeEvent
    public static void onOrb(PlayerXpEvent.PickupXp event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Skill.SCHOLAR.has(player)) return;
        float more = event.getOrb().getValue() * Skill.SCHOLAR.percent(player);
        int whole = (int) more + (player.getRandom().nextFloat() < more % 1 ? 1 : 0);
        if (whole > 0) player.giveExperiencePoints(whole);
    }
}
