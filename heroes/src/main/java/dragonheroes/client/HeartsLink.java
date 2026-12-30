package dragonheroes.client;

import dragonheroes.Levels;
import net.minecraft.network.chat.Component;

/** The level of a monster in front of its hearts, in the colour of its rim. */
final class HeartsLink {
    private HeartsLink() {
    }

    /** How one moves and what the hands do: a screen of its own, with a mirror. */
    static void settings(net.minecraft.client.gui.screens.Screen back) {
        dragonmotion.client.SettingsScreen.open(back);
    }

    static void link() {
        dragonmotion.client.Hearts.before = mob -> {
            int level = Levels.of(mob);
            return level == 0 ? null : Component.translatable("hearts.dragon_heroes.level", level).withColor(Levels.color(level));
        };
    }
}
