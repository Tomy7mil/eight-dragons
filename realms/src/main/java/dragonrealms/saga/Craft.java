package dragonrealms.saga;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

/** What people get better at by doing it. Each one is a branch of their tree. New ones only at the end: saves count on the names, packets on the order. */
public enum Craft {
    BLADE(0xF0624A, true), SHIELD(0x8FB4DC, true), BOW(0xE8C24A, true), MAGIC(0xA88CFF, true), FAITH(0xFFE9A8, true), SHADOW(0x4FC890, true),
    MINING(0x58BCE4, false), WOOD(0xA8794A, false), LAND(0x8CC850, false), FORGE(0xF08A3C, false), TRADE(0xF2D27A, false), ROAD(0xD8A8C8, false);

    public final int color;
    /** a way of fighting; the others are work */
    public final boolean fights;

    Craft(int color, boolean fights) {
        this.color = color;
        this.fights = fights;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public MutableComponent title() {
        return Component.translatable("craft.dragon_realms." + this.id());
    }

    public static Craft byId(String id) {
        for (Craft c : values()) if (c.id().equals(id)) return c;
        return BLADE;
    }
}
