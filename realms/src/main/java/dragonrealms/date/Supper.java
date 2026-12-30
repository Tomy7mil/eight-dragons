package dragonrealms.date;

import dragonrealms.bond.Companion;
import dragonrealms.bond.Dear;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Tie;
import dragonrealms.date.Topics.Tone;
import dragonrealms.date.Topics.Topic;
import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.people.Trait;
import dragonrealms.people.Wares;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** An evening at a table, on a blanket or under the stars: they come, sit down, eat, talk in turns, lift a glass, and part in one way or another. */
final class Supper extends Scene {
    /** how long they wait for the player, in ticks of the clock */
    static final int WAITS = 3000;

    private enum Step {COME, SETTLE, ASK, REPLY, EAT, TOAST, GAZE, LAST, BYE}

    /** What the evening is made of. */
    private record Beat(String kind, @Nullable Topic topic) {
    }

    final Plan plan;
    final Soul soul;
    final Venue venue;
    private final Random dice;
    private Actor other;
    /** others at the table: who shares the house with them, and children */
    @Nullable
    private Actor mate;
    private final List<Actor> kids = new ArrayList<>();
    /** children who are only there for the evening */
    private final List<Citizen> extras = new ArrayList<>();
    private final List<Beat> beats = new ArrayList<>();
    private int beat = -1, mood, change, since, turn, wait, tune, course, good, talks;
    private Step step = Step.COME;
    private List<Component> answers = List.of();
    private List<Integer> worth = List.of();
    private Component said = Component.empty(), then = Component.empty();
    private Entity plates[] = {};
    private boolean called, paid, asked, lasting;
    private int partySeats;

    Supper(ServerLevel level, ServerPlayer player, Plan plan, Soul soul, Citizen body, Venue venue) {
        super(level, player);
        this.plan = plan;
        this.soul = soul;
        this.venue = venue;
        this.dice = new Random(soul.id ^ level.getGameTime());
        this.tune = this.dice.nextInt(3);
        this.other = this.actor(body);
        this.other.clicked = by -> {
            if (this.step == Step.COME && by == this.host()) this.sit(by);
        };
        if (!venue.ground() || !this.follows()) this.other.sit(venue.seats.get(1), this.rest());
        venue.lay(level, this.props, plan.love);
        if (soul.life == Soul.Life.BAND && !venue.ground() && soul.outing.isEmpty()) {
            // whoever goes with the player waits there now, wherever the player is
            this.order = soul.order;
            this.post = soul.post;
            soul.order = Soul.Order.WAIT;
            soul.post = Soul.here(level, BlockPos.containing(venue.seats.get(1).at()));
        }
        if (plan.family) this.family(body);
    }

    private Actor actor(Citizen body) {
        Actor a = new Actor(body);
        this.actors.add(a);
        return a;
    }

    private Act rest() {
        return switch (this.venue.sort) {
            case SKY -> Act.LOUNGE;
            case BLANKET -> Act.PICNIC;
            default -> Act.SIT;
        };
    }

    /** On the way to a place in the open they walk with the player. */
    private boolean follows() {
        return this.venue.pos().distToCenterSqr(this.host().position()) > 14 * 14;
    }

    /** Who else sits there: the one who shares the bed, and the children, who go to bed when it is over. */
    private void family(Citizen body) {
        int seat = 2;
        Citizen wed = body instanceof Companion ? null : Folks.mate(this.level, body);
        if (wed != null && seat < this.venue.seats.size()) {
            this.mate = this.actor(wed);
            this.mate.sit(this.venue.seats.get(seat++), Act.SIT);
        }
        int children = wed == null ? 0 : 1 + body.guise().dice(420) % 2;
        for (int i = 0; i < children && seat < this.venue.seats.size(); i++) {
            Venue.Seat at = this.venue.seats.get(seat++);
            Age age = i == 0 ? Age.CHILD : Age.SMALL;
            long seed = body.soul() * 31 + 77 + i;
            Citizen kid = Folks.extra(this.level, dragonrealms.people.Guise.born(dragonrealms.realm.Job.FARMER, body.guise().race(), body.guise().faith(), dragonrealms.realm.Kind.TOWN, seed, seed | 1).aged(age), at.at(), at.yaw());
            if (kid == null) continue;
            this.extras.add(kid);
            String name = kid.guise().name(), house = (wed.woman() ? body : wed).guise().name();
            kid.setCustomName(Component.literal((name.contains(" ") ? name.substring(0, name.indexOf(' ')) : name) + (house.contains(" ") ? house.substring(house.indexOf(' ')) : "")));
            // on a cushion, or nobody would see more of them than the hair
            float up = i == 0 ? 0.16F : 0.3F;
            this.props.block(new Vec3(Math.floor(at.at().x) + 0.5, at.at().y + 0.5, Math.floor(at.at().z) + 0.5), (i == 0 ? net.minecraft.world.level.block.Blocks.WOOL.red() : net.minecraft.world.level.block.Blocks.WOOL.blue()).defaultBlockState(), 0.56F, up - 0.02F, 0.56F, at.yaw(), 0);
            Actor a = this.actor(kid);
            a.sit(new Venue.Seat(at.at().add(0, up, 0), at.yaw(), at.out()), Act.SIT);
            this.kids.add(a);
        }
        this.partySeats = seat;
    }

    @Override
    boolean binds() {
        return this.step != Step.COME;
    }

    private void step(Step step) {
        this.step = step;
        this.since = this.t;
    }

    private int gone() {
        return this.t - this.since;
    }

    @Override
    void play() {
        // whoever takes their time to answer has it
        if (this.t % 200 == 0 && this.soul.outing.equals(dragonrealms.bond.Band.DATE)) this.soul.until = Math.max(this.soul.until, this.level.getGameTime() + 6000);
        this.keep();
        switch (this.step) {
            case COME -> this.come();
            case SETTLE -> {
                if (this.gone() == 24) this.begin();
                if (this.gone() > 50) this.next();
            }
            case ASK -> {
                if (this.gone() > this.wait) this.answer(this.turner(), -3);
            }
            case REPLY -> {
                if (this.gone() > this.wait) this.next();
            }
            case EAT -> {
                this.eat();
                if (this.gone() > 84) this.next();
            }
            case TOAST -> {
                if (this.gone() == 16) {
                    Vec3 m = this.venue.middle.add(0, 0.5, 0);
                    this.level.playSound(null, m.x, m.y, m.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.5F);
                    this.level.playSound(null, m.x, m.y, m.z, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.5F, 1.8F);
                    this.level.sendParticles(ParticleTypes.WAX_ON, m.x, m.y, m.z, 8, 0.15, 0.1, 0.15, 0.6);
                }
                if (this.gone() > 56) {
                    this.answers = List.of();
                    this.line(this.other, this.then, this.said, 70);
                    this.step(Step.REPLY);
                }
            }
            case GAZE -> {
                if (this.gone() % 30 == 8) this.star();
                if (this.gone() > 110) this.next();
            }
            case LAST -> {
                if (this.gone() > this.wait) this.last(this.host(), 2);
            }
            case BYE -> {
                if (this.gone() > this.wait) this.end();
            }
        }
    }

    /** Fire that flickers, music that nobody listens to, and eyes that go where somebody speaks. */
    private void keep() {
        if (this.t % 9 == 0 && !this.venue.ground() && !this.venue.decked) for (int i = 0; i < 3; i++) {
            double a = i * 2.1 + 0.4;
            this.level.sendParticles(ParticleTypes.SMALL_FLAME, this.venue.middle.x + Math.cos(a) * 0.09, this.venue.middle.y + 0.33 + i * 0.03, this.venue.middle.z + Math.sin(a) * 0.09, 0, 0, 0, 0, 0);
        }
        if (this.step == Step.COME || this.step == Step.BYE) return;
        if (!this.venue.ground() && this.t % 11 == 0) {
            Vec3 m = this.venue.middle;
            Tune.beat(this.tune, this.t / 11, true, (sound, volume, pitch) -> this.level.playSound(null, m.x, m.y + 1.5, m.z, sound.value(), SoundSource.RECORDS, volume, pitch));
        }
        for (ServerPlayer p : List.copyOf(this.players)) if (!this.seated(p)) {
            this.broken(p);
            if (this.over) return;
        }
        if (this.t % 200 == 0) for (ServerPlayer p : this.players) this.sat(p, this.venue.ground() ? this.rest() : Act.SIT, 400);
        // so that it is not the hunger that ends it, nor a monster that nobody has seen
        if (this.t % 20 == 0) for (Entity e : this.level.getEntities(this.host(), this.host().getBoundingBox().inflate(9, 4, 9), e -> e instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null && this.players.contains(m.getTarget()) && m.hasLineOfSight(m.getTarget()))) {
            this.broken(null);
            return;
        }
    }

    // ---- until all are there

    private void come() {
        ServerPlayer p = this.host();
        Venue.Seat seat = this.venue.seats.getFirst();
        double far = p.position().distanceTo(seat.at());
        if (this.venue.ground() && !this.other.seated() && far < 12 && this.t % 10 == 0 && this.other.there()) this.other.sit(this.venue.seats.get(1), this.rest());
        if (this.t % 10 == 0 && !this.other.seated() && far > 14 && this.venue.ground() && this.other.body instanceof Companion) {
            // side by side until they are there
            this.other.loose(true);
        } else if (far < 14) this.other.loose(false);
        if (this.other.seated()) {
            this.other.eyes = far < 24 ? p : null;
            if (!this.called && far < 11 && far > 2.4) {
                this.called = true;
                this.other.act(Act.WAVE, 1);
                Said.tell(this.other.body, Component.translatable("date.dragon_realms.here." + Story.mood(this.soul), Story.call(p, this.soul)));
                p.sendOverlayMessage(Story.text("sit").withColor(0xF8D8A8));
            }
            if (far < 1.9 && p.onGround()) {
                this.sit(p);
                return;
            }
        }
        if (far > 100) {
            Dates.suspend(this);
            return;
        }
        long late = Plan.clock(this.level) - this.plan.due();
        if (late > WAITS || late < -4000) Dates.missed(this);
    }

    /** Everybody has a chair: the player too. */
    private void sit(ServerPlayer p) {
        if (!this.other.seated()) {
            this.other.sit(this.venue.seats.get(1), this.rest());
            if (p.position().distanceTo(this.venue.seats.getFirst().at()) > 5) return;
        }
        if (this.take(p, 0) == null) {
            p.sendOverlayMessage(Story.text("noseat").withColor(0xE87A6A));
            return;
        }
        this.plan.state = "on";
        Dates.of(this.level).setDirty();
        Dates.panel(p, null);
        this.facts();
        if (!this.plan.love) this.invite();
        this.step(Step.SETTLE);
    }

    @Nullable
    private Entity take(ServerPlayer p, int seat) {
        Venue.Seat s = this.venue.seats.get(seat);
        Entity mount = this.seat(p, s.at().subtract(0, this.venue.ground() ? 0.62 : 0.08, 0), s.out());
        if (!this.venue.ground()) this.bare(p, this.venue.tables);
        if (mount == null) return null;
        this.sat(p, this.rest(), 400);
        return mount;
    }

    private int seat(ServerPlayer p) {
        int i = this.players.indexOf(p);
        return i <= 0 ? 0 : Math.min(this.venue.seats.size() - 1, Math.max(2, this.partySeats) + i - 1);
    }

    private void sat(ServerPlayer p, Act act, int ticks) {
        this.sat(p, act, ticks, ItemStack.EMPTY);
    }

    private void sat(ServerPlayer p, Act act, int ticks, ItemStack hold) {
        DateNet.pose(p, act, ticks, this.venue.ground() ? 0.62F : 0.08F, this.venue.seats.get(this.seat(p)).yaw(), hold);
    }

    /** Another player who is close by has a chair too, if there is one. */
    private void invite() {
        int free = Math.max(2, this.partySeats);
        for (ServerPlayer p : this.level.players()) {
            if (this.players.contains(p) || free >= this.venue.seats.size() || p.distanceToSqr(this.host()) > 24 * 24 || p.isSpectator() || Dates.in(p) != null || dragonrealms.friends.Asks.quiet(p)) continue;
            free++;
            Dear.ask(p, "supper", Story.text("join", this.soul.title(), this.host().getDisplayName()), (guest, yes) -> {
                int seat = Math.max(2, this.partySeats) + this.players.size() - 1;
                if (!yes || this.over || this.lasting || seat >= this.venue.seats.size() || Dates.in(guest) != null || guest.level() != this.level) return;
                this.players.add(guest);
                if (this.take(guest, seat) == null) {
                    this.players.remove(guest);
                    return;
                }
                this.begin(guest);
            });
        }
    }

    // ---- what is said

    private void facts() {
        ServerPlayer p = this.host();
        Tie tie = Dear.tie(p, this.soul.id);
        int day = Dear.day(p);
        this.plan.special = this.plan.love && tie.couple() && day > tie.since && Story.left(tie, day) == 0;
        this.mood = this.plan.love ? 34 + Dear.heart(p, this.soul.id) / 5 : 40 + Math.clamp(Minds.own(p, this.soul.id), 0, 60) / 4;
        if (this.plan.special) this.mood += 8;
        List<Topic> talk = Topics.choose(p, this.soul, Topics.facts(p, this.soul, this.plan.love, this.venue, Folks.hour(this.level), !this.kids.isEmpty(), this.mate != null), this.venue.sort == Venue.Sort.SKY ? 3 : 4, this.dice);
        this.beats.add(new Beat("hello", null));
        boolean sky = this.venue.sort == Venue.Sort.SKY;
        for (int i = 0; i < talk.size(); i++) {
            this.beats.add(new Beat("topic", talk.get(i)));
            if (sky && i == 0) this.beats.add(new Beat("gaze", null));
            if (!sky && i == 1) this.beats.add(new Beat("eat", null));
            if (!sky && i == 2 && Dear.loved(this.soul.guise).size() > 1) this.beats.add(new Beat("quiz", null));
        }
        if (!sky) {
            this.beats.add(this.beats.size() - 1, new Beat("sweet", null));
            this.beats.add(new Beat("toast", null));
        } else this.beats.add(new Beat("wish", null));
        this.beats.add(new Beat("last", null));
        if (tie.quarrel > Dear.day(p)) this.mood -= 10;
    }

    /** The parts that are shown over the panel, and which of them it is now. */
    private List<Component> parts() {
        return this.venue.sort == Venue.Sort.SKY ? List.of(Story.text("part.come"), Story.text("part.sky"), Story.text("part.wish"), Story.text("part.bye")) : List.of(Story.text("part.first"), Story.text("part.main"), Story.text("part.sweet"), Story.text("part.toast"), Story.text("part.bye"));
    }

    private int part() {
        int part = 0;
        for (int i = 0; i <= this.beat && i < this.beats.size(); i++) switch (this.beats.get(i).kind) {
            case "eat", "gaze" -> part = 1;
            case "sweet", "wish" -> part = 2;
            case "toast" -> part = 3;
            case "last" -> part = this.venue.sort == Venue.Sort.SKY ? 3 : 4;
            default -> {
            }
        }
        return part;
    }

    /** the others who go with the player: they look for something to do on the other side of the room */
    private final List<Actor> aside = new ArrayList<>();

    private void apart() {
        List<BlockPos> floor = Venue.floor(this.level, this.venue.pos(), 10, 400).stream().filter(c -> c.distSqr(this.venue.pos()) > 26 && c.distSqr(this.venue.pos()) < 100).toList();
        if (floor.isEmpty()) return;
        for (Companion mate : this.level.getEntitiesOfClass(Companion.class, this.host().getBoundingBox().inflate(14, 5, 14), c -> c.drive == null && this.players.contains(c.lead()) && c.awake() && !c.battle().on())) {
            BlockPos to = floor.get(this.dice.nextInt(floor.size()));
            Vec3 at = Vec3.atBottomCenterOf(to), way = at.subtract(this.venue.middle);
            Actor a = new Actor(mate);
            // with the back to the table: they see nothing, they hear nothing
            a.go(at, (float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            a.rest(this.dice.nextBoolean() ? Act.IDLE : Act.GUARD);
            this.aside.add(a);
        }
    }

    private void begin() {
        this.apart();
        if (!this.venue.ground()) this.serve(0);
        for (ServerPlayer p : List.copyOf(this.players)) this.begin(p);
    }

    private void begin(ServerPlayer p) {
        List<Integer> cast = new ArrayList<>(List.of(p.getId(), this.other.body.getId()));
        for (ServerPlayer q : this.players) if (q != p) cast.add(q.getId());
        for (Actor a : this.actors) if (a != this.other) cast.add(a.body.getId());
        Vec3 from = this.venue.seats.getFirst().at(), to = this.venue.seats.get(1).at();
        float yaw = this.venue.sort == Venue.Sort.SKY ? this.venue.seats.getFirst().yaw() : (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
        DateNet.send(p, new DateNet.Begin(this.id, cast, new Vec3(this.venue.middle.x, this.venue.seats.getFirst().at().y, this.venue.middle.z), yaw, this.venue.sort.ordinal(), this.plan.love, this.parts()));
    }

    private ServerPlayer turner() {
        return this.players.get(this.turn % this.players.size());
    }

    private void line(@Nullable Actor who, Component line, Component said, int ticks) {
        this.wait = ticks;
        for (ServerPlayer p : List.copyOf(this.players))
            DateNet.send(p, new DateNet.Line(this.id, who == null ? -1 : who.body.getId(), line, said, this.answers, this.mood, this.change, this.part(), this.answers.isEmpty() || p == this.turner() ? Component.empty() : this.turner().getDisplayName(), ticks));
        this.change = 0;
        for (Actor a : this.actors) if (who != null && a != who) a.eyes = who.body;
        if (who == null) return;
        if (this.venue.sort != Venue.Sort.SKY || !this.answers.isEmpty()) who.eyes = this.turner();
        Folks.murmur(who.body);
    }

    private static int reading(Component line) {
        return Math.clamp(46 + line.getString().length(), 70, 170);
    }

    private Actor speaker(Topic topic) {
        return switch (topic.who()) {
            case "kid" -> this.kids.get(this.dice.nextInt(this.kids.size()));
            case "mate" -> this.mate;
            default -> this.other;
        };
    }

    private Actor speaks;

    /** What comes now. */
    private void next() {
        this.beat++;
        if (this.beat >= this.beats.size()) {
            this.end();
            return;
        }
        Beat b = this.beats.get(this.beat);
        ServerPlayer p = this.turner();
        this.said = Component.empty();
        this.speaks = this.other;
        switch (b.kind) {
            case "hello" -> {
                String kind = this.plan.asked ? "asked" : this.plan.love ? "love" : "friend";
                if (this.venue.ground()) kind = this.venue.sort == Venue.Sort.SKY ? "sky" : "wild";
                if (this.plan.special) kind = "special";
                this.ask(Component.translatable("date.dragon_realms.hello." + kind + "." + this.dice.nextInt(2), Story.call(this.host(), this.soul)), List.of(Story.text("hello.0"), Story.text("hello.1"), Story.text(this.plan.love ? "hello.2" : "hello.2.friend")), new Tone[]{Tone.WARM, Tone.FUN, this.plan.love ? Tone.PRAISE : Tone.FRANK});
            }
            case "topic" -> {
                Topic topic = b.topic;
                this.speaks = this.speaker(topic);
                Object[] with = {Story.call(p, this.soul), this.slain()};
                this.then = topic.reply(with);
                this.ask(topic.ask(with), List.of(topic.answer(0, with), topic.answer(1, with), topic.answer(2, with)), topic.tones());
            }
            case "quiz" -> this.quiz();
            case "eat", "sweet" -> {
                this.serve(b.kind.equals("eat") ? 1 : 2);
                this.answers = List.of();
                this.line(null, Component.translatable("date.dragon_realms.serve." + b.kind + (this.plan.place.equals("wild") ? ".wild" : "") + "." + this.dice.nextInt(2)), Component.empty(), 84);
                this.step(Step.EAT);
            }
            case "gaze" -> {
                this.answers = List.of();
                boolean dark = this.dark();
                this.line(null, Component.translatable("date.dragon_realms.gaze." + (dark ? "night." : "dusk.") + this.dice.nextInt(2)), Component.empty(), 110);
                for (Actor a : this.actors) this.skyward(a);
                this.step(Step.GAZE);
            }
            case "toast" -> {
                this.speaks = this.other;
                this.then = Story.text("toast.reply." + this.dice.nextInt(2));
                this.ask(Component.translatable("date.dragon_realms.toast.ask." + this.dice.nextInt(2)), List.of(Story.text(this.plan.love ? "toast.0" : "toast.0.friend"), Story.text("toast.1"), Story.text("toast.2")), new Tone[]{Tone.WARM, Tone.DEEP, Tone.FUN});
            }
            case "wish" -> {
                this.star();
                this.then = Story.text("wish.reply." + this.dice.nextInt(2));
                this.ask(Story.text(this.dark() ? "wish.ask" : "wish.ask.dusk"), List.of(Story.text(this.plan.love ? "wish.0" : "wish.0.friend"), Story.text("wish.1"), Story.text("wish.2")), new Tone[]{Tone.WARM, Tone.DEEP, Tone.FUN});
            }
            default -> this.finale();
        }
    }

    private boolean dark() {
        int hour = Folks.hour(this.level);
        return hour > 13300 && hour < 22700;
    }

    /** The name of the last great beast that both have brought down. */
    private Component slain() {
        for (String m : this.soul.memories) if (m.startsWith("slain:") && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.Identifier.parse(m.substring(6))) instanceof java.util.Optional<?> o && o.isPresent() && o.get() instanceof net.minecraft.core.Holder<?> h && h.value() instanceof net.minecraft.world.entity.EntityType<?> type) return type.getDescription();
        return Component.empty();
    }

    private void ask(Component line, List<Component> answers, Tone[] tones) {
        List<Integer> worth = new ArrayList<>();
        boolean child = this.kids.contains(this.speaks);
        for (Tone tone : tones) worth.add(child ? Topics.childish(tone) : Topics.taste(this.soul, tone));
        this.offer(line, answers, worth);
    }

    private void offer(Component line, List<Component> answers, List<Integer> worth) {
        // never in the same order
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < answers.size(); i++) order.add(i);
        java.util.Collections.shuffle(order, this.dice);
        this.answers = order.stream().map(answers::get).toList();
        this.worth = order.stream().map(worth::get).toList();
        if (this.speaks.seated()) this.speaks.act(this.venue.ground() ? Act.PICNIC_TALK : Act.CHAT_SEATED, 90);
        this.line(this.speaks, line, Component.empty(), 1200);
        this.step(Step.ASK);
    }

    /** "Do you remember what I like best?" */
    private void quiz() {
        List<String> loved = new ArrayList<>(Dear.loved(this.soul.guise)), others = new ArrayList<>(List.of("minecraft:rotten_flesh", "minecraft:clay_ball", "minecraft:sugar_cane", "minecraft:rabbit_hide", "minecraft:gravel", "minecraft:beetroot", "minecraft:flint", "minecraft:pufferfish"));
        others.addAll(Dear.hated(this.soul.guise));
        others.removeAll(loved);
        java.util.Collections.shuffle(loved, this.dice);
        java.util.Collections.shuffle(others, this.dice);
        this.then = Story.text("quiz.right");
        this.offer(Story.text("quiz.ask"), List.of(Story.name(loved.getFirst()), Story.name(others.get(0)), Story.name(others.get(1))), List.of(4, -3, -3));
        this.asked = true;
        Dear.bind(this.host(), this.soul.id).known.add("+" + loved.getFirst());
    }

    @Override
    void choose(ServerPlayer player, int answer) {
        if (answer == DateNet.LEAVE) {
            if (this.players.size() > 1 && player != this.host()) {
                this.leave(player);
                return;
            }
            if (this.step == Step.BYE) this.end();
            else this.walkout(player);
            return;
        }
        if (answer == DateNet.ON) {
            if (player == this.turner() && this.step == Step.REPLY && this.gone() > 14 || player == this.host() && this.step == Step.BYE && this.gone() > 20) this.wait = 0;
            return;
        }
        if (this.gone() < 6 || answer < 0 || answer >= this.answers.size()) return;
        if (this.step == Step.LAST && player == this.host()) this.last(player, this.worth.get(answer));
        else if (this.step == Step.ASK && player == this.turner()) this.answer(player, answer);
    }

    /** @param answer which one, or -3 for a silence that has lasted too long */
    private void answer(ServerPlayer player, int answer) {
        boolean quiz = this.asked, toast = this.beats.get(this.beat).kind.equals("toast"), hello = this.beats.get(this.beat).kind.equals("hello");
        this.asked = false;
        int worth = answer < 0 ? -1 : this.worth.get(answer);
        this.said = answer < 0 ? Component.empty() : this.answers.get(answer);
        this.answers = List.of();
        this.talks++;
        int points = worth >= 3 ? 14 : worth >= 1 ? 9 : worth == 0 ? 3 : worth == -1 ? -3 : -8;
        if (toast) points = Math.max(3, points);
        this.change = points;
        this.mood = Math.clamp(this.mood + points, 0, 100);
        if (points >= 9) this.good++;
        String how = worth >= 3 ? "great" : worth >= 1 ? "good" : worth >= -1 ? "so" : "bad";
        Component reply;
        if (answer < 0) reply = Component.translatable("date.dragon_realms.react.silence." + this.dice.nextInt(2));
        else if (quiz) reply = worth > 0 ? this.then : Story.text("quiz.wrong." + this.dice.nextInt(2));
        else if (points < 0 && this.kids.contains(this.speaks)) reply = Component.translatable("date.dragon_realms.react.kid." + this.dice.nextInt(2));
        else if (hello || points < 0) reply = Component.translatable("date.dragon_realms.react." + how + "." + this.dice.nextInt(3));
        else if (worth == 0) reply = Component.empty().append(Component.translatable("date.dragon_realms.react.so." + this.dice.nextInt(3))).append(" ").append(this.then);
        else reply = this.then;
        Actor who = this.speaks;
        boolean ground = this.venue.ground();
        this.sat(player, ground ? Act.PICNIC_TALK : Act.CHAT_SEATED, 46);
        if (who.seated()) who.act(points >= 9 ? this.dice.nextInt(3) == 0 && this.plan.love ? ground ? Act.PICNIC_SHY : Act.SHY_SEATED : ground ? Act.PICNIC_LAUGH : Act.LAUGH_SEATED : points < 0 ? ground ? Act.PICNIC_SHY : Act.SHY_SEATED : ground ? Act.PICNIC_TALK : Act.CHAT_SEATED, 60);
        this.sparks(who.body, points >= 9 ? this.plan.love && who == this.other ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER : points < 0 ? ParticleTypes.SMOKE : null, points >= 14 ? 6 : 3);
        if (points >= 9) this.level.playSound(null, who.body, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.6F, 1.3F);
        // others laugh along
        if (points >= 9) for (Actor a : this.actors) if (a != who && a.seated()) a.act(ground ? Act.PICNIC_LAUGH : Act.LAUGH_SEATED, 50);
        if (toast) {
            this.then = reply;
            for (Actor a : this.actors) {
                a.hold(new ItemStack(dragonrealms.people.People.MUG.get()));
                a.act(ground ? Act.PICNIC_TOAST : Act.TOAST, 60);
            }
            for (ServerPlayer p : this.players) this.sat(p, ground ? Act.PICNIC_TOAST : Act.TOAST, 60, new ItemStack(dragonrealms.people.People.MUG.get()));
            this.line(null, this.said, Component.empty(), 56);
            this.step(Step.TOAST);
        } else {
            this.line(who, reply, this.said, reading(reply));
            this.step(Step.REPLY);
        }
        this.turn++;
    }

    private void sparks(Citizen who, @Nullable ParticleOptions what, int many) {
        if (what != null) this.level.sendParticles(what, who.getX(), who.getY() + 1.75, who.getZ(), many, 0.25, 0.15, 0.25, 0.01);
    }

    // ---- what is on the table

    /** by blood: what they would order, for the second plate */
    private ItemStack dish(int course) {
        String[] firsts = {"mushroom_stew", "beetroot_soup", "rabbit_stew"}, sweets = {"pumpkin_pie", "cookie", "honey_bottle", "apple"};
        if (course == 0) return dragonheroes.Growth.thing(firsts[this.soul.guise.dice(430) % 3]);
        if (course == 2) return dragonheroes.Growth.thing(sweets[this.dice.nextInt(4)]);
        return dragonheroes.Growth.thing(switch (this.soul.guise.race()) {
            case ORC, LYCAN -> "cooked_porkchop";
            case FELINE, TRITON -> "cooked_salmon";
            case ELF, FAE -> "baked_potato";
            case DWARF -> "cooked_mutton";
            default -> this.dice.nextBoolean() ? "cooked_chicken" : "cooked_beef";
        });
    }

    private void serve(int course) {
        this.course = course;
        for (Entity e : this.plates) this.props.remove(e);
        List<Entity> all = new ArrayList<>();
        int eaters = Math.max(this.actors.size() + this.players.size(), 2);
        for (int i = 0; i < Math.min(eaters, this.venue.seats.size()); i++) {
            if (i >= 2 && i >= Math.max(2, this.partySeats) + this.players.size() - 1) break;
            Vec3 at = this.venue.plate(i);
            Venue.Seat s = this.venue.seats.get(i);
            if (!this.venue.ground()) all.add(this.props.block(at, net.minecraft.world.level.block.Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState(), 0.36F, 0.045F, 0.36F, s.yaw(), 0));
            all.add(this.props.item(at.add(0, this.venue.ground() ? 0.03 : 0.035, 0), this.dish(course), 0.34F, s.yaw(), true));
            Vec3 side = Vec3.directionFromRotation(0, s.yaw() + 90).scale(0.27);
            if (!this.venue.ground()) all.add(this.props.item(at.add(side), new ItemStack(dragonrealms.people.People.MUG.get()), 0.26F, s.yaw() + 25, false));
        }
        this.plates = all.toArray(Entity[]::new);
        Vec3 m = this.venue.middle;
        this.level.playSound(null, m.x, m.y, m.z, SoundEvents.DECORATED_POT_INSERT, SoundSource.PLAYERS, 0.6F, 1.4F);
    }

    private void eat() {
        int g = this.gone();
        ItemStack food = this.dish(this.course);
        if (g == 2) {
            for (Actor a : this.actors) if (a.seated()) {
                a.hold(food);
                a.act(this.venue.ground() ? Act.PICNIC : Act.EAT, 84);
                a.eyes = this.host();
            }
            for (ServerPlayer p : this.players) this.sat(p, this.venue.ground() ? Act.PICNIC : Act.EAT, 84, food);
        }
        if (g % 16 == 9) this.level.playSound(null, this.venue.middle.x, this.venue.middle.y, this.venue.middle.z, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.5F, 0.9F + this.dice.nextFloat() * 0.2F);
        if (g == 80) {
            for (Actor a : this.actors) a.hold(ItemStack.EMPTY);
            for (ServerPlayer p : this.players) {
                p.getFoodData().eat(8, 0.8F);
                p.heal(4);
                this.sat(p, this.rest(), 400);
            }
        }
    }

    private void skyward(Actor a) {
        Venue.Seat s = this.venue.seats.getFirst();
        a.eyes = null;
        a.far = a.body.getEyePosition().add(s.look().scale(20)).add(0, this.dark() ? 12 : 3, 0);
    }

    /** One that falls, far away where both look. */
    private void star() {
        if (this.venue.sort != Venue.Sort.SKY || !this.dark()) return;
        Vec3 look = this.venue.seats.getFirst().look(), side = new Vec3(-look.z, 0, look.x);
        Vec3 from = this.venue.middle.add(look.scale(26)).add(0, 17 + this.dice.nextDouble() * 6, 0).add(side.scale(this.dice.nextDouble() * 20 - 14));
        for (ServerPlayer p : this.players) for (int i = 0; i < 26; i++) {
            Vec3 at = from.add(side.scale(i * 0.34)).add(0, -i * 0.13, 0);
            this.level.sendParticles(p, ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 1, 0.02, 0.02, 0.02, 0.002);
        }
        this.level.playSound(null, this.host(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.5F, 1.8F);
    }

    // ---- how it ends

    private static final int HUG = 0, BYE = 2, DANCE = 3, HAND = 4, PAY = 5, KISS = 6;

    private void finale() {
        this.lasting = true;
        this.turn = 0;
        Tie tie = Dear.tie(this.host(), this.soul.id);
        List<Component> all = new ArrayList<>();
        List<Integer> what = new ArrayList<>();
        boolean fine = this.mood >= 45;
        if (this.plan.love && fine) {
            all.add(Story.text(this.venue.sort == Venue.Sort.SKY ? "last.hand" : tie.couple() ? "last.kiss" : "last.hug"));
            what.add(this.venue.sort == Venue.Sort.SKY ? HAND : tie.couple() ? KISS : HUG);
            all.add(Story.text("last.dance"));
            what.add(DANCE);
        } else if (!this.plan.love && fine && this.kids.isEmpty()) {
            all.add(Story.text("last.dance.friend"));
            what.add(DANCE);
        }
        if (this.plan.asked && this.plan.place.equals("tavern")) {
            all.add(Story.text("last.pay", 4));
            what.add(PAY);
        }
        all.add(Story.text(this.plan.love ? "last.bye" : "last.bye.friend"));
        what.add(BYE);
        this.answers = all;
        this.worth = what;
        this.line(this.other, Component.translatable("date.dragon_realms.last." + (this.mood >= 75 ? "great" : fine ? "good" : "poor") + (this.plan.love ? "" : ".friend") + "." + this.dice.nextInt(2), Story.call(this.host(), this.soul)), Component.empty(), 1200);
        if (this.other.seated()) this.other.act(this.venue.ground() ? Act.PICNIC_TALK : Act.CHAT_SEATED, 90);
        this.step(Step.LAST);
    }

    private int after = BYE;

    private void last(ServerPlayer p, int what) {
        this.answers = List.of();
        this.after = what;
        String key = switch (what) {
            case HAND -> "hand";
            case DANCE -> "dance";
            case PAY -> "pay";
            case HUG -> "hug";
            case KISS -> "kiss";
            default -> this.mood >= 45 ? "bye" : "poor";
        };
        if (what == PAY) {
            if (Wares.pay(p, 4)) this.mood = Math.min(100, this.mood + 6);
            else key = "pay.poor";
        }
        if (what == HAND) {
            this.other.rest(Act.NESTLE);
            this.skyward(this.other);
            this.sat(p, Act.LOUNGE, 200);
            this.sparks(this.other.body, ParticleTypes.HEART, 5);
        }
        this.line(this.other, Component.translatable("date.dragon_realms.done." + key + (this.plan.love || !key.equals("bye") ? "" : ".friend"), Story.call(p, this.soul)), Component.empty(), what == HAND ? 170 : what == HUG || what == KISS || what == DANCE ? 40 : 80);
        this.step(Step.BYE);
    }

    /** The door bangs. */
    private void walkout(ServerPlayer p) {
        boolean early = this.beat < 4;
        this.clean();
        Dates.over(this);
        if (this.step == Step.COME) return;
        if (early) Dear.like(p, this.soul.id, -3, "left the table");
        Dear.tell(p, Component.empty().append(this.soul.title()).append(": ").append(Component.translatable("date.dragon_realms.walkout." + (early ? 0 : 1))));
        if (!early) this.reap(p, 0.6F);
        this.home();
    }

    private void end() {
        ServerPlayer p = this.host();
        Citizen body = this.other.body;
        List<ServerPlayer> all = List.copyOf(this.players);
        this.clean();
        Dates.over(this);
        for (ServerPlayer one : all) this.reap(one, 1);
        if (this.after == HUG || this.after == KISS) Moment.after(p, this.soul, body, this.after == HUG ? Moment.Kind.HUG : Moment.Kind.KISS, this::home);
        else if (this.after == DANCE) Dance.begin(p, this.soul, body, this::home);
        else this.home();
    }

    /** What is left of an evening. */
    private void reap(ServerPlayer p, float share) {
        Tie tie = Dear.bind(p, this.soul.id);
        int day = Dear.day(p);
        boolean host = p.getUUID().equals(this.plan.player), first = tie.past.stream().noneMatch(s -> s.startsWith("supper:") || s.startsWith("sky:"));
        Dear.mark(tie, this.venue.sort == Venue.Sort.SKY ? "sky" : "supper", day);
        tie.past.removeIf(s -> s.startsWith("stood:"));
        int like = Math.round((2 + this.mood / 16F) * share);
        Dear.like(p, this.soul.id, like, "supper");
        this.soul.remember(this.venue.sort == Venue.Sort.SKY ? "sky" : this.mood >= 55 ? "supper" : "supper_so");
        int love = 0;
        if (host && this.plan.love && this.mood >= 25) {
            love = Math.round((this.mood / 7F + (first ? 3 : 0) + (this.plan.special ? 6 : 0)) * share);
            Dear.warm(p, this.soul, love, Dear.Way.TIME);
            if (this.plan.special) Dear.mark(tie, "feast", day);
        }
        String how = this.mood >= 78 ? "great" : this.mood >= 52 ? "good" : this.mood >= 30 ? "so" : "bad";
        Dear.tell(p, Story.text("result." + how, this.soul.title()));
        if (host && this.mood >= 72 && share == 1 && (first || this.dice.nextInt(3) == 0)) Keepsake.give(p, this.soul, this.venue.sort == Venue.Sort.SKY ? "sky" : this.plan.love ? "supper" : "friends", this.plan.town);
        if (host && this.plan.love) {
            Whims.seen(p, this.soul.id);
            Whims.talked(p, this.soul.id);
        }
        if (host && this.mate != null) Dear.like(p, this.mate.body.soul(), 4, "supper");
        if (host) dragonheroes.Chronicle.learn(p, "love".equals(this.plan.love ? "love" : "") ? "love" : "friends");
    }

    private void home() {
        Dates.home(this.level, this.soul);
        for (Citizen kid : this.extras) Dates.vanish(kid);
    }

    private Soul.@Nullable Order order;
    @Nullable
    private GlobalPos post;

    @Override
    void clean() {
        super.clean();
        for (Actor a : this.aside) if (a.body.drive == a) a.release();
        this.aside.clear();
        if (this.order != null) {
            this.soul.order = this.order;
            this.soul.post = this.post;
            this.order = null;
        }
    }

    @Override
    void broken(@Nullable ServerPlayer who) {
        if (who != null && this.players.size() > 1 && who != this.host()) {
            this.leave(who);
            return;
        }
        boolean began = this.step != Step.COME, lost = who != null && (who.hasDisconnected() || !who.isAlive());
        ServerPlayer p = this.host();
        this.clean();
        Dates.over(this);
        if (began) {
            this.plan.state = "cut";
            if (!lost && !p.hasDisconnected()) {
                Dear.tell(p, Story.text(this.good > 1 ? "cut.good" : "cut", this.soul.title()));
                if (this.good > 1) this.reap(p, 0.5F);
            }
            this.home();
        } else if (who == null && p.isAlive() && !p.hasDisconnected() && this.other.body.isAlive() && !this.other.body.isRemoved()) {
            Dear.tell(p, Story.text("cut.before", this.soul.title()));
            this.home();
        } else this.home();
        Dates.of(this.level).drop(this.plan);
    }
}
