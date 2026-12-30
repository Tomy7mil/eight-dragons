package org.xiyu.spartanweaponryunofficial.data;

import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.xiyu.spartanweaponryunofficial.data.loot.ModBlockLoot;
import org.xiyu.spartanweaponryunofficial.data.loot.ModChestLoot;

import java.util.List;
import java.util.Set;

/**
 * 26.4: loot tables are a datapack registry; this provider is a {@link net.minecraft.core.registries.SingleRegistryBootstrap}
 * for {@link net.minecraft.core.registries.Registries#LOOT_TABLE}, added in DataGenEventHandler during
 * {@link net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent}.
 */
public class ModLootTablesProvider extends LootTableProvider {
    public static final LootTableProvider.SubProviderEntry BLOCK_LOOT = new LootTableProvider.SubProviderEntry(ModBlockLoot::new, LootContextParamSets.BLOCK);
    public static final LootTableProvider.SubProviderEntry CHEST_LOOT = new LootTableProvider.SubProviderEntry(ModChestLoot::new, LootContextParamSets.CHEST);

    public ModLootTablesProvider() {
        super(Set.of(), List.of(BLOCK_LOOT, CHEST_LOOT));
    }
}
