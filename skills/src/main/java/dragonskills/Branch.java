package dragonskills;

import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The paths of the tree, clockwise from the top. */
public enum Branch {
    MAGE(0x9A86FF, "dragon_grimoires"),
    WARRIOR(0xF0523E, null),
    SMITH(0xA9BCD8, null),
    MINER(0x3FB4E8, null),
    COOK(0xF79044, null),
    TAMER(0xEC74B8, null),
    ARCHER(0xF0CC48, null),
    ROGUE(0x45C98C, null),
    CHARISMA(0xF6E4C4, null);

    public final int color;
    @Nullable
    private final String mod;

    Branch(int color, @Nullable String mod) {
        this.color = color;
        this.mod = mod;
    }

    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** A path that is all about another mod is not shown without it. */
    public boolean exists() {
        return this.mod == null || ModList.get().isLoaded(this.mod);
    }

    public Component title() {
        return Component.translatable("branch." + DragonSkills.ID + "." + this.id());
    }

    @Nullable
    private List<Skill> skills;

    public List<Skill> skills() {
        return this.skills == null ? this.skills = Skill.ALL.stream().filter(s -> s.branch == this).toList() : this.skills;
    }

    public int cost() {
        return this.skills().stream().mapToInt(s -> s.cost * s.ranks).sum();
    }

    /** The neighbour of a path, clockwise or the other way. */
    public Branch next(int step) {
        List<Branch> all = existing();
        return all.get(Math.floorMod(all.indexOf(this) + step, all.size()));
    }

    /** The name of the way that leaves the trunk to one side. */
    public Component way(int side) {
        return Component.translatable("way." + DragonSkills.ID + "." + this.id() + (side < 0 ? ".left" : ".right"));
    }

    public static List<Branch> existing() {
        return Arrays.stream(values()).filter(Branch::exists).toList();
    }
}
