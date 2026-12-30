package dragonheroes.client;

import dragonheroes.Look;
import dragonheroes.Race;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Shape and colours of a lineage: the same in the first screen and in the sheet. */
final class Picker {
    static final int WIDTH = 116;

    private Picker() {
    }

    static List<AbstractWidget> widgets(int x, int y, Supplier<Look> look, Consumer<Look> change, List<Runnable> drawings) {
        List<AbstractWidget> all = new ArrayList<>();
        Race race = look.get().race();
        for (int i = 0; i < Race.SHAPES; i++) {
            int shape = i;
            String key = "race.dragon_heroes." + race.id() + ".shape." + i;
            Component name = Language.getInstance().has(key) ? Component.translatable(key) : Component.empty().append(Ui.text("shape")).append(" " + (i + 1));
            all.add(new Press(x, y + 10 + i * 19, WIDTH, 17, name, () -> change.accept(look.get().with(shape, look.get().main(), look.get().accent()))).chosen(() -> look.get().shape() == shape));
        }
        for (int i = 0; i < race.mains.length; i++) {
            int main = i;
            all.add(swatch(x + 2 + i % 4 * 29, y + 82 + i / 4 * 15, 25, race.mains[i], () -> change.accept(look.get().with(look.get().shape(), main, look.get().accent()))).chosen(() -> look.get().main() == main));
        }
        for (int i = 0; i < race.accents.length; i++) {
            int accent = i;
            all.add(swatch(x + 2 + i * 19, y + 126, 16, race.accents[i], () -> change.accept(look.get().with(look.get().shape(), look.get().main(), accent))).chosen(() -> look.get().accent() == accent));
        }
        int half = 0;
        if (dragonheroes.client.body.Silhouette.possible()) {
            half = 70;
            Press figure = new Press(x, y + 144, half - 2, 16, figure(look.get()), () -> change.accept(look.get().withFigure(look.get().figure() + 1))) {
                @Override
                public Component getMessage() {
                    return figure(look.get());
                }
            };
            all.add(figure);
        }
        all.add(new Press(x + half, y + 144, WIDTH - half, 16, Ui.text("random"), () -> {
            RandomSource dice = RandomSource.create();
            change.accept(look.get().with(dice.nextInt(Race.SHAPES), dice.nextInt(race.mains.length), dice.nextInt(race.accents.length)));
        }));
        return all;
    }

    private static Component figure(Look look) {
        return Ui.text("figure", Ui.text("figure." + look.figure()));
    }

    /** The words between them. */
    static void labels(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y) {
        Ui.small(g, Ui.text("shape"), x + 2, y + 1, Ui.GOLD);
        Ui.small(g, Ui.text("main"), x + 2, y + 73, Ui.GOLD);
        Ui.small(g, Ui.text("accent"), x + 2, y + 117, Ui.GOLD);
    }

    private static Press swatch(int x, int y, int w, int color, Runnable action) {
        return new Press(x, y, w, 12, Component.empty(), action, (g, self, hover) -> {
            boolean on = self.chosen.getAsBoolean();
            int x0 = self.getX(), y0 = self.getY(), x1 = x0 + self.getWidth(), y1 = y0 + self.getHeight();
            g.fill(x0, y0, x1, y1, on ? 0xFFFFE8A8 : hover ? 0xFFC8A060 : 0xFF4A3A24);
            g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF100C0C);
            g.fillGradient(x0 + 2, y0 + 2, x1 - 2, y1 - 2, 0xFF000000 | Ui.mix(color, 0xFFFFFF, 0.18F), 0xFF000000 | Ui.mix(color, 0, 0.22F));
        });
    }
}
