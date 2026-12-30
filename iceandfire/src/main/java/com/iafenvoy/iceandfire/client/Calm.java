package com.iafenvoy.iceandfire.client;

import net.minecraft.util.Util;

import java.util.function.BooleanSupplier;

/** Whether the small things on the screen are worth looking at. Dragon Heroes decides; without it everything shows as it always did. */
public final class Calm {
    /** everything shows, whatever it is */
    public static BooleanSupplier all = () -> true;
    /** blows have fallen a moment ago */
    public static BooleanSupplier fight = () -> true;

    private Calm() {
    }

    /** How far something has slid into the picture. */
    public static final class Slide {
        private float at;
        private long then = Util.getMillis();

        /** @return 0 for away, 1 for there */
        public float to(boolean there) {
            long now = Util.getMillis();
            float step = Math.min(100, now - this.then) / 260F;
            this.then = now;
            this.at = Math.clamp(this.at + (there || all.getAsBoolean() ? step : -step), 0, 1);
            return this.at * this.at * (3 - 2 * this.at);
        }
    }
}
