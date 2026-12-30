package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Age;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** What a child is up to, for whoever looks at it: see {@link dragonrealms.people.Report}. */
public final class Doings {
    private Doings() {
    }

    @Nullable
    public static Component of(Child who) {
        String what = who.isSleeping() ? "sleep" : who.age() == Age.BABY ? who.isPassenger() ? "arms" : "baby" : who.games.walks() ? "walk" : who.act() == Act.HOLD_HANDS ? "walk" : switch (who.act()) {
            case PLAY -> "play";
            case READ -> "read";
            case CROUCH -> "crouch";
            case CARVE -> "carve";
            case LEAN -> "lean";
            case LOOK -> "look";
            case SIT, EAT, DRINK -> "eat";
            default -> "about";
        };
        return Component.translatable("doing.dragon_realms.kid." + what);
    }
}
