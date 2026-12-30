package dragonheroes.client;

import dragonheroes.Chronicle;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/** Something new has been written. */
final class ChronicleToast implements Toast {
    private final Chronicle.Entry entry;
    private Visibility wanted = Visibility.SHOW;

    ChronicleToast(Chronicle.Entry entry) {
        this.entry = entry;
    }

    @Override
    public Visibility getWantedVisibility() {
        return this.wanted;
    }

    @Override
    public void update(ToastManager manager, long visibleFor) {
        this.wanted = visibleFor >= 4000 * manager.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    @Nullable
    public Holder<SoundEvent> getSoundEvent() {
        return Holder.direct(dragonheroes.Chimes.PAGE);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, Font font, long visibleFor) {
        Ui.panel(g, 0, 0, 160, 32, true);
        g.fakeItem(this.entry.stack(), 9, 8);
        Ui.small(g, Ui.text("chronicle.new"), 31, 7, Ui.GOLD);
        if (this.entry.runes() > 0) Ui.smallRight(g, Component.literal("+" + this.entry.runes()), 151, 7, 0xFFFFE08A);
        Ui.fitted(g, this.entry.title(), 91, 18, 118, 0xFFFFFFFF);
    }
}
