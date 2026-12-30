package dragonarsenal;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** What these things say about themselves. The first line is always told, the others while Shift is held (that is done by the heroes). */
@EventBusSubscriber(modid = DragonArsenal.ID)
public final class Words {
    private Words() {
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("tooltip." + DragonArsenal.ID + "." + key, values);
    }

    /** a number without zeros that say nothing: 2.5, 3 */
    private static String percent(double amount) {
        double v = Math.round(amount * 1000) / 10.0;
        return v == Math.rint(v) ? Integer.toString((int) v) : String.format(Locale.ROOT, "%.1f", v);
    }

    private static Component line(boolean active, MutableComponent text) {
        return Component.literal(" ").append(text).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTooltip(ItemTooltipEvent event) {
        List<Component> lines = new ArrayList<>();
        switch (event.getItemStack().getItem()) {
            case LightItem item -> {
                int worn = event.getEntity() == null ? 0 : Blows.light(event.getEntity());
                boolean full = worn == 4;
                lines.add(text("light", percent(item.suit().quick()), percent(item.suit().strong())).withStyle(ChatFormatting.GRAY));
                lines.add(text("set", worn, 4).withStyle(full ? ChatFormatting.WHITE : ChatFormatting.GRAY));
                lines.add(line(full, text("set.rhythm", percent(Blows.BEAT), percent(Blows.BEAT * Blows.BEATS))));
                lines.add(line(full, text("set.fall", percent(Blows.FALL))));
            }
            case ArcherItem item -> {
                int worn = event.getEntity() == null ? 0 : Bows.worn(event.getEntity());
                boolean full = worn == 4;
                lines.add(text("archer", percent(item.suit().strong()), percent(item.suit().quick())).withStyle(ChatFormatting.GRAY));
                lines.add(text("archer_set", worn, 4).withStyle(full ? ChatFormatting.WHITE : ChatFormatting.GRAY));
                lines.add(line(full, text("archer_set.stride")));
                lines.add(line(full, text("archer_set.spared", Bows.SPARED)));
            }
            case GuardItem item -> {
                Guard guard = item.guard;
                String kind = guard.kind().name().toLowerCase(Locale.ROOT);
                lines.add(text(kind).withStyle(ChatFormatting.GRAY));
                switch (guard.kind()) {
                    case TOWER -> lines.add(line(true, text("tower.more")));
                    case BUCKLER -> lines.add(line(true, text("buckler.more", percent(Blows.SWIFT))));
                    case WARD -> {
                        lines.add(line(true, text("ward.more", (int) Blows.PRICE)));
                        lines.add(line(true, text("ward.wand")));
                    }
                }
                if (guard.element() != null) lines.add(line(true, text("shelter", percent(guard.grade().shelter), Component.translatable("element.iceandfire." + guard.element().id()))));
            }
            default -> {
                return;
            }
        }
        event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
    }
}
