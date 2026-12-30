package dragonrealms.people;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Wars;
import dragonrealms.build.Gates;
import dragonrealms.crime.Law;
import dragonrealms.realm.Job;
import dragonrealms.realm.Realm;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The soldiers of one place before the gate of another one, with bodies because a player is near. Those who can go on no more give up and sit on the ground:
 * nobody dies by the hand of their neighbours. Who does not mix in is left in peace.
 */
public final class Fray {
    /** ticks until those who have come turn back in any case */
    private static final int LASTS = 2600;
    private static final List<Fray> ALL = new ArrayList<>();

    private final ServerLevel level;
    public final Realm by, on;
    private final List<Citizen> band = new ArrayList<>(), men = new ArrayList<>();
    private final Set<Citizen> down = new HashSet<>();
    /** players who have helped those who live there, and how many they have brought down */
    private final Map<UUID, Integer> helped = new HashMap<>();
    private final long began;
    private final Vec3 front;
    private boolean over;

    private Fray(ServerLevel level, Realm by, Realm on, Vec3 front) {
        this.level = level;
        this.by = by;
        this.on = on;
        this.front = front;
        this.began = level.getGameTime();
    }

    public static void clear() {
        ALL.clear();
    }

    @Nullable
    public static Fray at(Realm on) {
        for (Fray f : ALL) if (f.on.centre().equals(on.centre())) return f;
        return null;
    }

    private static net.minecraft.network.chat.MutableComponent text(String key, Object... with) {
        return Component.translatable("fray." + DragonRealms.ID + "." + key, with);
    }

    /** @param bodies who comes, if they are already there; null to bring them here. @return whether they have found the ground for it */
    public static boolean begin(ServerLevel level, Realm by, Realm on, @Nullable List<Citizen> bodies, int many) {
        if (at(on) != null) return false;
        Vec3 way = Vec3.atCenterOf(by.centre()).subtract(Vec3.atCenterOf(on.centre())).multiply(1, 0, 1).normalize(), start = null, front = null;
        if (bodies != null && !bodies.isEmpty()) {
            start = bodies.getFirst().position();
            way = start.subtract(Vec3.atCenterOf(on.centre())).multiply(1, 0, 1).normalize();
        }
        BlockPos gate = on.kind().walled() ? Gates.outside(on) : null;
        if (gate != null) way = Vec3.atCenterOf(gate).subtract(Vec3.atCenterOf(on.centre())).multiply(1, 0, 1).normalize();
        double reach = gate != null ? Math.sqrt(gate.distToCenterSqr(Vec3.atCenterOf(on.centre()).with(net.minecraft.core.Direction.Axis.Y, gate.getY() + 0.5))) : on.kind().radius * 0.8;
        for (int i = 0; i < 12 && front == null; i++) {
            Vec3 d = way.yRot((float) ((i + 1) / 2 * (i % 2 == 0 ? 1 : -1) * Math.PI / 7));
            Vec3 c = Vec3.atCenterOf(on.centre()), f = c.add(d.scale(reach)), s = c.add(d.scale(reach + 26));
            BlockPos a = Roads.surface(level, f.x, f.z), b = Roads.surface(level, s.x, s.z);
            if (a == null || Math.abs(a.getY() - on.centre().getY()) > 20) continue;
            if (start == null && (b == null || Math.abs(a.getY() - b.getY()) > 14 || !level.getFluidState(b.below()).isEmpty())) continue;
            front = Vec3.atBottomCenterOf(a);
            if (start == null) start = Vec3.atBottomCenterOf(b);
        }
        if (front == null || start == null) return false;
        Fray fray = new Fray(level, by, on, front);
        if (bodies != null) for (Citizen c : bodies) {
            fray.enlist(c.position(), c.guise().job().fights ? c.guise() : c.guise().dressed(Job.GUARD));
            c.discard();
        }
        else for (int i = 0; i < many; i++) {
            BlockPos at = Roads.place(level, start, 0, 6);
            if (at != null) fray.enlist(Vec3.atBottomCenterOf(at), Guise.born(i == 0 && many > 4 && by.kind().walled() ? Job.KNIGHT : Job.GUARD, by.race(), by.faith(), by.kind(), by.seed(), level.getRandom().nextLong() | 1));
        }
        if (fray.band.isEmpty()) return false;
        ALL.add(fray);
        fray.call();
        for (ServerPlayer player : level.players()) if (fray.near(player)) {
            player.sendSystemMessage(text("comes", by.name(), on.name()).withColor(0xFF8060));
            level.playSound(null, player, SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 1.1F, 0.95F);
        }
        fray.band.getFirst().say("fray." + DragonRealms.ID + ".shout." + level.getRandom().nextInt(4));
        return true;
    }

    private boolean near(ServerPlayer player) {
        return player.position().subtract(this.front).horizontalDistance() < this.on.kind().radius + 80;
    }

    private void enlist(Vec3 at, Guise guise) {
        Citizen one = People.CITIZEN.get().create(this.level, EntitySpawnReason.EVENT);
        if (one == null) return;
        one.setPos(at.x, at.y, at.z);
        one.become(guise);
        one.banner = this.by;
        one.role("soldier");
        one.guest = true;
        one.leaves = this.level.getGameTime() + 6000;
        one.home = BlockPos.containing(this.front);
        this.level.addFreshEntity(one);
        this.band.add(one);
        one.fight.search(this.front, LASTS);
    }

    /** Those of the watch who are close come out; if there are too few, others who were on their rounds. */
    private void call() {
        Town town = Town.of(this.level, this.on);
        int most = this.band.size() + (this.on.kind().walled() ? 1 : 0);
        town.guards().stream().filter(c -> !c.fight.on() && !c.routine.follows() && !c.isCaptive() && c.job() != Job.KNIGHT).sorted(java.util.Comparator.comparingDouble(c -> c.distanceToSqr(this.front))).limit(most).forEach(this.men::add);
        while (this.men.size() < Math.max(2, most - 1)) {
            Citizen more = People.reinforce(this.level, this.on, Job.GUARD, this.front.add(Vec3.atCenterOf(this.on.centre()).subtract(this.front).multiply(1, 0, 1).normalize().scale(10)));
            if (more == null) break;
            this.men.add(more);
        }
        for (Citizen c : this.men) {
            // who watches at the other end of the place is let through a door that nobody sees
            if (c.distanceToSqr(this.front) > 60 * 60 && Routine.unseen(this.level, c.position())) {
                BlockPos at = Roads.place(this.level, this.front, 4, 14);
                if (at != null) c.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            }
            c.fight.search(this.front, LASTS);
        }
        town.alert(LASTS);
        if (!this.men.isEmpty()) Said.tell(this.men.getFirst(), Said.pick("fray." + DragonRealms.ID + ".answer", this.level.getRandom()));
        this.level.playSound(null, this.on.centre(), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3, 1);
    }

    // ---- every second

    public static void tick(ServerLevel level) {
        for (Fray f : List.copyOf(ALL)) if (f.level == level) f.tick();
    }

    private static boolean stands(Citizen c) {
        return c.isAlive() && !c.isRemoved() && !c.isCaptive();
    }

    private void tick() {
        long age = this.level.getGameTime() - this.began;
        int left = (int) this.band.stream().filter(Fray::stands).count(), men = (int) this.men.stream().filter(Fray::stands).count();
        if (left > 0 && men > 0 && age < LASTS && !this.over && this.level.players().stream().anyMatch(this::near)) {
            // whoever has lost sight of the others looks for them again
            if (age % 200 < 20) for (List<Citizen> side : List.of(this.band, this.men)) for (Citizen c : side) if (stands(c) && !c.fight.on() && !c.fight.seeks()) c.fight.search(this.front, 600);
            return;
        }
        ALL.remove(this);
        boolean won = !this.over && left > men;
        this.end(won);
        if (!this.over) Wars.fought(this.level, this.by, this.on, won);
        this.reward(won);
    }

    private void end(boolean won) {
        long now = this.level.getGameTime();
        Town.of(this.level, this.on).alert(0);
        Vec3 away = this.front.add(this.front.subtract(Vec3.atCenterOf(this.on.centre())).multiply(1, 0, 1).normalize().scale(120));
        boolean said = false;
        for (Citizen c : this.band) {
            if (c.isRemoved() || !c.isAlive()) continue;
            c.fight.rest();
            c.leaves = now + 1600;
            if (c.isCaptive()) continue;
            if (!said) Said.tell(c, Said.pick("fray." + DragonRealms.ID + (won ? ".won" : ".retreat"), c.getRandom()));
            said = true;
            c.routine.travel(away);
        }
        for (Citizen c : this.men) {
            if (c.isRemoved() || !c.isAlive()) continue;
            c.fight.rest();
            if (c.isCaptive()) c.captive(false);
            c.setHealth(Math.max(c.getHealth(), c.getMaxHealth() * 0.4F));
            if (c.guest) c.leaves = now + 900;
            if (!won) c.act(Act.CHEER);
        }
    }

    private void reward(boolean won) {
        for (var entry : this.helped.entrySet()) if (this.level.getServer().getPlayerList().getPlayer(entry.getKey()) instanceof ServerPlayer player) {
            int n = entry.getValue(), pay = Math.min(28, 5 + 4 * n);
            Law.regard(player, this.on, 6 + 2 * Math.min(4, n), 100);
            if (won) continue;
            Wares.give(player, new ItemStack(Items.EMERALD, pay));
            player.sendSystemMessage(text("thanks", this.on.name(), pay).withColor(0xA8E8A0));
            Chimes.tell(player, Chimes.CONQUEST);
            Skill.teach(player, "defend", 30);
            Tidings.tell(this.level, this.on, Tidings.Sort.DEFENDED, 0, player.getGameProfile().name(), Component.empty(), player.getUUID());
        }
    }

    /** They have made peace while the bands stood before each other. */
    public static void over(Realm a, Realm b) {
        for (Fray f : ALL) if (f.by.centre().equals(a.centre()) && f.on.centre().equals(b.centre()) || f.by.centre().equals(b.centre()) && f.on.centre().equals(a.centre())) f.over = true;
    }

    // ---- blows

    /** Whether two people are on different sides of a war. */
    static boolean foes(Citizen a, Citizen b) {
        if (a.banner == null && b.banner == null || a.isCaptive() || b.isCaptive()) return false;
        Realm x = a.banner != null ? a.banner : a.realm(), y = b.banner != null ? b.banner : b.realm();
        return x != null && y != null && dragonrealms.accord.Accords.hostile((ServerLevel) a.level(), x, y);
    }

    /** Somebody would fall. In a war between neighbours they give up instead. @return whether they have */
    static boolean yields(Citizen who, @Nullable Entity by) {
        for (Fray f : ALL) {
            boolean comes = f.band.contains(who);
            if (!comes && !f.men.contains(who)) continue;
            if (who.isCaptive()) return by instanceof Citizen;
            // only the hand of the other side, or that of a player who fights at the side of those who live there, is so kind
            if (!(by instanceof Citizen) && !(by instanceof ServerPlayer && comes)) return false;
            who.fight.rest();
            who.setHealth(Math.max(2, who.getMaxHealth() * 0.15F));
            who.captive(true);
            f.down.add(who);
            Said.tell(who, Said.pick("fray." + DragonRealms.ID + ".yield", who.getRandom()));
            ServerPlayer player = by instanceof ServerPlayer p ? p : by instanceof dragonrealms.bond.Companion mate && mate.lead() instanceof ServerPlayer lead ? lead : null;
            if (comes && player != null) {
                f.helped.merge(player.getUUID(), 1, Integer::sum);
                Wars.felled(player, f.by, f.on);
                dragonrealms.crime.Errands.felled(player);
            }
            return true;
        }
        return false;
    }

    /** One of the enemies who has given up gets a hand instead of a blow. */
    public static void spared(ServerPlayer player, Citizen who) {
        who.captive(false);
        who.setHealth(who.getMaxHealth() * 0.5F);
        who.leaves = player.level().getGameTime() + 900;
        Vec3 away = who.position().add(who.position().subtract(player.position()).multiply(1, 0, 1).normalize().scale(90));
        who.routine.travel(away);
    }

    /** How it goes, for who asks. */
    public String story() {
        return this.by.name() + " on " + this.on.name() + ": " + this.band.stream().filter(Fray::stands).count() + "/" + this.band.size() + " against " + this.men.stream().filter(Fray::stands).count() + "/" + this.men.size() + ", down " + this.down.size();
    }
}
