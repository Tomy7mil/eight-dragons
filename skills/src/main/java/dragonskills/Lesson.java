package dragonskills;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Everything that teaches. The experience goes to the one path that everybody walks; the branches only say where each thing belongs, for the list on the screen.
 * The same thing over and over is worth little: beyond {@link #enough} within ten minutes only a part of it counts.
 */
public enum Lesson {
    KILL(120, Branch.WARRIOR, Branch.ARCHER, Branch.ROGUE), BOSS(9999, Branch.WARRIOR), HURT(25, Branch.WARRIOR), BLOCK(25, Branch.WARRIOR), SEAL(9999, Branch.WARRIOR),
    CAST(100, Branch.MAGE), SPELL_KILL(60, Branch.MAGE), ENCHANT(60, Branch.MAGE), SORCERY(60, Branch.MAGE), BREW(50, Branch.MAGE, Branch.COOK),
    SMELT(90, Branch.SMITH), CRAFT(120, Branch.SMITH), ANVIL(50, Branch.SMITH), DRAGONSTEEL(400, Branch.SMITH), ALTAR(80, Branch.SMITH),
    MINE(140, Branch.MINER), DIG(25, Branch.MINER), BUILD(25, Branch.MINER), TREASURE(40, Branch.MINER),
    COOK(90, Branch.COOK), HARVEST(70, Branch.COOK), FISH(80, Branch.COOK), HONEY(30, Branch.COOK), TASTE(9999, Branch.COOK),
    TAME(120, Branch.TAMER), BREED(50, Branch.TAMER), HATCH(9999, Branch.TAMER), TEND(30, Branch.TAMER), RIDE(25, Branch.TAMER), PET_KILL(80, Branch.TAMER),
    FAR_SHOT(50, Branch.ARCHER), SKY_SHOT(50, Branch.ARCHER), TARGET(15, Branch.ARCHER),
    STEAL(50, Branch.ROGUE), SNEAK(50, Branch.ROGUE), STEALTH(80, Branch.ROGUE), ROAM(25, Branch.ROGUE), EXPLORE(9999, Branch.ROGUE, Branch.CHARISMA),
    TRADE(80, Branch.CHARISMA), ERRAND(9999, Branch.CHARISMA), STORY(9999, Branch.CHARISMA), TALK(30, Branch.CHARISMA), SLEEP(25, Branch.CHARISMA), COMPANION(80, Branch.CHARISMA), BEFRIEND(120, Branch.CHARISMA), WED(9999), RAISE(9999, Branch.CHARISMA),
    DEED(9999, Branch.CHARISMA), GESTA(9999, Branch.CHARISMA);

    final float enough;
    private final List<Branch> branches;

    Lesson(float enough, Branch... branches) {
        this.enough = enough;
        this.branches = List.of(branches);
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** @param kind may have more words after the first one: "kill entity.minecraft.zombie" */
    @Nullable
    public static Lesson of(@Nullable String kind) {
        if (kind == null) return BOSS;
        int space = kind.indexOf(' ');
        String first = (space < 0 ? kind : kind.substring(0, space)).toUpperCase(Locale.ROOT);
        for (Lesson lesson : values()) if (lesson.name().equals(first)) return lesson;
        return null;
    }

    /** What to do and what it gives. */
    public MutableComponent hint() {
        return Component.translatable("lesson." + DragonSkills.ID + "." + this.id() + ".hint");
    }

    public static List<Lesson> of(Branch branch) {
        return Arrays.stream(values()).filter(l -> l.branches.contains(branch)).toList();
    }
}
