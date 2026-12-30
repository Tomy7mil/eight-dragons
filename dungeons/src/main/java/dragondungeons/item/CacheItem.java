package dragondungeons.item;

import dragondungeons.DragonDungeons;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import olympus.Theme;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** A casket of shards: a relic or a scroll of its worth. */
public class CacheItem extends TipItem {
    private final String tier;

    public CacheItem(Properties properties, String tier) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        LootParams params = new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, player.position()).withParameter(LootContextParams.THIS_ENTITY, player).withLuck(player.getLuck()).create(LootContextParamSets.CHEST);
        for (ItemStack loot : server.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, DragonDungeons.id("cache/" + this.tier))).getRandomItems(params))
            player.getInventory().placeItemBackInInventory(loot, net.minecraft.util.Prediction.SERVER_ONLY);
        Payloads.fx(server, FxKind.IMPACT, Theme.GOLD, player.getEyePosition().add(player.getLookAngle()), 1.2F, 16);
        level.playSound(null, player.blockPosition(), SoundEvents.VAULT_EJECT_ITEM, SoundSource.PLAYERS, 1, 1);
        player.getItemInHand(hand).consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
