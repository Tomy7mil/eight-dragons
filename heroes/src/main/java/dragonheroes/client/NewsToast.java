package dragonheroes.client;

import dragonheroes.Growth;
import dragonheroes.Payloads;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Something good that the server tells: a talent to choose, a quest that is paid, a weapon that is mastered. */
final class NewsToast implements Toast {
    private final Payloads.News news;
    private final ItemStack icon;
    private Visibility wanted = Visibility.SHOW;

    NewsToast(Payloads.News news) {
        this.news = news;
        this.icon = Growth.thing(news.icon());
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
        return Holder.direct(SoundEvent.createVariableRangeEvent(Identifier.parse(this.news.sound())));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, Font font, long visibleFor) {
        Ui.panel(g, 0, 0, 160, 32, true);
        g.fakeItem(this.icon, 9, 8);
        Ui.small(g, Ui.text("head." + this.news.kind()), 31, 7, Ui.GOLD);
        Ui.fitted(g, this.news.text(), 91, 18, 118, 0xFFFFFFFF);
    }
}
