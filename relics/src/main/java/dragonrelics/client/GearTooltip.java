package dragonrelics.client;

import dragonrelics.DragonRelics;
import dragonrelics.Tier;
import dragonrelics.gear.Gear;
import dragonrelics.gear.House;
import dragonrelics.gear.Temper;
import dragonrelics.gear.Vein;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

/** What tempered gear says about itself, and the light over it when it lies on the floor. */
@EventBusSubscriber(modid = DragonRelics.ID, value = Dist.CLIENT)
public final class GearTooltip {
    private GearTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!(Gear.of(stack) instanceof Temper temper) || event.getToolTip().isEmpty()) return;
        List<Component> lines = new ArrayList<>();
        lines.add(temper.tier().title().append(Component.literal("  ")).append(temper.tier().ordinal() < Tier.EPIC.ordinal() ? Component.empty() : stack.getItem().getName(stack).copy().withStyle(ChatFormatting.GRAY)));
        for (Vein vein : temper.veins()) {
            lines.add(Component.literal(" ").append(vein.text(temper.strength())));
            // the game would tell it a second time further down
            String again = vein.plain(temper.strength());
            for (int i = 1; again != null && i < event.getToolTip().size(); i++) if (event.getToolTip().get(i).getString().trim().equals(again)) {
                event.getToolTip().remove(i);
                break;
            }
        }
        temper.legend().ifPresent(legend -> {
            lines.add(Component.literal("✦ ").append(legend.title()).withStyle(Style.EMPTY.withColor(Tier.LEGENDARY.color)));
            for (String line : dragonrelics.RelicItem.wrap(legend.description().getString())) lines.add(Component.literal("  " + line).withStyle(Style.EMPTY.withColor(0xE8CFA0)));
        });
        temper.house().ifPresent(house -> {
            int worn = event.getEntity() == null ? 0 : house.worn(event.getEntity());
            lines.add(Component.translatable("tooltip." + DragonRelics.ID + ".house", house.title().withStyle(Style.EMPTY.withColor(house.color)), Math.min(4, worn), 4).withStyle(ChatFormatting.GRAY));
            for (int pieces = 2; pieces <= 4; pieces += 2)
                lines.add(Component.literal(" (" + pieces + ") ").append(house.bonus(pieces)).withStyle(worn >= pieces ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        });
        event.getToolTip().addAll(1, lines);
    }

    /** Rare finds shine from afar: the rarer, the higher. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.player.tickCount % 3 != 0) return;
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof ItemEntity item && item.distanceToSqr(mc.player) < 40 * 40 && Gear.of(item.getItem()) instanceof Temper t && t.tier().ordinal() >= Tier.RARE.ordinal()) {
                double high = t.tier() == Tier.LEGENDARY ? 3.2 : t.tier() == Tier.EPIC ? 1.8 : 0.9;
                for (int i = 0; i < t.tier().ordinal(); i++)
                    mc.level.addParticle(new DustParticleOptions(t.tier().color, 0.7F), item.getX() + (mc.level.getRandom().nextDouble() - 0.5) * 0.16, item.getY() + 0.3 + mc.level.getRandom().nextDouble() * high, item.getZ() + (mc.level.getRandom().nextDouble() - 0.5) * 0.16, 0, 0.02, 0);
            }
    }
}
