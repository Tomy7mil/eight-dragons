package dragonheroes.client;

import com.iafenvoy.iceandfire.client.HubPage;
import dragonheroes.Config;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** What one can choose about what is seen, all in one place. Other mods add theirs. */
public final class Options extends Screen implements HubPage {
    /** @param state what it is now, or null if it only leads somewhere @param next the next choice */
    public record Option(Component name, Component tip, Supplier<Component> state, Runnable next) {
    }

    private static final int WIDE = 186, ROW = 18;
    private static final List<Option> MORE = new ArrayList<>();
    private int left, top, wide, high;

    Options() {
        super(Ui.text("options"));
    }

    /** One more, added while the game starts. */
    public static void add(Option option) {
        MORE.add(option);
    }

    /** Something that is on or off. */
    public static Option toggle(Component name, Component tip, ModConfigSpec.BooleanValue value, Runnable save) {
        return new Option(name, tip, () -> Ui.text(value.get() ? "yes" : "no"), () -> {
            value.set(!value.get());
            save.run();
        });
    }

    /** One of a few. @param state the text for each of them */
    public static <E extends Enum<E>> Option choice(Component name, Component tip, ModConfigSpec.EnumValue<E> value, E[] all, java.util.function.Function<E, Component> state, Runnable save) {
        return new Option(name, tip, () -> state.apply(value.get()), () -> {
            value.set(all[(value.get().ordinal() + 1) % all.length]);
            save.run();
        });
    }

    private static Option own(String key, ModConfigSpec.BooleanValue value) {
        return toggle(Ui.text("option." + key), Ui.text("option." + key + ".tip"), value, Config.SPEC::save);
    }

    private List<Option> all() {
        List<Option> all = new ArrayList<>();
        all.add(new Option(Ui.text("option.quiet"), Ui.text("option.quiet.tip", this.minecraft.options.keyPlayerList.getTranslatedKeyMessage()), () -> Ui.text(Config.QUIET.get() ? "option.quiet.on" : "option.quiet.off"), () -> {
            Config.QUIET.set(!Config.QUIET.get());
            Config.SPEC.save();
        }));
        all.add(new Option(Ui.text("option.tale"), Ui.text("option.tale.tip"), () -> Ui.text("option.tale." + Config.TALE.get()), () -> {
            Config.TALE.set((Config.TALE.get() + 1) % 3);
            Config.SPEC.save();
        }));
        all.add(choice(Ui.text("option.rims"), Ui.text("option.rims.tip"), Config.RIMS, Config.Rim.values(), r -> Ui.text("option.rims." + r.name().toLowerCase(java.util.Locale.ROOT)), Config.SPEC::save));
        all.add(own("party", Config.PARTY));
        all.add(own("counter", Config.COUNTER));
        all.add(own("panel", Config.PANEL));
        if (ClientHeroes.PACKS) all.add(PackLink.buttons());
        all.addAll(MORE);
        return all;
    }

    @Override
    public String hub() {
        return "options";
    }

    @Override
    protected void init() {
        List<Option> all = this.all();
        int rows = Math.ceilDiv(all.size(), 2);
        this.wide = Math.min(this.width - 10, 2 * WIDE + 34);
        this.high = 34 + rows * ROW + 30;
        this.left = (this.width - this.wide) / 2;
        this.top = Math.max(Hub.HIGH + 2, (this.height - this.high) / 2);
        int w = (this.wide - 34) / 2;
        for (int i = 0; i < all.size(); i++) {
            Option option = all.get(i);
            this.addRenderableWidget(new Press(this.left + 14 + i % 2 * (w + 6), this.top + 32 + i / 2 * ROW, w, ROW - 2, option.name, option.next, (g, self, hover) -> {
                Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover);
                Component state = option.state.get();
                float y = self.getY() + self.getHeight() / 2F - 3;
                int side = Math.round(this.font.width(state) * Ui.SMALL);
                Ui.fittedLeft(g, option.name, self.getX() + 8, y, self.getWidth() - 24 - side, hover ? 0xFFFFF0C8 : Ui.PALE);
                Ui.smallRight(g, state, self.getX() + self.getWidth() - 8, y, hover ? 0xFFFFF0C8 : Ui.GOLD);
            }).tip(option.tip));
        }
        int y = this.top + this.high - 24;
        this.addRenderableWidget(new Press(this.left + 14, y, w, 15, Ui.text("option.motion"), () -> HeartsLink.settings(this)));
        this.addRenderableWidget(new Press(this.left + 20 + w, y, w, 15, Ui.text("option.keys"), () -> this.minecraft.gui.setScreen(new KeyBindsScreen(this, this.minecraft.options))));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.left, this.top, this.wide, this.high, false);
        Ui.title(g, this.title, this.width / 2F, this.top + 10, 1.1F, Ui.GOLD);
        Ui.divider(g, this.left + 14, this.top + 23, this.wide - 28);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
