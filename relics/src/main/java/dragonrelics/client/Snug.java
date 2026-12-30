package dragonrelics.client;

import org.joml.Vector3f;

/**
 * Lays a relic close on what is under it. Sculpts are carved around a bare limb of the game. The part of them that is as wide as the limb is stretched to the size of what is worn there now, and
 * what stands out from it keeps only a part of its thickness: so a bracelet over a sleeve is a bit wider than the sleeve, and no tray.
 *
 * @param from   the middle of the limb of the sculpt; to: that of the limb it is on, in units of the model
 * @param baseX  half of the limb of the sculpt
 * @param wide   half of what is under it now
 * @param thick  how much of what stands out is left
 * @param around the height that stays where it is when all grows or shrinks by tall: the middle of the head, or the wrist
 */
record Snug(float from, float to, float baseX, float baseZ, float wide, float deep, float thick, float around, float tall) {
    /** so much air is between a relic and what it lies on */
    static final float AIR = 0.04F;

    static float middle(Sculpt.Bone bone) {
        return switch (bone) {
            case RIGHT_ARM -> -1;
            case LEFT_ARM -> 1;
            default -> 0;
        };
    }

    /** @param under what is worn there, nothing on a bare limb; sleeve: whether that is armour, which is as wide on thin arms as on others; slim: whether the arms are of the thin kind */
    static Snug on(Sculpt.Bone bone, Under.Size under, boolean sleeve, boolean slim, float bare, float covered) {
        float middle = middle(bone);
        boolean arm = middle != 0, thin = arm && slim;
        return switch (bone) {
            case HEAD -> {
                boolean on = under.x() > 4;
                float size = on ? under.x() : 4;
                yield new Snug(0, 0, 4, 4, size, on ? Math.max(4, under.z()) : 4, on ? covered : bare, -4, size / 4);
            }
            case BODY -> new Snug(0, 0, 4, 2, Math.max(4, under.x()), Math.max(2, under.z()), under.z() > 2 ? covered : bare, 0, 1);
            default -> {
                float skin = thin ? 1.5F : 2;
                boolean on = under.x() > skin;
                yield new Snug(middle, thin && !sleeve ? middle * 0.5F : middle, 2, 2, on ? under.x() : skin, on ? Math.max(2, under.z()) : 2, on ? covered : bare, 0, 1);
            }
        };
    }

    /** Whether it lies on a sleeve of armour on a thin arm: then its middle is that of a broad one. */
    boolean sleeve(boolean slim) {
        return slim && this.from != 0 && this.to == this.from && this.wide > 2;
    }

    /** The same, but lower: the end at the wrist stays where it is. */
    Snug low(float wrist, float share) {
        return new Snug(this.from, this.to, this.baseX, this.baseZ, this.wide, this.deep, this.thick, wrist, share);
    }

    /** The height in the sculpt that ends up at this one. */
    float before(float height) {
        return this.around + (height - this.around) / this.tall;
    }

    private static float lay(float distance, float base, float under, float thick) {
        float size = Math.abs(distance), out = size <= base ? size * (under + AIR) / base : under + AIR + (size - base) * thick;
        return Math.copySign(out, distance);
    }

    /** @param point in blocks, in the space of the limb */
    void lay(Vector3f point) {
        point.mul(16);
        point.x = this.to + lay(point.x - this.from, this.baseX, this.wide, this.thick);
        point.z = lay(point.z, this.baseZ, this.deep, this.thick);
        if (this.tall != 1) point.y = this.around + (point.y - this.around) * this.tall;
        point.div(16);
    }

    /** What is under something that is worn over this one. */
    Under.Size outside(Under.Size raw) {
        return new Under.Size(Math.abs(lay(raw.x(), this.baseX, this.wide, this.thick)), Math.abs(lay(raw.z(), this.baseZ, this.deep, this.thick)));
    }
}
