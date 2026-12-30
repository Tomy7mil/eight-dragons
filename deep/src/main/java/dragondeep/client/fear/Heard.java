package dragondeep.client.fear;

import dragondeep.DragonDeep;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** One thing that is heard at a place in the dark and is not there. It gives way to every real sound, and what is shy stops as soon as somebody turns round to it. */
final class Heard extends AbstractTickableSoundInstance {
    /** the variants of each kind that were heard last, so that none comes back before the others have had their turn */
    private static final Map<String, Deque<Sound>> LAST = new HashMap<>();

    private final float own;
    /** what this one lies under, or null */
    private @Nullable Heard over;
    /** a flame: in how many ticks it goes out (0: this is none), and how high it stands now */
    private int burns;
    private float flame = 1;
    private @Nullable String line;
    private @Nullable Function<Integer, Vec3> way;
    private @Nullable Runnable seen;
    private boolean silentLine, steady;
    private float fade = 1, change;
    /** how much of the bright notes is lost behind a wall or on a long way: 0 nothing, 1 nearly all */
    float dull;
    private double shy = 2;
    private int looked, age;
    /** when it was made, by the clock of the director */
    final int born = Director.clock;
    /** a little louder than the numbers in the scenes say: they were set against the beds, not against a whole evening */
    private static final float GAIN = 1.6F;

    Heard(SoundEvent sound, Vec3 at, float volume, float pitch) {
        super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
        this.own = Math.min(1, volume * GAIN);
        this.pitch = pitch;
        this.put(at);
        this.volume = this.own * Director.give(false);
    }

    static Heard of(String name, Vec3 at, float volume, float pitch) {
        return new Heard(SoundEvent.createVariableRangeEvent(DragonDeep.id("fear." + name)), at, volume, pitch);
    }

    /** A second voice that goes with another sound: at its place, as loud as it is, and gone when it is cut short. */
    static Heard beneath(Heard over) {
        Heard under = of("under." + over.identifier.getPath().substring(5), over.at(), over.own / GAIN, over.pitch).says(null).dull(Math.min(0.9F, over.dull * 1.1F));
        under.over = over;
        under.fade = over.fade;
        under.steady = over.steady;
        under.volume = over.volume;
        return under;
    }

    boolean isUnder() {
        return this.over != null;
    }

    private void put(Vec3 at) {
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
    }

    // ---- what kind of thing it is

    /** The words for those who read what others hear; without words when null. */
    Heard says(@Nullable String line) {
        this.line = line == null ? null : "subtitles.dragon_deep.fear." + line;
        this.silentLine = line == null;
        return this;
    }

    /** It moves: where it is after so many ticks. */
    Heard walks(Function<Integer, Vec3> way) {
        this.way = way;
        return this;
    }

    /** It falls silent when one looks at it: the cosine of the angle at which that happens. */
    Heard shy(double cone, @Nullable Runnable seen) {
        this.shy = cone;
        this.seen = seen;
        return this;
    }

    Heard dull(float dull) {
        this.dull = dull;
        return this;
    }

    Heard comes(int ticks) {
        this.fade = 0;
        this.change = 1F / ticks;
        this.volume = 0;
        return this;
    }

    /** A flame that struggles: it falters more and more often, flares up in between, and is gone after so many ticks, together with its light. */
    Heard burns(int ticks) {
        this.burns = ticks;
        return this;
    }

    private void falter() {
        if (this.burns == 0) return;
        float spent = Math.min(1, this.age / (float) this.burns);
        boolean low = Director.DICE.nextFloat() < 0.2F + 0.4F * spent;
        float to = (low ? 0.08F + 0.2F * Director.DICE.nextFloat() : 0.7F + 0.3F * Director.DICE.nextFloat()) * (0.4F + 0.6F * spent);
        this.flame = this.age >= this.burns ? 0 : this.flame + (to - this.flame) * 0.75F;
        if (this.age > this.burns) this.stop();
    }

    /** Is heard also while everything else holds its breath. */
    Heard alone() {
        this.steady = true;
        this.volume = this.own;
        return this;
    }

    void leave(int ticks) {
        this.change = -1F / Math.max(1, ticks);
    }

    Vec3 at() {
        return new Vec3(this.x, this.y, this.z);
    }

    /** what it is called in the log */
    String named() {
        return this.line == null || !this.isStep() && !this.line.endsWith("voice") ? this.identifier.getPath() : this.line.substring("subtitles.dragon_deep.".length()) + "=" + this.identifier.getPath();
    }

    float loud() {
        return this.volume;
    }

    int age() {
        return this.age;
    }

    boolean isStep() {
        return this.identifier.getPath().endsWith(".step") || this.identifier.getPath().startsWith("fear.tail");
    }

    boolean isAlone() {
        return this.steady;
    }

    // ---- how it sounds

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public boolean resolveAndSelectSound(SoundManager manager) {
        if (!super.resolveAndSelectSound(manager)) return false;
        String kind = this.identifier.getPath();
        Deque<Sound> last = LAST.computeIfAbsent(kind, _ -> new ArrayDeque<>());
        WeighedSoundEvents all = this.soundEvent;
        int many = all.getWeight(), keep = Math.min(4, many / 2);
        for (int i = 0; i < 12 && last.contains(this.sound); i++) {
            Sound other = all.getSound(this.random);
            if (other != null) this.sound = other;
        }
        last.addLast(this.sound);
        while (last.size() > keep) last.removeFirst();
        if (this.line != null) this.soundEvent = new WeighedSoundEvents(Component.translatable(this.line));
        else if (this.silentLine) this.soundEvent = new WeighedSoundEvents((Component) null);
        return true;
    }

    @Override
    public void tick() {
        this.age++;
        if (this.over != null) {
            this.put(this.over.at());
            this.fade = this.over.fade;
            this.volume = this.own * this.fade * this.over.flame * (this.steady ? Director.aside() : Director.give(false));
            if (this.over.isStopped()) this.stop();
            return;
        }
        if (this.way != null) this.put(this.way.apply(this.age));
        if (this.shy < 1 && this.change >= 0) {
            this.looked = Senses.sees(this.at()) > this.shy ? this.looked + 1 : 0;
            if (this.looked > 3) {
                this.leave(4);
                if (this.seen != null) Director.next(this.seen);
            }
        }
        this.fade = Math.clamp(this.fade + this.change, 0, 1);
        this.falter();
        if (this.fade >= 1 && this.change > 0) this.change = 0;
        this.volume = this.own * this.fade * this.flame * (this.steady ? Director.aside() : Director.give(false));
        if (this.fade <= 0 && this.change < 0) this.stop();
    }
}
