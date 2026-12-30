package dragonrelics.gear;

import dragonrelics.DragonRelics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** The power that only legendary gear has. */
public enum Legend {
    STORM(Vein.WEAPON), ECHO(Vein.WEAPON), REAPER(Vein.WEAPON | Vein.BOW), METEOR(Vein.WEAPON), VORTEX(Vein.WEAPON), JUDGE(Vein.WEAPON | Vein.BOW), WINTER(Vein.WEAPON), CRESCENT(Vein.WEAPON), RAIN(Vein.BOW), COMET(Vein.BOW),
    PHOENIX(Vein.ARMOR), BULWARK(Vein.ARMOR | Vein.SHIELD), BRAMBLE(Vein.ARMOR | Vein.SHIELD), SMOKE(Vein.ARMOR), TITAN(Vein.ARMOR), MIDAS(Vein.TOOL), LODE(Vein.TOOL), WELL(Vein.FOCUS);

    public final int on;

    Legend(int on) {
        this.on = on;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("legend." + DragonRelics.ID + "." + this.id());
    }

    public Component description() {
        return Component.translatable("legend." + DragonRelics.ID + "." + this.id() + ".desc");
    }
}
