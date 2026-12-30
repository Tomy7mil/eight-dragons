package dragonrealms.realm;

import dragonrealms.DragonRealms;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** What somebody does for a living. */
public enum Job {
    FARMER(false), COOK(false), MERCHANT(false), SMITH(false), MINER(false), MAGE(false), TAMER(false), HUNTER(false),
    /** of the temple of the place: priest, cultist or druid, as its faith says */
    PRIEST(false),
    /** the one who rules */
    LORD(false),
    /** begs by day; buys what others have stolen by night */
    BEGGAR(false),
    /** walks the streets, stands at gates and on walls */
    GUARD(true),
    /** the elite of the faith: crusader or hell knight */
    KNIGHT(true);

    /** whether they fight instead of running away */
    public final boolean fights;

    Job(boolean fights) {
        this.fights = fights;
    }

    public String id() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    public static Job byId(String id) {
        for (Job job : values()) if (job.id().equals(id)) return job;
        return FARMER;
    }

    public MutableComponent title() {
        return Component.translatable("job." + DragonRealms.ID + "." + this.id());
    }
}
