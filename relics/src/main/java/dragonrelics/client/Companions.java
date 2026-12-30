package dragonrelics.client;

import com.iafenvoy.iceandfire.element.DragonElement;
import dragonrelics.Aura;
import dragonrelics.ModContent;
import dragonrelics.Relic;
import dragonrelics.Worn;
import dragonrelics.client.Painter.Tex;
import dragonrelics.effect.Power;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Everything that floats around whoever wears relics: spirits of the sets, souls, swords, the pixie and shields. */
final class Companions {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private Companions() {
    }

    static void draw(Painter p, LivingEntity player, boolean firstPerson) {
        if (player.isInvisible() || player.isSpectator() || !player.isAlive()) return;
        Worn worn = Worn.of(player);
        Aura aura = player.getData(ModContent.AURA);
        if (worn.isEmpty() && aura.equals(Aura.NONE)) return;
        float time = player.tickCount + p.partial;
        Vec3 feet = player.getPosition(p.partial), middle = feet.add(0, player.getBbHeight() * 0.6, 0);

        int guests = aura.souls() + (worn.shows(Relic.PIXIE_LAMP) ? 1 : 0);
        for (DragonElement element : DragonElement.values()) if (worn.pieces(element) >= 4) guests++;
        int place = 0;
        // further away from the own eyes, or they would hide a fight
        float far = firstPerson ? 2.1F : 1;
        for (DragonElement element : DragonElement.values()) if (worn.pieces(element) >= 4) spirit(p, orbit(middle, time, place++, guests, 1.15F * far, 0.55F), element, time);
        if (worn.shows(Relic.PIXIE_LAMP)) pixie(p, orbit(middle, time * 1.3F, place++, guests, 0.95F * far, 0.6F), time);
        for (int i = 0; i < aura.souls(); i++) soul(p, orbit(middle, time * 1.1F, place++, guests, 1.05F * far, 0.35F), time + i * 9);
        for (int i = 0; i < aura.swords(); i++) sword(p, middle, time, i, aura.swords());

        // these would cover the whole view from the inside
        if (aura.has(Aura.BUBBLE) && worn.shows(Relic.WATER_BRACELET) && !firstPerson) p.bubble(feet.add(0, 0.95, 0), 0.8F + Mth.sin(time * 0.08F) * 0.02F, 1.15F, time * 0.01F, 0x4AB4FF, 0.34F);
        if (aura.has(Aura.CHARGED)) for (int i = 0; i < 3; i++) {
            long seed = (long) (time / 2) * 13 + i * 7;
            float a = seed * 1.7F, h = (seed % 5) / 5F * 1.6F + 0.2F;
            Vec3 at = feet.add(Mth.cos(a) * 0.5, h, Mth.sin(a) * 0.5);
            p.bolt(at, at.add(Mth.cos(a + 1.4F) * 0.5, 0.4, Mth.sin(a + 1.4F) * 0.5), 0.13F, 0x9A48FF, 0xEBD8FF, 0.9F, seed, 0);
        }
        if (aura.has(Aura.STONE)) for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + time * 0.02F;
            Vec3 at = feet.add(Mth.cos(a) * 0.85, 0.5 + 0.5 * (i % 3) + Mth.sin(time * 0.05F + i) * 0.05, Mth.sin(a) * 0.85);
            p.crystal(Tex.ROCK, at, UP, 0.34F, 0.13F, a, 5, 0xFFFFFF, 1);
            p.glow(at.add(0, 0.15, 0), 0.25F, 0xFFB45A, 0.35F);
        }
        if (aura.has(Aura.FRENZY) && !firstPerson) {
            p.glow(middle, 1.5F + Mth.sin(time * 0.5F) * 0.15F, 0xD0142C, 0.4F);
            p.disc(Tex.SIGIL, feet.add(0, 0.04, 0), UP, 1, time * 0.08F, 0xE0203A, 0.8F);
        }
        if (worn.shows(Relic.DREAD_CROWN) && !firstPerson) p.glow(feet.add(0, player.getBbHeight() + 0.12, 0), 0.4F, 0x58C8FF, 0.25F + 0.1F * Mth.sin(time * 0.1F));
    }

    private static Vec3 orbit(Vec3 centre, float time, int i, int n, float radius, float height) {
        float a = time * 0.045F + i * Mth.TWO_PI / Math.max(1, n);
        return centre.add(Mth.cos(a) * radius, height * 0.5 + Mth.sin(time * 0.09F + i * 1.7F) * 0.16, Mth.sin(a) * radius);
    }

    private static void spirit(Painter p, Vec3 at, DragonElement element, float time) {
        int color = Power.color(element), core = Power.core(element);
        p.glow(at, 0.55F, color, 0.5F);
        for (int i = 1; i < 5; i++) p.sprite(Tex.SPARK, at.add(Mth.sin(time * 0.2F + i) * 0.12, -i * 0.05 + 0.05, Mth.cos(time * 0.17F + i * 2) * 0.12), 0.09F, time * 0.1F + i, core, 0.8F - i * 0.13F);
        p.sprite(Tex.spirit(element.ordinal()), at, 0.25F + Mth.sin(time * 0.15F) * 0.015F, Mth.sin(time * 0.07F) * 0.12F, 0xFFFFFF, 1);
    }

    private static void soul(Painter p, Vec3 at, float time) {
        p.glow(at, 0.42F, 0x38E0C8, 0.55F);
        for (int i = 1; i < 4; i++) p.sprite(Tex.PUFF, at.add(Mth.sin(time * 0.15F + i) * 0.05, -i * 0.11, 0), 0.13F - i * 0.025F, i, 0x7CF0DC, 0.5F - i * 0.12F);
        p.sprite(Tex.SOUL, at, 0.19F, Mth.sin(time * 0.1F) * 0.2F, 0xFFFFFF, 0.95F);
    }

    private static void pixie(Painter p, Vec3 at, float time) {
        float flap = 0.55F + 0.45F * Math.abs(Mth.sin(time * 1.3F));
        p.glow(at, 0.5F, 0xFF7ACB, 0.5F + 0.1F * Mth.sin(time * 0.2F));
        Vec3 aside = p.right.scale(0.24 * flap), high = p.up.scale(0.2);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 tip = at.add(aside.scale(s));
            p.quad(Tex.WING, at.add(high), tip.add(high), tip.subtract(high), at.subtract(high), 0, 0, 1, 1, Painter.argb(0xFFD8F4, 0.85F), Painter.argb(0xFFB0E8, 0.7F));
        }
        p.sprite(Tex.PIXIE, at, 0.16F, Mth.sin(time * 0.12F) * 0.15F, 0xFFFFFF, 1);
        for (int i = 0; i < 5; i++) {
            float s = (time * 0.04F + i * 0.2F) % 1;
            p.sprite(Tex.SPARK, at.add(Mth.sin(i * 2.4F) * 0.12, -s * 0.6, Mth.cos(i * 2.4F) * 0.12), 0.06F, i + time * 0.1F, 0xFFC8EE, 1 - s);
        }
    }

    /** Swords that point outwards and turn around their master. */
    private static void sword(Painter p, Vec3 middle, float time, int i, int n) {
        float a = time * 0.09F + i * Mth.TWO_PI / n;
        Vec3 way = new Vec3(Mth.cos(a), 0, Mth.sin(a)), at = middle.add(way.scale(1.25)).add(0, 0.15 + Mth.sin(time * 0.1F + i) * 0.1, 0), blade = UP.scale(-0.75).add(way.scale(0.35)).add(way.yRot(1.57F).scale(0.35)).normalize();
        p.strip(Tex.SWORD, at.subtract(blade.scale(0.45)), at.add(blade.scale(0.55)), 0.17F, 0.17F, 1, 0, Painter.argb(0xFFFFFF, 0.95F), Painter.argb(0xFFFFFF, 0.95F));
        p.glow(at, 0.55F, 0x58C8FF, 0.35F);
        p.beam(at.subtract(way.yRot(-1.57F).scale(-0.7)), at, 0.02F, 0.1F, 0x58C8FF, 0, 0.35F);
    }
}
