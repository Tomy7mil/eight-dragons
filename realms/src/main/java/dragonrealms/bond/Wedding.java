package dragonrealms.bond;

import dragonheroes.Chimes;
import dragonrealms.DragonRealms;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import dragonrealms.people.Talk.Answer;
import dragonrealms.people.Talk.Choice;
import dragonrealms.people.Wares;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Two who say yes before a priest of either church, or by the old rite, with the people of the place around them. */
final class Wedding {
    private static final int COST = 12;
    private static final List<Wedding> ALL = new ArrayList<>();

    private final ServerPlayer player;
    private final Citizen priest;
    /** they may take on another body in the middle of it */
    private LivingEntity other;
    private int time, patience;
    /** what the player promises is asked once, and as long as it is said all wait */
    private boolean asked, waits;

    private Wedding(ServerPlayer player, Citizen priest, LivingEntity other) {
        this.player = player;
        this.priest = priest;
        this.other = other;
    }

    static void clear() {
        ALL.clear();
    }

    /** Two players who are one house go to a priest to be two again. */
    static List<Choice> parts(ServerPlayer player, Citizen priest) {
        UUID wed = priest.job() != Job.PRIEST || priest.bonded() ? null : Bonds.of(player).partner(player.getUUID());
        if (wed == null) return List.of();
        return List.of(Words.choice("part", Words.text("vow.part"), null, true, () -> Answer.ask(Words.text("vow.part.sure"), List.of(Words.choice("part/yes", Words.text("part.yes"), null, true, () -> {
            Kinship.leave(player, wed);
            return Answer.say(Words.text("vow.part.done"));
        }).unkind(), Words.choice("part/no", Words.text("part.no"), null, true, () -> Answer.say(Words.text("vow.part.stay")))))).unkind());
    }

    static List<Choice> weddings(ServerPlayer player, Citizen priest) {
        if (priest.job() != Job.PRIEST || priest.bonded()) return List.of();
        Bonds bonds = Bonds.of(player);
        UUID me = player.getUUID();
        boolean promised = bonds.ties(me).values().stream().anyMatch(t -> t.stage == Tie.Stage.ENGAGED) || bonds.promised(me) != null;
        if (bonds.partner(me) != null || !promised) return List.of();
        LivingEntity other = partner(player);
        return List.of(Words.choice("wedding", Words.text(bonds.promised(me) != null ? "union" : "wedding"), other == null ? Words.text("wedding.alone") : Words.text("love.dinner.cost", COST), other != null, () -> {
            if (partner(player) == null) return Answer.say(Words.text("wedding.alone"));
            if (!Wares.pay(player, COST)) return Answer.say(Words.text("wedding.poor", COST));
            ALL.add(new Wedding(player, priest, partner(player)));
            return new Answer(null, false);
        }).now(93));
    }

    /** The promised one, if they stand close enough. */
    @Nullable
    private static LivingEntity partner(ServerPlayer player) {
        Bonds bonds = Bonds.of(player);
        for (var e : bonds.ties(player.getUUID()).entrySet()) {
            if (e.getValue().stage != Tie.Stage.ENGAGED) continue;
            for (Citizen c : player.level().getEntitiesOfClass(Citizen.class, player.getBoundingBox().inflate(28, 8, 28), c -> c.soul() == e.getKey() && c.awake())) return c;
        }
        UUID promised = Bonds.of(player).promised(player.getUUID());
        if (promised != null && player.level().getPlayerByUUID(promised) instanceof ServerPlayer p && p.distanceToSqr(player) < 28 * 28) return p;
        return null;
    }

    static void tick(ServerLevel level) {
        ALL.removeIf(w -> w.player.level() == level && w.step(level));
    }

    private boolean step(ServerLevel level) {
        if (!this.player.isAlive() || this.player.hasDisconnected() || !this.other.isAlive() || this.other.isRemoved() || !this.priest.isAlive() || this.player.distanceToSqr(this.other) > 40 * 40) return true;
        if (this.time == 372 && !this.asked && this.other instanceof Citizen c) {
            this.asked = this.waits = true;
            dragonrealms.date.Vow.begin(this.player, Bonds.of(this.player).meet(c), c, () -> this.waits = false);
        }
        if (this.waits && this.patience++ < 1500) return false;
        this.waits = false;
        int t = this.time++;
        String faith = this.priest.faith().id();
        Vec3 before = this.priest.position().add(Vec3.directionFromRotation(0, this.priest.getYRot()).scale(2.4)), side = Vec3.directionFromRotation(0, this.priest.getYRot() + 90).scale(0.75);
        if (t == 0) {
            level.playSound(null, this.priest, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3, 1);
            this.priest.worship(this.player.blockPosition(), this.priest.blockPosition(), 620);
            // the people of the place come to see it
            List<Citizen> guests = level.getEntitiesOfClass(Citizen.class, this.priest.getBoundingBox().inflate(40, 8, 40), c -> c != this.other && c != this.priest && !c.bonded() && c.awake());
            int n = 0;
            for (Citizen c : guests) {
                if (n >= 14) break;
                int row = n / 5, seat = n % 5 - 2;
                Vec3 at = Ground.floor(level, before.add(Vec3.directionFromRotation(0, this.priest.getYRot()).scale(2.2 + row * 1.5)).add(side.scale(seat * 1.8)), 2);
                if (at == null) continue;
                c.worship(this.priest.blockPosition(), net.minecraft.core.BlockPos.containing(at), 620);
                n++;
            }
        }
        if (this.other instanceof Companion mate && t < 560 && mate.drive == null) {
            Vec3 at = Ground.floor(level, this.player.position().add(this.player.getLookAngle().horizontal().normalize().scale(1.15)), 1);
            mate.wits.attend(at == null ? mate.position() : at, this.player, 20);
        }
        // two players hear nothing of love: they make one house out of two
        boolean friends = this.other instanceof ServerPlayer;
        String key = friends ? "bond.dragon_realms.union." : "bond.dragon_realms.wedding." + faith + ".";
        if (t % 90 == 30 && t < 360) {
            int line = t / 90;
            if (Said.count(key.substring(0, key.length() - 1)) > line) Said.tell(this.priest, net.minecraft.network.chat.Component.translatable(key + line, this.player.getDisplayName(), this.other.getDisplayName()));
        }
        if (t == 400) {
            Said.tell(this.other instanceof Citizen c ? c : this.priest, Words.text(friends ? "union.yes" : "wedding.yes"));
            Chimes.tell(this.player, Chimes.BOND);
        }
        if (t == 460) this.join(level);
        if (t >= 460 && t % 4 == 0) for (LivingEntity e : new LivingEntity[]{this.player, this.other}) {
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, e.getX(), e.getY() + 2.6, e.getZ(), 5, 1.4, 0.4, 1.4, 0.02);
            if (t % 20 == 0 && !(this.other instanceof ServerPlayer)) level.sendParticles(ParticleTypes.HEART, e.getX(), e.getY() + 2, e.getZ(), 2, 0.4, 0.2, 0.4, 0);
        }
        if (t >= 460 && t % 40 == 0) for (Citizen c : level.getEntitiesOfClass(Citizen.class, this.priest.getBoundingBox().inflate(16, 6, 16), c -> c != this.priest && c != this.other && c.awake())) {
            c.act(Act.CHEER);
            if (c.getRandom().nextInt(4) == 0) Said.tell(c, Said.pick("bond.dragon_realms." + (friends ? "union" : "wedding") + ".guest", c.getRandom()));
        }
        if (t == 480 || t == 520 || t == 580) this.rocket(level);
        if (t % 30 == 0 && t >= 460) level.playSound(null, this.priest, SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 3, t % 60 == 0 ? 1.2F : 1);
        // the whole place stands around them: whoever wants to opens the dance
        if (t == 640 && this.wed != null && this.wed.body instanceof Companion body && !body.isRemoved()) {
            Soul soul = this.wed;
            Vows.ask(this.player, "wedding", dragonrealms.date.Story.first(soul), (p, yes) -> {
                if (yes && soul.body instanceof Companion now && !now.isRemoved()) dragonrealms.date.Dance.open(p, now);
            });
        }
        return t > 680;
    }

    @Nullable
    private Soul wed;

    private void rocket(ServerLevel level) {
        ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
        boolean dark = this.priest.faith() == Faith.SATANIC;
        stack.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(new FireworkExplosion(FireworkExplosion.Shape.LARGE_BALL, dark ? it.unimi.dsi.fastutil.ints.IntList.of(0xC8202C, 0x401010) : it.unimi.dsi.fastutil.ints.IntList.of(0xF8D0DC, 0xFFFFFF, 0xF0C050), it.unimi.dsi.fastutil.ints.IntList.of(0xF0A0B8), true, true))));
        Vec3 at = this.priest.position().add(level.getRandom().nextGaussian() * 3, 1, level.getRandom().nextGaussian() * 3);
        if (level.canSeeSky(net.minecraft.core.BlockPos.containing(at))) level.addFreshEntity(new FireworkRocketEntity(level, at.x, at.y, at.z, stack));
    }

    private void join(ServerLevel level) {
        Bonds bonds = Bonds.of(this.player);
        int day = Friendship.day(this.player);
        Folks.give(this.player, new ItemStack(BondContent.RING.get()));
        award(this.player, "wed");
        Leader.teach(this.player, "wed", 60);
        if (this.other instanceof ServerPlayer p) {
            bonds.unpromise(this.player.getUUID());
            bonds.marry(this.player.getUUID(), p.getUUID(), day);
            Kinship.joined(this.player, p);
            Folks.give(p, new ItemStack(BondContent.RING.get()));
            award(p, "wed");
            Leader.teach(p, "wed", 60);
            for (ServerPlayer one : new ServerPlayer[]{this.player, p}) BondNet.scene(one, "kin", Words.text("scene.union"), List.of(Words.text("scene.union.0", (one == p ? this.player : p).getDisplayName()), Words.text("scene.wedding.1"), Words.text("scene.union.2")), -1);
        } else if (this.other instanceof Citizen c) {
            Soul soul = bonds.meet(c);
            Tie tie = bonds.bind(this.player.getUUID(), soul.id);
            tie.stage = Tie.Stage.MARRIED;
            tie.since = day;
            tie.love = Math.max(tie.love, 85);
            tie.seen = day;
            soul.remember("wedding");
            soul.wage = 0;
            soul.until = 0;
            if (c instanceof Companion mate) mate.wits.gesture(Act.KISS_CHEEK, 60, this.player);
            // from now on they belong together, wherever that is
            else if (Band.outing(this.player, c, 0)) soul.outing = "";
            Bonds.of(this.player).sort();
            this.wed = soul;
            if (soul.body instanceof Companion body && !body.isRemoved()) this.other = body;
        }
        dragonrealms.people.Tidings.tell(level, this.priest.realm(), dragonrealms.people.Tidings.Sort.WEDDING, this.other instanceof Citizen c ? c.soul() : 0, this.player.getGameProfile().name(), this.other.getDisplayName(), this.player.getUUID());
        level.getServer().getPlayerList().broadcastSystemMessage(Words.text(this.other instanceof ServerPlayer ? "news.union" : "news.wedding", this.player.getDisplayName(), this.other.getDisplayName()).withColor(0xF8C0D0), false);
    }

    static void award(ServerPlayer player, String name) {
        var advancement = player.level().getServer().getAdvancements().get(DragonRealms.id("bond/" + name));
        if (advancement != null) for (String left : player.getAdvancements().getOrStartProgress(advancement).getRemainingCriteria()) player.getAdvancements().award(advancement, left);
    }
}
