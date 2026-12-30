package dragonskills;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.jspecify.annotations.Nullable;

/** Somebody is about to learn something. Others may make it more or less. */
public class XpEvent extends PlayerEvent {
    @Nullable
    private final String kind;
    private float amount;
    private final int count;

    public XpEvent(ServerPlayer player, @Nullable String kind, float amount, int count) {
        super(player);
        this.kind = kind;
        this.amount = amount;
        this.count = count;
    }

    /** How many of them were done at once: ingots out of a furnace, for example. */
    public int count() {
        return this.count;
    }

    /** What it comes from: the name of a {@link Lesson}, "kill" with the name of the creature after it, a word of another mod, or null for a big one. */
    @Nullable
    public String kind() {
        return this.kind;
    }

    public float amount() {
        return this.amount;
    }

    public void setAmount(float amount) {
        this.amount = amount;
    }
}
