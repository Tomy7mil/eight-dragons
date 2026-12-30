package dragondeep.client;

import dragondeep.DragonDeep;
import dragondeep.item.Tuning;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = DragonDeep.ID, value = Dist.CLIENT)
public final class DeepTooltips {
    private DeepTooltips() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Tuning.tell(event.getItemStack(), event.getToolTip());
    }
}
