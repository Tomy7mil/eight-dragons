package dragonrealms.bond;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dragonrealms.people.Guise;
import dragonrealms.people.Trait;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Somebody who means something to a player: all that is kept of them, wherever they are. The body that walks in the world ({@link Companion}, {@link Child}) is only a picture of this,
 * is never saved with the chunks and can be made again at any moment, so that nobody is lost or seen twice.
 */
public final class Soul {
    /** Where their life takes place. */
    public enum Life {
        /** at the spot where they always were: here is only what they have lived with a player */
        SPOT,
        /** goes with a player */
        BAND,
        /** lives in the house of a player */
        HOME,
        /** gone for good */
        DEAD;

        static final Codec<Life> CODEC = byName(values());
    }

    /** What the player asked for the last time. */
    public enum Order {
        FOLLOW, WAIT, GUARD;

        static final Codec<Order> CODEC = byName(values());
    }

    /** How they behave when there is something to fight. */
    public enum Stance {
        /** goes for whatever threatens */
        BOLD,
        /** only answers those who attack the band */
        WARY,
        /** never raises a hand */
        MEEK;

        static final Codec<Stance> CODEC = byName(values());
    }

    static <E extends Enum<E>> Codec<E> byName(E[] all) {
        return Codec.STRING.xmap(s -> {
            for (E e : all) if (e.name().equalsIgnoreCase(s)) return e;
            return all[0];
        }, e -> e.name().toLowerCase(Locale.ROOT));
    }

    /** places of the gear */
    public static final int HEAD = 0, CHEST = 1, LEGS = 2, FEET = 3, WEAPON = 4, SIDE = 5, BOW = 6, GEAR = 7, PACK = 27;
    /** what stood in the only place for an amulet in the worlds of before: see {@link Charms#settle} */
    private static final int RELIC = 7;
    public static final int MOST_LEVEL = 60;

    public final long id;
    public Guise guise;
    /** a name of their own, or empty for the one that comes with the face */
    public String name = "";
    /** where they come from */
    @Nullable
    public GlobalPos spot;
    @Nullable
    public Realm realm;

    public Life life = Life.SPOT;
    public Order order = Order.FOLLOW;
    public Stance stance = Stance.BOLD;
    @Nullable
    public UUID owner;
    /** where to wait or keep watch */
    @Nullable
    public GlobalPos post;
    /** how wide the area is that they keep around the post, 0 for what it was before there were any */
    public int zone;
    /** a home of their own that the player has given them: a bed, or only a place; or null. And game time at which they get there, if it is far */
    @Nullable
    public GlobalPos house;
    public long due;
    /** game time until which they serve, 0 for as long as they like */
    public long until;
    /** emeralds for every day, 0 for friends */
    public int wage;
    /** did not come of their own will */
    public boolean forced;
    /** what they do without being asked: put torches in dark places, pick up what lies around */
    public boolean lights, picks = true;
    /** only for a walk, and back home afterwards: what for, or empty; and how many blocks they have walked side by side */
    public String outing = "";
    public float walked;

    @Nullable
    public GlobalPos at;
    public float yaw, health = -1;
    /** only what the {@link dragonrealms.saga.Saga} says, to have it at hand: whoever changes it there finds it here a moment later */
    public int level = 1, xp;
    /** the saga knows what they had learnt before there were any; and for this meeting they are worth as much as this level, 0 for what they are */
    public boolean told;
    public int fit;
    /** game time at which the minute on the floor is over, and until when the wounds keep them in bed; 0 for neither */
    public long down, hurt;
    /** quest of loyalty: 0 nothing yet, 1 asked for, 2 done; and how far it has got */
    public int quest, progress;
    /** what they remember, the last ones first */
    public final List<String> memories = new ArrayList<>();
    /** where something has happened that they do not forget: what, where, on which day and with whom. See {@link Past} */
    public final List<String> spots = new ArrayList<>();
    /** for children and those who were */
    @Nullable
    public Birth birth;

    public final SimpleContainer gear = new SimpleContainer(GEAR), pack = new SimpleContainer(PACK);
    /** what they wear on neck, fingers, belt and all the rest: see {@link Charms} */
    public final SimpleContainer charms = new SimpleContainer(Charms.SIZE);
    /** theirs, but without a place yet: goes to where it belongs as soon as they have a body */
    public final List<ItemStack> loose = new ArrayList<>();
    /** what they are away for, or null: see {@link Expeditions} */
    public @Nullable Trip trip;
    /** brought for the player from an expedition: how much of what there is in the pack is meant for them, and what did not fit in it */
    public final java.util.Map<net.minecraft.world.item.Item, Integer> brought = new java.util.LinkedHashMap<>();
    public final List<ItemStack> haul = new ArrayList<>();
    /** what they have to tell the player about things left at home, or empty */
    String note = "";

    // ---- not kept
    @Nullable
    public Kindred body;
    /** game time at which they were last brought after the player */
    long came = -1000;
    /** ticks that they still walk away from the player, on the way to where they live */
    int leaves;
    /** half seconds without a body because there was no room for one */
    int waits;

    public Soul(long id, Guise guise) {
        this.id = id;
        this.guise = guise;
    }

    public String name() {
        return this.name.isEmpty() ? this.guise.name() : this.name;
    }

    /** The first name, as friends say it. */
    public String shortName() {
        String all = this.name();
        int space = all.indexOf(' ');
        return space < 0 ? all : all.substring(0, space);
    }

    public Component title() {
        return Component.literal(this.shortName()).withColor(0xE8C878);
    }

    /** Out in the world on an errand of the player: nobody can count on them until they are back. */
    public boolean away() {
        return this.trip != null;
    }

    public Set<Trait> traits() {
        return Trait.of(this.guise);
    }

    public boolean grown() {
        return this.birth == null || this.birth.grown();
    }

    public void remember(String what) {
        this.memories.remove(what);
        this.memories.addFirst(what);
        while (this.memories.size() > 24) this.memories.removeLast();
    }

    /** Something has happened here. */
    void mark(String kind, net.minecraft.world.entity.Entity where, String what) {
        Past.mark(this, kind, where, what);
    }

    // ---- keeping

    private record Who(int guise, long seed, String name, Optional<GlobalPos> spot, Optional<Realm> realm) {
        static final Codec<Who> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("guise").forGetter(Who::guise), Codec.LONG.fieldOf("seed").forGetter(Who::seed), Codec.STRING.optionalFieldOf("name", "").forGetter(Who::name),
                GlobalPos.CODEC.optionalFieldOf("spot").forGetter(Who::spot), Realm.CODEC.optionalFieldOf("realm").forGetter(Who::realm)).apply(i, Who::new));
    }

    private record Duty(Life life, Order order, Stance stance, Optional<UUID> owner, Optional<GlobalPos> post, long until, int wage, boolean forced, boolean lights, boolean picks, String outing, int zone, Optional<GlobalPos> house, long due) {
        static final Codec<Duty> CODEC = RecordCodecBuilder.create(i -> i.group(Life.CODEC.fieldOf("life").forGetter(Duty::life), Order.CODEC.optionalFieldOf("order", Order.FOLLOW).forGetter(Duty::order), Stance.CODEC.optionalFieldOf("stance", Stance.BOLD).forGetter(Duty::stance),
                UUIDUtil.STRING_CODEC.optionalFieldOf("owner").forGetter(Duty::owner), GlobalPos.CODEC.optionalFieldOf("post").forGetter(Duty::post), Codec.LONG.optionalFieldOf("until", 0L).forGetter(Duty::until), Codec.INT.optionalFieldOf("wage", 0).forGetter(Duty::wage),
                Codec.BOOL.optionalFieldOf("forced", false).forGetter(Duty::forced), Codec.BOOL.optionalFieldOf("lights", false).forGetter(Duty::lights), Codec.BOOL.optionalFieldOf("picks", true).forGetter(Duty::picks), Codec.STRING.optionalFieldOf("outing", "").forGetter(Duty::outing),
                Codec.INT.optionalFieldOf("zone", 0).forGetter(Duty::zone), GlobalPos.CODEC.optionalFieldOf("house").forGetter(Duty::house), Codec.LONG.optionalFieldOf("due", 0L).forGetter(Duty::due)).apply(i, Duty::new));
    }

    private record Body(Optional<GlobalPos> at, float yaw, float health, int level, int xp, long down, long hurt, int quest, int progress, List<String> memories, boolean saga, List<String> spots) {
        static final Codec<Body> CODEC = RecordCodecBuilder.create(i -> i.group(GlobalPos.CODEC.optionalFieldOf("at").forGetter(Body::at), Codec.FLOAT.optionalFieldOf("yaw", 0F).forGetter(Body::yaw), Codec.FLOAT.optionalFieldOf("health", -1F).forGetter(Body::health),
                Codec.INT.optionalFieldOf("level", 1).forGetter(Body::level), Codec.INT.optionalFieldOf("xp", 0).forGetter(Body::xp), Codec.LONG.optionalFieldOf("down", 0L).forGetter(Body::down), Codec.LONG.optionalFieldOf("hurt", 0L).forGetter(Body::hurt),
                Codec.INT.optionalFieldOf("quest", 0).forGetter(Body::quest), Codec.INT.optionalFieldOf("progress", 0).forGetter(Body::progress), Codec.STRING.listOf().optionalFieldOf("memories", List.of()).forGetter(Body::memories),
                Codec.BOOL.optionalFieldOf("saga", false).forGetter(Body::saga), Codec.STRING.listOf().optionalFieldOf("spots", List.of()).forGetter(Body::spots)).apply(i, Body::new));
    }

    private static final Codec<List<ItemStack>> STACKS = ItemStack.OPTIONAL_CODEC.listOf();

    private static List<ItemStack> list(SimpleContainer from) {
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < from.getContainerSize(); i++) all.add(from.getItem(i).copy());
        while (!all.isEmpty() && all.getLast().isEmpty()) all.removeLast();
        return all;
    }

    private static void fill(SimpleContainer to, List<ItemStack> all) {
        for (int i = 0; i < Math.min(all.size(), to.getContainerSize()); i++) to.setItem(i, all.get(i));
    }

    /** What came to it with the expeditions and the amulets. */
    private record Bag(List<ItemStack> charms, List<ItemStack> loose, List<ItemStack> haul, List<ItemStack> brought, Optional<Trip> trip, String note) {
        static final Bag NONE = new Bag(List.of(), List.of(), List.of(), List.of(), Optional.empty(), "");
        static final Codec<Bag> CODEC = RecordCodecBuilder.create(i -> i.group(STACKS.optionalFieldOf("charms", List.of()).forGetter(Bag::charms), STACKS.optionalFieldOf("loose", List.of()).forGetter(Bag::loose), STACKS.optionalFieldOf("haul", List.of()).forGetter(Bag::haul),
                STACKS.optionalFieldOf("brought", List.of()).forGetter(Bag::brought), Trip.CODEC.optionalFieldOf("trip").forGetter(Bag::trip), Codec.STRING.optionalFieldOf("note", "").forGetter(Bag::note)).apply(i, Bag::new));

        static Bag of(Soul s) {
            List<ItemStack> counts = new ArrayList<>();
            // by the stack, as nothing may be written that is more than one
            s.brought.forEach((item, n) -> {
                for (int left = n; left > 0; left -= item.getDefaultMaxStackSize()) counts.add(new ItemStack(item, Math.min(left, item.getDefaultMaxStackSize())));
            });
            return new Bag(list(s.charms), s.loose.stream().map(ItemStack::copy).toList(), s.haul.stream().map(ItemStack::copy).toList(), counts, Optional.ofNullable(s.trip), s.note);
        }
    }

    public static final Codec<Soul> CODEC = RecordCodecBuilder.create(i -> i.group(Who.CODEC.fieldOf("who").forGetter(s -> new Who(s.guise.pack(), s.id, s.name, Optional.ofNullable(s.spot), Optional.ofNullable(s.realm))),
            Duty.CODEC.fieldOf("duty").forGetter(s -> new Duty(s.life, s.order, s.stance, Optional.ofNullable(s.owner), Optional.ofNullable(s.post), s.until, s.wage, s.forced, s.lights, s.picks, s.outing, s.zone, Optional.ofNullable(s.house), s.due)),
            Body.CODEC.fieldOf("body").forGetter(s -> {
                s.look();
                return new Body(Optional.ofNullable(s.at), s.yaw, s.health, s.level, s.xp, s.down, s.hurt, s.quest, s.progress, List.copyOf(s.memories), s.told, List.copyOf(s.spots));
            }), STACKS.optionalFieldOf("gear", List.of()).forGetter(s -> list(s.gear)), STACKS.optionalFieldOf("pack", List.of()).forGetter(s -> list(s.pack)), Birth.CODEC.optionalFieldOf("birth").forGetter(s -> Optional.ofNullable(s.birth)),
            Bag.CODEC.optionalFieldOf("bag", Bag.NONE).forGetter(Bag::of)).apply(i, Soul::read));

    private static Soul read(Who who, Duty duty, Body body, List<ItemStack> gear, List<ItemStack> pack, Optional<Birth> birth, Bag bag) {
        Soul s = new Soul(who.seed, Guise.unpack(who.guise, who.seed));
        s.name = who.name;
        s.spot = who.spot.orElse(null);
        s.realm = who.realm.orElse(null);
        s.life = duty.life;
        s.order = duty.order;
        s.stance = duty.stance;
        s.owner = duty.owner.orElse(null);
        s.post = duty.post.orElse(null);
        s.until = duty.until;
        s.wage = duty.wage;
        s.forced = duty.forced;
        s.lights = duty.lights;
        s.picks = duty.picks;
        s.outing = duty.outing;
        s.zone = duty.zone;
        s.house = duty.house.orElse(null);
        s.due = duty.due;
        s.at = body.at.orElse(null);
        s.yaw = body.yaw;
        s.health = body.health;
        s.level = Math.max(1, body.level);
        s.xp = body.xp;
        s.down = body.down;
        s.hurt = body.hurt;
        s.quest = body.quest;
        s.progress = body.progress;
        s.memories.addAll(body.memories);
        s.told = body.saga;
        s.spots.addAll(body.spots);
        fill(s.gear, gear);
        // from the worlds with one place for all amulets
        if (gear.size() > RELIC && !gear.get(RELIC).isEmpty()) s.loose.add(gear.get(RELIC));
        fill(s.charms, bag.charms);
        for (ItemStack stack : bag.loose) if (!stack.isEmpty()) s.loose.add(stack);
        for (ItemStack stack : bag.haul) if (!stack.isEmpty()) s.haul.add(stack);
        for (ItemStack stack : bag.brought) if (!stack.isEmpty()) s.brought.merge(stack.getItem(), stack.getCount(), Integer::sum);
        s.trip = bag.trip.orElse(null);
        s.note = bag.note;
        fill(s.pack, pack);
        s.birth = birth.orElse(null);
        return s;
    }

    /** Takes over what has become of the body. */
    public void look() {
        if (this.body == null || this.body.entity().isRemoved()) return;
        var e = this.body.entity();
        this.at = here(e.level(), e.blockPosition());
        this.yaw = e.getYRot();
        this.health = e.getHealth();
    }

    public boolean in(Level level) {
        return this.at != null && this.at.dimension().equals(level.dimension());
    }

    public static GlobalPos here(Level level, BlockPos at) {
        return GlobalPos.of(level.dimension(), at.immutable());
    }
}
