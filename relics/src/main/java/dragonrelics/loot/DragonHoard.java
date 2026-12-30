package dragonrelics.loot;

import dragonrelics.Config;
import dragonrelics.DragonRelics;
import dragonrelics.Tier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/** The dragon of the End has no loot table: when it is gone, a relic falls next to whoever is around. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class DragonHoard {
    private static final int DEATH = 200;

    private DragonHoard() {
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof EnderDragon dragon) || dragon.dragonDeathTime < DEATH || !(event.getLevel() instanceof ServerLevel level) || Config.CREATURE_CHANCE.get() <= 0) return;
        Player near = level.getNearestPlayer(dragon, 200);
        Entity at = near != null ? near : dragon;
        for (Tier tier : level.getRandom().nextFloat() < 0.35F ? new Tier[]{Tier.LEGENDARY, Tier.EPIC} : new Tier[]{Tier.EPIC, Tier.RARE})
            level.getServer().reloadableRegistries().getLootTable(RelicLootModifier.table(tier)).getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY), stack -> {
                ItemEntity item = new ItemEntity(level, at.getX(), at.getY() + 1, at.getZ(), stack);
                item.setGlowingTag(true);
                item.setUnlimitedLifetime();
                level.addFreshEntity(item);
            });
    }
}
