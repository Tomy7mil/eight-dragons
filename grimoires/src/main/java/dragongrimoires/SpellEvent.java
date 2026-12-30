package dragongrimoires;

import dragongrimoires.spell.Inscription;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Lets other mods change what a spell costs and does, and know when one is cast. Only on the server, on the game bus. */
public abstract class SpellEvent extends PlayerEvent {
    private final Inscription inscription;

    protected SpellEvent(ServerPlayer player, Inscription inscription) {
        super(player);
        this.inscription = inscription;
    }

    public ServerPlayer caster() {
        return (ServerPlayer) this.getEntity();
    }

    public Inscription inscription() {
        return this.inscription;
    }

    public School school() {
        return this.inscription.spell().school;
    }

    /** Asked before casting, and for every pulse of a channelled spell. */
    public static final class Prepare extends SpellEvent {
        public float mana, cooldown, power;

        public Prepare(ServerPlayer player, Inscription inscription) {
            super(player, inscription);
            this.mana = inscription.mana();
            this.cooldown = inscription.cooldown();
            this.power = inscription.strength();
        }
    }

    /** The spell came out; for channelled spells, once for every pulse. */
    public static final class Done extends SpellEvent {
        public Done(ServerPlayer player, Inscription inscription) {
            super(player, inscription);
        }
    }
}
