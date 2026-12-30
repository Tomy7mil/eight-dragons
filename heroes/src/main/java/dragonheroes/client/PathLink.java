package dragonheroes.client;

import dragonskills.client.SkillScreen;
import net.minecraft.client.Minecraft;

/** Only loaded with Path of the Dragon. */
final class PathLink {
    private PathLink() {
    }

    /** Ores through the rock for a while. */
    static void sense(int radius, int ticks) {
        dragonskills.client.ClientSkills.sense(radius, ticks);
    }

    static void open() {
        Minecraft.getInstance().gui.setScreen(new SkillScreen());
    }
}
