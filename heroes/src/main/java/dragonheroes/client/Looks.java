package dragonheroes.client;

import dragonheroes.Hero;
import dragonheroes.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** The look that somebody has right now, or null for none. While the own hero is being made, the one on the screen counts for the picture there. */
public final class Looks {
    /** set only while a screen draws its picture of the player */
    @Nullable
    public static Look preview;

    private Looks() {
    }

    @Nullable
    public static Look of(Avatar avatar) {
        if (preview != null && avatar == Minecraft.getInstance().player) return preview;
        if (!(avatar instanceof Player player)) return null;
        Hero hero = Hero.of(player);
        return hero.born() ? hero.look() : null;
    }
}
