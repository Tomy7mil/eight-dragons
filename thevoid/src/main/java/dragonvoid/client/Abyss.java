package dragonvoid.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;

/** Nothing, until one is there. */
final class Abyss extends LevelLoadingScreen {
    Abyss(LevelLoadTracker tracker, Reason reason) {
        super(tracker, reason);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0xFF000000);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
    }
}
