package dragonrealms.roam;

import dragonrealms.bond.Chores;
import dragonrealms.bond.Soul;
import dragonrealms.bond.Stride;
import dragonrealms.people.Act;
import dragonrealms.people.Busy;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.realm.Realms;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Sagas;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** A party that somebody can see: gives everyone something to do, keeps them together, and looks after those who have fallen. */
final class Guide {
    final ServerLevel level;
    final Party party;
    final List<Wanderer> folk = new ArrayList<>();
    final Meetings meetings;
    /** who goes first and speaks for the others */
    @Nullable
    Wanderer head;
    private Ways.@Nullable March march;
    @Nullable
    Work work;
    @Nullable
    Camp camp;
    /** what they need help with */
    @Nullable
    Plea plea;
    /** what they lead by the rope */
    @Nullable
    private Mob beast;
    /** what lies on the ground because one of them has killed for it */
    final List<net.minecraft.world.entity.item.ItemEntity> prizes = new ArrayList<>();
    /** what they and the players who go along with them are at together; null when there is none */
    @Nullable
    Outing outing;
    /** a player who has promised to help them, and has that on the screen */
    java.util.@Nullable UUID helped;
    private int ticks, chat = 300, flees;
    /** how often they have looked for another place to work */
    int moves;
    /** has left home behind */
    private boolean outside;
    private boolean fought;
    private int slain;

    Guide(ServerLevel level, Party party) {
        this.level = level;
        this.party = party;
        this.meetings = new Meetings(this);
        this.ticks = level.getRandom().nextInt(20);
    }

    /** Everybody gets a body. */
    boolean embody(List<Vec3> places) {
        int i = 0;
        for (Soul soul : List.copyOf(this.party.folk)) {
            Wanderer who = RoamContent.WANDERER.get().create(this.level, EntitySpawnReason.EVENT);
            if (who == null) continue;
            Vec3 at = places.get(Math.min(i, places.size() - 1));
            Vec3 way = Vec3.atCenterOf(this.party.site).subtract(at);
            float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90;
            who.snapTo(at.x, at.y, at.z, yaw, 0);
            who.setYBodyRot(yaw);
            who.setYHeadRot(yaw);
            this.folk.add(who);
            soul.order = Soul.Order.GUARD;
            soul.stance = Soul.Stance.BOLD;
            soul.lights = false;
            soul.down = 0;
            who.join(this.party, soul);
            who.slot = i++;
            if (!this.level.addFreshEntity(who)) {
                this.folk.remove(who);
                soul.body = null;
            }
        }
        this.lead();
        this.post();
        this.plea = Plea.maybe(this);
        if (this.party.purpose == Purpose.TRADE && this.head != null) this.mule();
        if (this.party.outlaw && !this.party.foes.isEmpty()) this.folk.forEach(Wanderer::reveal);
        return !this.folk.isEmpty();
    }

    /** The bodies go; the people do not. */
    void close(boolean stops) {
        if (this.head != null && !this.folk.isEmpty()) this.party.at = this.head.isRemoved() ? this.party.at : this.head.position();
        for (Wanderer w : List.copyOf(this.folk)) {
            w.begin(null);
            Folks.shut(w);
            if (w.bond() != null) w.bond().look();
            if (!w.isRemoved()) w.discard();
        }
        this.folk.clear();
        if (this.beast != null) {
            this.beast.removeLeash();
            this.beast.discard();
            this.beast = null;
        }
        if (this.plea != null) this.plea.close();
        this.plea = null;
        this.meetings.close();
        Fellows.shut(this, stops);
    }

    int now() {
        return this.ticks;
    }

    Outing outing() {
        if (this.outing == null) this.outing = new Outing(this);
        return this.outing;
    }

    boolean fleeing() {
        return this.flees > 0 && this.ticks - this.flees < 200;
    }

    /** Somebody goes along: nobody hurries then, and nobody does everything alone. */
    boolean easy() {
        return !this.party.fellows.isEmpty();
    }

    private void lead() {
        this.head = null;
        for (Wanderer w : this.folk) if (w.isAlive() && !w.down()) {
            this.head = w;
            break;
        }
        if (this.head == null && !this.folk.isEmpty()) this.head = this.folk.getFirst();
        // the one with the shovel does not wait for the one who has been left behind
        int slot = 0;
        for (Wanderer w : this.folk) if (w != this.head) w.slot = slot++;
    }

    /** One of them has left. */
    void replace() {
        this.lead();
        this.march = null;
        if (this.folk.isEmpty()) Parties.of(this.level).over(this.level, this.party, false);
    }

    /** What they defend is where they are. */
    private void post() {
        if (this.head == null) return;
        this.party.at = this.head.position();
        for (Wanderer w : this.folk) if (w.bond() != null) w.bond().post = Soul.here(this.level, (w.doing() != null || w.chores.busy() ? w : this.head).blockPosition());
    }

    private void mule() {
        var mule = net.minecraft.world.entity.EntityTypes.MULE.create(this.level, EntitySpawnReason.EVENT);
        if (mule == null) return;
        mule.snapTo(this.head.getX(), this.head.getY(), this.head.getZ(), this.head.getYRot(), 0);
        mule.setTamed(true);
        mule.setChest(true);
        mule.addTag(TAG);
        if (!this.level.addFreshEntity(mule)) return;
        mule.setLeashedTo(this.head, true);
        this.beast = mule;
    }

    /** beasts that go with a party, which are never kept by the world */
    static final String TAG = "dragon_realms_party";

    // ---- every tick

    void tick() {
        this.ticks++;
        if (this.folk.removeIf(w -> w.isRemoved() || w.party != this.party)) {
            this.lead();
            Parties.of(this.level).sort();
        }
        if (this.folk.isEmpty()) return;
        if (this.camp != null) this.camp.tick();
        this.meetings.tick(this.ticks);
        if (this.easy()) this.outing().tick(this.ticks);
        if (this.ticks % 10 == 0) this.think();
        if (this.ticks % 40 == 15) Mine.sweeps(this);
        if (this.ticks % 20 == 5) {
            Fellows.tick(this);
            if (this.beast != null && this.head != null) {
                if (!this.beast.isAlive()) this.beast = null;
                else if (this.beast.distanceToSqr(this.head) > 9) this.beast.getNavigation().moveTo(this.head, 1.35);
            }
        }
    }

    boolean fights() {
        for (Wanderer w : this.folk) if (w.battle.on()) return true;
        return false;
    }

    int standing() {
        int n = 0;
        for (Wanderer w : this.folk) if (w.isAlive() && !w.down()) n++;
        return n;
    }

    private void think() {
        long now = this.level.getGameTime();
        Party p = this.party;
        if (this.head == null || this.head.down() || !this.head.isAlive()) this.lead();
        this.post();
        if (this.ticks % 20 == 0) this.watch();
        if (this.ticks % 40 == 0) {
            this.truce();
            this.gather();
        }
        this.help();
        if (this.fights()) {
            this.fought = true;
            // more on the floor than on their feet: whoever can, runs
            if (this.flees == 0 && this.folk.size() > 1 && this.standing() * 2 < this.folk.size() && p.foes.isEmpty()) this.run();
            return;
        }
        if (this.fought) {
            this.fought = false;
            if (this.flees > 0 && this.ticks - this.flees > 240) this.flees = 0;
            if (p.tally(Party.Tally.SLAIN) > this.slain) this.speak("won");
            this.slain = p.tally(Party.Tally.SLAIN);
        }
        for (Wanderer w : this.folk) if (w.down()) return;
        if (!this.prizes.isEmpty()) Work.fetch(this, this.prizes);
        // somebody who is badly hurt sits down before going on
        if (this.head != null && this.ticks % 40 == 0) this.bandage();
        if (this.meetings.holds()) {
            if (this.head != null && this.head.doing() == this.march && this.march != null) {
                this.head.begin(null);
                this.march = null;
            }
            return;
        }
        if (this.plea != null) {
            if (!this.plea.think()) this.plea = null;
            return;
        }
        if (this.easy() && this.outing().think()) return;
        switch (p.stage) {
            case REST -> p.stage(Party.Stage.GO, now);
            case GO, BACK -> this.travel(now);
            case WORK -> this.labour(now);
            case CAMP -> {
                if (this.camp == null) this.camp = new Camp(this);
                if (!this.camp.think()) {
                    this.camp = null;
                    p.stage(p.then == Party.Stage.CAMP ? Party.Stage.GO : p.then, now);
                }
                return;
            }
        }
        this.murmur();
    }

    private void travel(long now) {
        Party p = this.party;
        if (this.head == null) return;
        if (Camp.late(this.level) && this.mayCamp()) {
            this.stop();
            p.then = p.stage;
            p.stage(Party.Stage.CAMP, now);
            return;
        }
        // who comes to fight stops before the houses
        boolean war = p.purpose == Purpose.WAR && p.goal != null && p.stage == Party.Stage.GO;
        int close = 6;
        BlockPos to = war ? p.goal.centre() : p.stage == Party.Stage.GO ? p.site : p.home != null ? this.door() : p.from;
        // out of the place by the road, and only then across the fields
        if (p.stage == Party.Stage.GO && p.home != null && !this.outside) {
            BlockPos road = Parties.edge(p.home, p.site);
            if (p.home.contains(this.head.position()) && Ways.flat(this.head.position(), road) > 9 && now - p.since < 2400 && !(this.march != null && this.march.lost)) to = road;
            else this.outside = true;
        }
        boolean gate = p.stage == Party.Stage.GO && p.home != null && !this.outside;
        if (war && !gate) close = p.goal.kind().radius + 25;
        if (this.march == null || !this.march.to.equals(to) || this.head.doing() != this.march) {
            if (this.march != null && this.march.lost && this.march.to.equals(to)) {
                this.arrive(now, false);
                return;
            }
            // who waits for the others does not begin to walk yet
            if (!this.together() || this.head.chores.busy()) return;
            if (gate && Ways.flat(this.head.position(), to) <= close + 2) {
                this.outside = true;
                return;
            }
            if (Ways.flat(this.head.position(), to) <= close + 1) {
                this.arrive(now, true);
                return;
            }
            this.march = new Ways.March(to, this.party.fellows.isEmpty() ? Ways.EASY : Stride.WALK, close);
            this.head.begin(this.march);
            return;
        }
        if (!this.together()) {
            this.head.begin(null);
            this.march = null;
            return;
        }
        // a cliff or a gorge between them and the place: here is as good as there
        double far = Ways.flat(this.head.position(), to);
        if (!to.equals(this.legTo) || far < this.legBest - 3) {
            this.legTo = to;
            this.legBest = far;
            this.legSince = this.ticks;
        } else if (this.ticks - this.legSince > 700 && far < 45 && p.stage == Party.Stage.GO && p.goal == null && p.purpose != Purpose.WANDER && !gate) this.arrive(now, true);
    }

    /** the leg of the way they are on, how close they have got, and since when they do not get any closer */
    @Nullable
    private BlockPos legTo;
    private double legBest;
    private int legSince;

    /** Where they go in at home: they are never seen to vanish in the square. */
    private BlockPos door() {
        if (this.door == null) this.door = this.way();
        return this.door;
    }

    @Nullable
    private BlockPos door;

    private BlockPos way() {
        BlockPos c = this.party.home.centre(), road = Parties.edge(this.party.home, BlockPos.containing(this.party.at));
        if (Ways.flat(this.party.at, road) > 12) return road;
        Vec3 way = this.party.at.subtract(Vec3.atCenterOf(c)).horizontal().normalize().scale(this.party.home.kind().radius * 0.7);
        return c.offset((int) way.x, 0, (int) way.z);
    }

    /** Whoever does not find the way to the others is there all of a sudden, once nobody looks. */
    private void gather() {
        for (Wanderer w : this.folk) {
            if (w == this.head || !w.idle() || w.stride.stuck() < 120 || w.distanceToSqr(this.head) < 81 || !w.unseen(this.level) || !this.head.onGround()) continue;
            this.back(w);
        }
    }

    /** Next to the others, or some steps from them where nobody looks. */
    private void back(Wanderer w) {
        Vec3 at = Ways.spread(this.level, this.head.blockPosition(), 3).getLast();
        for (int i = 0; i < 9 && !Folks.unseen(this.level, at); i++) {
            double turn = this.level.getRandom().nextDouble() * Math.PI * 2, far = 9 + i;
            BlockPos p = Ways.ground(this.level, this.head.getX() + Math.cos(turn) * far, this.head.getZ() + Math.sin(turn) * far);
            if (p != null && this.level.getFluidState(p).isEmpty() && Math.abs(p.getY() - this.head.getY()) < 6) at = Vec3.atBottomCenterOf(p);
        }
        if (!Folks.unseen(this.level, at)) return;
        w.stride.stop();
        w.snapTo(at.x, at.y, at.z, w.getYRot(), 0);
        w.setDeltaMovement(Vec3.ZERO);
        w.resetFallDistance();
    }

    /** Nobody is left behind. */
    boolean together() {
        for (Wanderer w : this.folk) if (w != this.head && w.distanceToSqr(this.head) > 26 * 26 && !w.down()) {
            // out of sight and lost: next to the others again
            if (w.stride.stuck() > 90 && w.unseen(this.level) && this.head.onGround()) this.back(w);
            // whoever cannot be helped at all does not keep everybody for ever
            if (w.stride.stuck() < 1600) return false;
        }
        for (java.util.UUID id : this.party.fellows.keySet()) {
            ServerPlayer player = this.level.getServer().getPlayerList().getPlayer(id);
            if (player != null && player.level() == this.level && player.isAlive() && player.distanceToSqr(this.head) > 30 * 30 && player.distanceToSqr(this.head) < 110 * 110) return false;
        }
        return true;
    }

    private void arrive(long now, boolean there) {
        Party p = this.party;
        this.stop();
        Parties all = Parties.of(this.level);
        if (p.stage == Party.Stage.GO) {
            if (p.goal != null) {
                boolean taken = there && Parties.welcome != null && Parties.welcome.arrive(this.level, p.home, p.goal, p.purpose, List.copyOf(this.folk));
                if (taken) {
                    for (Wanderer w : this.folk) if (w.bond() != null) w.bond().body = null;
                    this.folk.clear();
                }
                if (this.easy()) this.outing().arrived();
                all.over(this.level, p, there);
                return;
            }
            if (p.purpose == Purpose.WANDER) {
                // the road goes on
                if (p.outlaw || this.level.getRandom().nextInt(3) > 0) {
                    p.site = this.onward(150);
                    p.stage(Party.Stage.GO, now);
                    return;
                }
                p.purpose = Work.able(this.level, Work.calls(this.level, p, this.level.getRandom()), this.level.getRandom());
                p.need = Work.need(p.purpose, p.folk.size());
            }
            p.stage(Party.Stage.WORK, now);
            this.speak("arrive." + p.purpose.name().toLowerCase(java.util.Locale.ROOT));
            return;
        }
        if (p.stage == Party.Stage.BACK) {
            // around the corner first, if somebody is watching
            for (Wanderer w : this.folk) if (!w.unseen(this.level) && now - p.since < 24000 && this.ticks % 1200 > 20) return;
            if (this.easy()) this.outing().arrived();
            if (p.free()) {
                p.purpose = Purpose.WANDER;
                p.site = this.onward(220);
                p.stage(Party.Stage.GO, now);
            } else all.over(this.level, p, true);
        }
    }

    /** Somewhere else in the same direction, more or less. */
    BlockPos onward(int far) {
        Vec3 here = this.party.at, way = Vec3.atCenterOf(this.party.site).subtract(Vec3.atCenterOf(this.party.from)).horizontal();
        if (way.lengthSqr() < 1) way = new Vec3(1, 0, 0).yRot(this.level.getRandom().nextFloat() * 6.28F);
        way = way.normalize().yRot((this.level.getRandom().nextFloat() - 0.5F) * 1.6F).scale(far);
        this.party.from = BlockPos.containing(here);
        return BlockPos.containing(here.add(way));
    }

    private void labour(long now) {
        Party p = this.party;
        if (Camp.late(this.level) && this.mayCamp() && (this.work == null || this.work.pauses())) {
            this.stop();
            p.then = p.done >= 1 ? Party.Stage.BACK : Party.Stage.WORK;
            p.stage(Party.Stage.CAMP, now);
            return;
        }
        if (this.work == null) {
            // here nobody may touch anything: then they do something else
            Purpose able = Work.able(this.level, p.purpose, this.level.getRandom());
            if (able != p.purpose) {
                p.purpose = able;
                p.need = Work.need(able, p.folk.size()) + (this.easy() ? this.outing().left() : 0);
            }
            this.work = Work.of(this);
        }
        boolean more = this.work.think();
        p.done = Math.clamp(p.tally(Party.Tally.GOT) / (float) Math.max(1, p.need), 0, 1);
        if (more && now - p.since < (this.easy() ? 20000 : 9600)) return;
        this.finish(now);
    }

    /** Enough for today: home with it, or on to somewhere else. */
    void finish(long now) {
        Party p = this.party;
        if (this.work != null) this.work.close();
        this.work = null;
        this.moves = 0;
        this.stop();
        this.speak(p.tally(Party.Tally.GOT) > 0 ? "done." + p.purpose.name().toLowerCase(java.util.Locale.ROOT) : "nothing");
        if (this.easy()) this.outing().share();
        if (p.free()) {
            p.purpose = Purpose.WANDER;
            p.site = this.onward(200);
            java.util.Arrays.fill(p.tally, 0);
            p.done = 0;
            p.stage(Party.Stage.GO, now);
        } else p.stage(Party.Stage.BACK, now);
    }

    /** Hands off whatever it was. */
    void stop() {
        for (Wanderer w : this.folk) {
            w.begin(null);
            if (w.chores.busy()) w.chores.stop();
            w.act(Act.IDLE);
        }
        this.march = null;
    }

    private boolean mayCamp() {
        return Realms.of(this.level).at(this.party.at) == null;
    }

    // ---- others on the same road

    private final java.util.Set<Integer> crossed = new java.util.HashSet<>();

    /** Two parties see each other: at war they fight, and else they have a word, and something changes hands. */
    void cross(Guide other) {
        if (this.head == null || other.head == null || this.head.distanceToSqr(other.head) > 24 * 24 || !this.crossed.add(other.party.id)) return;
        other.crossed.add(this.party.id);
        if (this.fights() || other.fights() || !this.head.awake() || !other.head.awake()) return;
        Party a = this.party, b = other.party;
        boolean war = a.home != null && b.home != null && dragonrealms.accord.Accords.of(this.level).state(a.home, b.home) == dragonrealms.accord.Accords.State.WAR;
        if (war || a.outlaw != b.outlaw) {
            a.against = b.id;
            b.against = a.id;
            for (Guide g : new Guide[]{this, other}) {
                g.stop();
                if (g.party.outlaw) g.folk.forEach(Wanderer::reveal);
            }
            this.head.say("roam.dragon_realms." + (war ? "cross.war" : a.outlaw ? "rob" : "cross.robbed"));
            for (Wanderer w : this.folk) w.battle.order(other.folk.get(w.getRandom().nextInt(other.folk.size())));
            for (Wanderer w : other.folk) w.battle.order(this.folk.get(w.getRandom().nextInt(this.folk.size())));
            return;
        }
        // a moment face to face
        this.head.begin(new Ways.Goes(other.head.position(), 2.4, Stride.WALK));
        other.head.begin(new Work.Stands(Act.WAVE, 70));
        this.meetings.chat(this.head, other.head, "cross");
        ItemStack mine = this.gift(), theirs = other.gift();
        a.load(theirs);
        b.load(mine);
        learn(this.head, Craft.TRADE, 6);
        learn(other.head, Craft.TRADE, 6);
    }

    /** Something that they have plenty of. */
    private ItemStack gift() {
        for (Soul s : this.party.folk) for (int i = 0; i < s.pack.getContainerSize(); i++) {
            ItemStack stack = s.pack.getItem(i);
            if (stack.getCount() >= 6 && !stack.is(Items.TORCH) && !Work.junk(stack)) return stack.split(stack.getCount() / 3);
        }
        return ItemStack.EMPTY;
    }

    /** The other ones are gone, or have had enough: back to the road. */
    private void truce() {
        if (this.party.against == 0) return;
        Party other = Parties.of(this.level).all().stream().filter(p -> p.id == this.party.against).findFirst().orElse(null);
        if (other != null && other.guide != null && other.guide.standing() > 0 && this.standing() > 0 && other.guide.head != null && this.head != null && other.guide.head.distanceToSqr(this.head) < 40 * 40) {
            for (Wanderer w : this.folk) if (!w.down() && !w.battle.on()) for (Wanderer o : other.guide.folk) if (!o.down()) {
                w.battle.order(o);
                break;
            }
            return;
        }
        this.party.against = 0;
        if (other != null) other.against = 0;
        for (Wanderer w : this.folk) {
            w.battle.order(null);
            w.battle.stop();
        }
    }

    // ---- those who have nothing else to do

    void idle(Wanderer w) {
        if (this.head == null) return;
        if (w == this.head) {
            if (!w.stride.idle()) w.stride.stop();
            this.look(w);
            return;
        }
        w.stride.watch(this.head);
        w.stride.follow(this.level, this.head, w.slot);
        if (w.stride.idle()) this.look(w);
    }

    private void look(Wanderer w) {
        if ((w.tickCount + w.getId() * 13) % 70 != 0) return;
        Wanderer other = this.folk.get(w.getRandom().nextInt(this.folk.size()));
        if (other != w && w.getRandom().nextBoolean()) w.getLookControl().setLookAt(other, 20, 20);
        else {
            double a = w.getRandom().nextDouble() * Math.PI * 2;
            w.getLookControl().setLookAt(w.getX() + Math.cos(a) * 6, w.getEyeY() + w.getRandom().nextDouble() - 0.5, w.getZ() + Math.sin(a) * 6, 12, 12);
        }
    }

    /** One of them, whoever is closest to somewhere and has nothing to do. */
    @Nullable
    Wanderer free(Vec3 to) {
        Wanderer best = null;
        for (Wanderer w : this.folk) if (w.idle() && w.tickCount >= w.tired && Folks.visitor(w) == null && (best == null || w.distanceToSqr(to) < best.distanceToSqr(to))) best = w;
        return best;
    }

    // ---- dangers

    /** It is lost: away from here, and back for those on the floor as soon as the way is clear. */
    private void run() {
        this.flees = this.ticks;
        this.speak("flee");
        LivingEntity from = null;
        for (Wanderer w : this.folk) if (w.battle.target() != null) from = w.battle.target();
        Vec3 away = this.party.at.subtract(from == null ? this.party.at.add(1, 0, 0) : from.position()).horizontal();
        if (away.lengthSqr() < 0.1) away = new Vec3(0, 0, 1);
        for (Wanderer w : this.folk) {
            if (w.down()) continue;
            w.chores.stop();
            w.battle.order(null);
            w.battle.stop();
            Vec3 to = w.position().add(away.normalize().yRot((w.slot % 3 - 1) * 0.4F).scale(30));
            BlockPos at = Ways.ground(this.level, to.x, to.z);
            w.begin(new Flight(at == null ? BlockPos.containing(to) : at));
        }
    }

    /** As fast as the legs carry, and without a look behind. */
    private static final class Flight implements Doing {
        private final BlockPos to;
        private int left = 170;

        Flight(BlockPos to) {
            this.to = to;
        }

        @Override
        public boolean fragile() {
            return false;
        }

        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (w.bond() != null) w.bond().stance = Soul.Stance.MEEK;
            w.stride.go(Vec3.atBottomCenterOf(this.to), Stride.RUN * 1.1, 1);
            return --this.left > 0 && Ways.flat(w.position(), this.to) > 3;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.FLEE;
        }

        @Override
        public void end(Wanderer w) {
            if (w.bond() != null) w.bond().stance = Soul.Stance.BOLD;
            w.stride.stop();
        }
    }

    /** Monsters see them, as they see everybody. */
    private void watch() {
        for (Mob mob : this.level.getEntitiesOfClass(Mob.class, this.head.getBoundingBox().inflate(20, 8, 20), m -> m instanceof Enemy && !(m instanceof dragonrealms.people.Citizen) && m.getTarget() == null && m.isAlive() && !dragonrealms.bond.Battle.peaceful(m))) {
            Wanderer prey = null;
            for (Wanderer w : this.folk) if (!w.down() && w.distanceToSqr(mob) < 14 * 14 && (prey == null || w.distanceToSqr(mob) < prey.distanceToSqr(mob))) prey = w;
            if (prey != null && mob.hasLineOfSight(prey)) mob.setTarget(prey);
        }
    }

    void attacked(Wanderer who, LivingEntity by) {
        if (this.flees > 0 && this.ticks - this.flees < 170) return;
        if (this.camp != null) this.camp.alarm();
        for (Wanderer w : this.folk) if (w != who && !w.down() && !w.battle.on() && w.distanceToSqr(who) < 30 * 30 && !w.friend(by)) w.battle.order(by);
    }

    /** On their knees beside whoever lies on the floor. */
    private void help() {
        for (Wanderer w : this.folk) {
            if (!w.down()) continue;
            if (this.folk.stream().anyMatch(o -> o.doing() instanceof Aid a && a.whom == w)) continue;
            Wanderer nurse = null;
            for (Wanderer o : this.folk) if (o != w && o.isAlive() && !o.down() && !o.battle.on() && !(o.doing() instanceof Aid) && (nurse == null || o.distanceToSqr(w) < nurse.distanceToSqr(w))) nurse = o;
            if (nurse == null) return;
            nurse.chores.stop();
            nurse.begin(new Aid(w));
        }
    }

    /** Hands on the wound until they stand again. */
    private record Aid(Wanderer whom) implements Doing {
        @Override
        public boolean tick(ServerLevel level, Wanderer w) {
            if (!this.whom.down() || this.whom.isRemoved()) return false;
            if (w.distanceToSqr(this.whom) > 2.6) {
                w.act(Act.IDLE);
                w.stride.go(this.whom.position(), Stride.RUN, 1);
                return true;
            }
            w.stride.stop();
            w.turn(this.whom.position(), 25);
            w.act(Act.KNEEL_AID);
            if (w.tickCount % 5 == 0) this.whom.help(w, 2);
            return true;
        }

        @Override
        public Busy busy(Wanderer w) {
            return Busy.AID;
        }

        @Override
        public void end(Wanderer w) {
            w.act(Act.IDLE);
        }
    }

    /** Who has bread eats it by themselves; here only those who have none get some from the others. */
    private void bandage() {
        for (Wanderer w : this.folk) {
            if (w.getHealth() > w.getMaxHealth() * 0.6F || w.bond() == null || food(w)) continue;
            for (Wanderer o : this.folk) {
                if (o == w || o.bond() == null) continue;
                for (int i = 0; i < o.bond().pack.getContainerSize(); i++) {
                    ItemStack stack = o.bond().pack.getItem(i);
                    if (!stack.is(Items.BREAD) && !stack.is(Items.COOKED_BEEF)) continue;
                    w.bond().pack.addItem(stack.split(1));
                    return;
                }
            }
        }
    }

    private static boolean food(Wanderer w) {
        for (int i = 0; i < w.bond().pack.getContainerSize(); i++) if (w.bond().pack.getItem(i).has(net.minecraft.core.component.DataComponents.FOOD)) return true;
        return false;
    }

    /** One of them is dead. */
    void died(Wanderer who, @Nullable LivingEntity by, @Nullable ServerPlayer slayer) {
        Soul soul = who.bond();
        this.folk.remove(who);
        if (soul == null) return;
        this.party.folk.remove(soul);
        this.party.count(Party.Tally.LOST, 1);
        this.spill(who, soul);
        Parties all = Parties.of(this.level);
        all.dead(this.level, soul);
        this.meetings.died(who, slayer);
        this.lead();
        all.sort();
        if (!this.folk.isEmpty() && this.head != null) Said.tell(this.head, Component.translatable("roam.dragon_realms.dead." + this.head.getRandom().nextInt(3), soul.shortName()));
    }

    /** Some of what they had lies there. */
    private void spill(Wanderer who, Soul soul) {
        int left = 5;
        for (int i = 0; i < soul.pack.getContainerSize() && left > 0; i++) {
            ItemStack stack = soul.pack.removeItemNoUpdate(i);
            if (stack.isEmpty()) continue;
            who.spawnAtLocation(this.level, stack);
            left--;
        }
        for (int i = 0; i < soul.gear.getContainerSize(); i++) {
            ItemStack stack = soul.gear.getItem(i);
            if (stack.isEmpty() || who.getRandom().nextInt(4) > 0) continue;
            ItemStack worn = stack.copy();
            if (worn.isDamageableItem()) worn.setDamageValue((int) (worn.getMaxDamage() * (0.4 + who.getRandom().nextFloat() * 0.45)));
            who.spawnAtLocation(this.level, worn);
        }
        if (this.party.outlaw) who.spawnAtLocation(this.level, new ItemStack(Items.EMERALD, 1 + who.getRandom().nextInt(4)));
    }

    // ---- what comes of it

    void gained(Wanderer who, Chores.Task task, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (this.work != null && this.party.stage == Party.Stage.WORK && this.work.counts(stack)) this.party.count(Party.Tally.GOT, stack.getCount());
        Craft craft = switch (task) {
            case WOOD -> Craft.WOOD;
            case ORE, DIG -> Craft.MINING;
            default -> Craft.LAND;
        };
        learn(who, craft, 0.5F);
    }

    static void learn(Wanderer who, Craft craft, float xp) {
        Sagas.earn(who, craft, xp);
    }

    /** A monster that one of them has brought down. */
    void slew() {
        this.party.count(Party.Tally.SLAIN, 1);
    }

    // ---- words

    /** One of them says something to the others. */
    void speak(String key) {
        Wanderer who = this.head;
        if (this.folk.size() > 1 && this.level.getRandom().nextInt(3) == 0) who = this.folk.get(this.level.getRandom().nextInt(this.folk.size()));
        if (who != null && who.awake() && Said.count("roam.dragon_realms." + key) > 0) who.say("roam.dragon_realms." + key);
    }

    /** Now and then two of them talk, about anything. */
    private void murmur() {
        this.chat -= 10;
        if (this.chat > 0 || this.folk.size() < 2 || Parties.near(this.level, this.party.at) > 24) return;
        this.chat = 700 + this.level.getRandom().nextInt(900);
        Wanderer a = this.folk.get(this.level.getRandom().nextInt(this.folk.size())), b = this.folk.get(this.level.getRandom().nextInt(this.folk.size()));
        if (a == b || !a.awake() || !b.awake() || a.distanceToSqr(b) > 100) return;
        if (this.level.getRandom().nextBoolean() && this.level.getNearestPlayer(a, 24) instanceof ServerPlayer near && dragonrealms.bond.Scenes.road(this.level, a, b, near)) return;
        this.meetings.chat(a, b, "chat");
    }
}
