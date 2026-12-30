package dragonrealms.crime;

import dragonrealms.DragonRealms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** What is not allowed, what the guards ask for it in emeralds, and how much worse the place thinks of who did it. */
public enum Crime {
    TRESPASS(4, 6), THEFT(2, 8), PICKPOCKET(4, 7), ASSAULT(8, 15), MURDER(40, 45);

    public final int bounty, shame;

    Crime(int bounty, int shame) {
        this.bounty = bounty;
        this.shame = shame;
    }

    public MutableComponent title() {
        return Component.translatable("crime." + DragonRealms.ID + "." + this.name().toLowerCase(Locale.ROOT));
    }
}
