package dragongrimoires.spell;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.School;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.List;

/**
 * One spell.
 *
 * @param mana     cost, or cost of every pulse for channelled spells
 * @param castTime ticks of the casting animation before the effect; for channelled spells, before the first pulse
 * @param channel  0, or ticks between pulses while the button is held
 */
public final class Spell {
    /** what the caster's body does while casting */
    public enum Pose {THRUST, CHANNEL, SKY, SLAM}

    @FunctionalInterface
    public interface Action {
        /** @return false if there was nothing to cast it on: no mana is spent and no cooldown starts */
        boolean cast(ServerPlayer caster, float power);
    }

    public final String id;
    public final School school;
    public final int mana, castTime, cooldown, channel;
    public final Pose pose;
    final Action action;

    Spell(String id, School school, int mana, int castTime, int cooldown, int channel, Pose pose, Action action) {
        this.id = id;
        this.school = school;
        this.mana = mana;
        this.castTime = castTime;
        this.cooldown = cooldown;
        this.channel = channel;
        this.pose = pose;
        this.action = action;
    }

    /** For other mods: does what the spell does, at once and for nothing. */
    public boolean cast(ServerPlayer caster, float power) {
        return this.action.cast(caster, power);
    }

    private boolean multi, lasting;

    /** several of it can come out at the same time, side by side */
    Spell multi() {
        this.multi = true;
        return this;
    }

    /** leaves something that lasts */
    Spell lasting() {
        this.lasting = true;
        return this;
    }

    /** the runes that make sense on it */
    public List<Rune> runes() {
        return Arrays.stream(Rune.values()).filter(r -> switch (r) {
            case TWIN, TRIPLE -> this.multi;
            case LASTING -> this.lasting;
            case READY -> this.cooldown > 40;
            case ECHO, SWIFT -> this.channel == 0;
            default -> true;
        }).toList();
    }

    /** 1 novice, 2 adept, 3 master, 4 legendary */
    public int rank() {
        return this.mana <= 22 ? 1 : this.mana <= 40 ? 2 : this.mana < 70 ? 3 : 4;
    }

    public Component title() {
        return Component.translatable("spell." + DragonGrimoires.ID + "." + this.id).withStyle(this.school.format);
    }

    public Component description() {
        return Component.translatable("spell." + DragonGrimoires.ID + "." + this.id + ".desc");
    }

    public Identifier icon() {
        return DragonGrimoires.id("textures/gui/spell/" + this.id + ".png");
    }
}
