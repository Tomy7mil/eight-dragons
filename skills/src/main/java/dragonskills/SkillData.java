package dragonskills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.HashMap;
import java.util.Map;

/**
 * @param level each one gave a point
 * @param xp    towards the next level
 * @param extra points from commands
 * @param curve which prices the levels were earned at: 0 are those of before version 19, 1 those of before version 24, 2 those of before 26.2, 3 those kept by 26.2, see {@link #renewed}
 */
public record SkillData(int level, float xp, int extra, Map<String, Integer> ranks, int curve) {
    /** What was learnt under a name that is gone counts for what has taken its place in the tree. */
    public SkillData {
        if (ranks.containsKey("roll")) {
            ranks = new HashMap<>(ranks);
            ranks.merge("dash", ranks.remove("roll"), Math::max);
            ranks = Map.copyOf(ranks);
        }
    }

    private static final int CURVE = 4;
    public static final SkillData EMPTY = new SkillData(0, 0, 0, Map.of(), CURVE);
    public static final MapCodec<SkillData> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("level").forGetter(SkillData::level),
            Codec.FLOAT.fieldOf("xp").forGetter(SkillData::xp),
            Codec.INT.optionalFieldOf("extra", 0).forGetter(SkillData::extra),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("skills").forGetter(SkillData::ranks),
            Codec.INT.optionalFieldOf("curve", 0).forGetter(SkillData::curve)).apply(i, SkillData::new));
    public static final StreamCodec<ByteBuf, SkillData> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SkillData::level, ByteBufCodecs.FLOAT, SkillData::xp,
            ByteBufCodecs.VAR_INT, SkillData::extra, ByteBufCodecs.map(HashMap::new, ByteBufCodecs.stringUtf8(64), ByteBufCodecs.VAR_INT), SkillData::ranks, ByteBufCodecs.VAR_INT, SkillData::curve, SkillData::new);

    /** What it takes to go from a level to the next. Every one asks for a little more than the one before, up to the last: what one fights gives more and more, too. */
    public static int xpFor(int level) {
        return Math.round(20 + 0.9F * level + 0.0004F * level * level);
    }

    /** What it took at older prices. */
    private static int xpFor(int level, int curve) {
        return curve == 0 ? Math.min(400, 40 + 8 * level) : curve == 1 ? Math.min(120, 20 + level * 3 / 2) : curve <= 3 ? Math.min(90, 20 + level * 3 / 2) : xpFor(level);
    }

    /**
     * The levels of before were bought at a price that hardly grew. The same work is counted again at the prices of now. What has been learnt stays if the new level pays for it;
     * if not, all points are free again, to be spent anew. (26.2 let everybody keep the old levels for a while: they too were earned at the old prices.)
     */
    public SkillData renewed() {
        if (this.curve >= CURVE) return this;
        float earned = this.curve == 3 ? this.xp / xpFor(this.level) * xpFor(this.level, 3) : this.xp;
        for (int i = 0; i < this.level; i++) earned += xpFor(i, this.curve);
        SkillData now = new SkillData(0, 0, this.extra, this.ranks, CURVE).gain(earned);
        return now.points() < 0 ? now.forget() : now;
    }

    /** Another level, by command. If what has been learnt costs more than that gives, all of it is free again, to be spent anew. */
    public SkillData at(int level) {
        SkillData now = new SkillData(Math.clamp(level, 0, maxLevel()), 0, this.extra, this.ranks, CURVE);
        return now.points() < 0 ? now.forget() : now;
    }

    /** Enough levels to learn everything in the end. */
    public static int maxLevel() {
        return Branch.existing().stream().mapToInt(Branch::cost).sum();
    }

    public int rank(Skill skill) {
        return Math.min(this.ranks.getOrDefault(skill.id, 0), skill.ranks);
    }

    /** Skills of paths that are gone with their mod do not count: their points are free again. */
    public int spent(Branch branch) {
        return branch.exists() ? branch.skills().stream().mapToInt(s -> this.rank(s) * s.cost).sum() : 0;
    }

    public int spent() {
        int spent = 0;
        for (Branch branch : Branch.values()) spent += this.spent(branch);
        return spent;
    }

    public int points() {
        return this.level + this.extra - this.spent();
    }

    /** Whether the way to a skill is open, points aside. */
    public boolean reached(Skill skill) {
        if (!skill.branch.exists() || skill.isCapstone() && this.spent(skill.branch) < Skill.CAPSTONE_POINTS) return false;
        return skill.place().needs().length == 0 || skill.needs().stream().anyMatch(s -> this.rank(s) > 0);
    }

    public boolean canBuy(Skill skill) {
        return this.rank(skill) < skill.ranks && this.points() >= skill.cost && this.reached(skill);
    }

    public SkillData with(Skill skill, int rank) {
        Map<String, Integer> ranks = new HashMap<>(this.ranks);
        if (rank <= 0) ranks.remove(skill.id);
        else ranks.put(skill.id, Math.min(rank, skill.ranks));
        return new SkillData(this.level, this.xp, this.extra, Map.copyOf(ranks), this.curve);
    }

    public SkillData forget() {
        return new SkillData(this.level, this.xp, this.extra, Map.of(), this.curve);
    }

    public SkillData gain(float amount) {
        int level = this.level;
        float xp = this.xp + amount;
        while (level < maxLevel() && xp >= xpFor(level)) xp -= xpFor(level++);
        return new SkillData(level, level >= maxLevel() ? 0 : xp, this.extra, this.ranks, this.curve);
    }

    public SkillData reward(int points) {
        return new SkillData(this.level, this.xp, Math.max(this.extra + points, this.spent() - this.level), this.ranks, this.curve);
    }

    /** Levels of the game that forgetting everything costs. */
    public int forgetCost() {
        return Math.min(30, this.spent());
    }
}
