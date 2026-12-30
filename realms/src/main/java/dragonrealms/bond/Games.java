package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Age;
import dragonrealms.people.Folks;
import dragonrealms.people.Said;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** The day of a child: play, follow somebody around, look at a flower for a long time, sleep. */
final class Games {
    private final Child who;
    private int until, talks = 400, checks;
    @Nullable
    private Vec3 at;
    @Nullable
    private LivingEntity with;
    private Act act = Act.IDLE;
    @Nullable
    private BlockPos bed;
    /** goes hand in hand with a parent until then */
    private int walks;
    /** the lesson that goes on now, and until when */
    @Nullable
    String lesson;
    private int learns;

    Games(Child who) {
        this.who = who;
    }

    private void go(Vec3 to, double blocks) {
        if (this.who.tickCount % 8 != 0 && !this.who.getNavigation().isDone()) return;
        double mod = Feet.push(blocks) / this.who.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        this.who.getNavigation().moveTo(this.who.getNavigation().createPath(BlockPos.containing(to.x, to.y + 0.3, to.z), 0), mod);
    }

    private void stop() {
        this.who.getNavigation().stop();
    }

    void walk(int ticks) {
        this.walks = this.who.tickCount + ticks;
    }

    boolean walks() {
        return this.who.tickCount < this.walks;
    }

    void learn(String lesson, Act act) {
        this.lesson = lesson;
        this.learns = this.who.tickCount + 220;
        this.act = act;
        this.stop();
    }

    void tick(ServerLevel level) {
        int t = this.who.tickCount;
        Age age = this.who.age();
        Soul soul = this.who.bond();
        GlobalPos home = House.of(level.getServer(), soul);
        if (this.who.getVehicle() instanceof ServerPlayer p) {
            this.carried(p);
            return;
        }
        if (age == Age.BABY) {
            this.baby(level, home);
            return;
        }
        ServerPlayer parent = this.who.parent(28);
        boolean away = home == null || !home.dimension().equals(level.dimension()) || !home.pos().closerToCenterThan(this.who.position(), 40);
        // nothing bad may even come close
        if (t % 20 == 0 && home != null) {
            boolean danger = danger(level, this.who);
            if (away && (danger || !this.walks() || parent == null) || danger && !home.pos().closerToCenterThan(this.who.position(), 8)) {
                this.walks = 0;
                level.sendParticles(ParticleTypes.POOF, this.who.getX(), this.who.getY(0.5), this.who.getZ(), 8, 0.2, 0.3, 0.2, 0.01);
                this.who.home(level);
                return;
            }
        }
        if (this.who.visitor != null) {
            this.stop();
            this.who.face(this.who.visitor);
            this.who.act(Act.IDLE);
            return;
        }
        if (this.lesson != null) {
            this.who.act(this.act);
            if (parent != null) this.who.face(parent);
            if (t % 20 == 0) level.sendParticles(ParticleTypes.ENCHANT, this.who.getX(), this.who.getY(1), this.who.getZ(), 4, 0.3, 0.3, 0.3, 0.2);
            if (t < this.learns) return;
            Nursery.learnt(level, this.who, this.lesson, parent);
            this.lesson = null;
            this.act = Act.IDLE;
            this.until = 0;
        }
        if (this.walks() && parent != null) {
            this.along(parent);
            return;
        }
        int hour = Folks.hour(level);
        if (hour > 12600 && hour < 23400 && home != null) {
            this.sleep(level, home.pos());
            return;
        }
        if (this.who.isSleeping()) this.who.stopSleeping();
        this.bed = null;
        if (t > this.until) this.choose(level, home, parent, age);
        if (this.with != null && this.with.isAlive() && this.act != Act.LOOK) this.at = this.with.position();
        if (this.at != null && this.at.distanceToSqr(this.who.position()) > (this.with == null ? 1 : 5)) {
            this.who.act(this.act == Act.PLAY ? Act.PLAY : Act.IDLE);
            this.go(this.at, this.act == Act.PLAY ? 0.2 : 0.13);
        } else {
            this.stop();
            this.who.act(this.act);
            if (this.with != null) this.who.face(this.with);
            // round and round
            if (this.act == Act.PLAY && t % 50 == 0) this.at = Ground.floor(level, this.who.position().add(this.who.getRandom().nextGaussian() * 3, 0, this.who.getRandom().nextGaussian() * 3), 1);
        }
        if (--this.talks <= 0) {
            this.talks = 900 + this.who.getRandom().nextInt(1500);
            if (parent != null && parent.distanceToSqr(this.who) < 150) Said.tell(this.who, Said.pick("bond.dragon_realms.child." + age.id(), this.who.getRandom()));
        }
    }

    private static boolean danger(ServerLevel level, Child who) {
        return !level.getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(9, 4, 9), m -> m instanceof Enemy && m.isAlive() && m.getTarget() != null).isEmpty();
    }

    private void along(ServerPlayer parent) {
        double far = this.who.distanceTo(parent);
        this.who.act(far < 2 ? Act.HOLD_HANDS : Act.IDLE);
        this.watch(parent);
        if (far > 20) {
            Vec3 at = Ground.beside((ServerLevel) this.who.level(), parent, 1);
            if (at != null) this.who.snapTo(at.x, at.y, at.z);
        } else if (far > 1.5) {
            Vec3 side = Vec3.directionFromRotation(0, parent.getYRot() + 90).scale(0.9), to = Ground.floor((ServerLevel) this.who.level(), parent.position().add(side), 1);
            this.go(to == null ? parent.position() : to, far > 5 ? 0.36 : far > 2.5 ? 0.27 : 0.17);
        } else this.stop();
    }

    private void choose(ServerLevel level, @Nullable GlobalPos home, @Nullable ServerPlayer parent, Age age) {
        var dice = this.who.getRandom();
        this.until = this.who.tickCount + 200 + dice.nextInt(400);
        this.with = null;
        this.at = null;
        this.act = Act.IDLE;
        List<Child> others = level.getEntitiesOfClass(Child.class, this.who.getBoundingBox().inflate(16, 5, 16), c -> c != this.who && c.age() != Age.BABY);
        List<Animal> beasts = level.getEntitiesOfClass(Animal.class, this.who.getBoundingBox().inflate(10, 3, 10), a -> a.isAlive() && a.getMaxHealth() < 40);
        int what = dice.nextInt(10);
        if (what < 4) {
            this.act = Act.PLAY;
            if (!others.isEmpty()) this.with = others.get(dice.nextInt(others.size()));
        } else if (what < 6 && parent != null) {
            this.with = parent;
            this.act = age == Age.TEEN ? Act.LEAN : Act.LOOK;
        } else if (what == 6 && !beasts.isEmpty()) {
            this.with = beasts.get(dice.nextInt(beasts.size()));
            this.act = Act.CROUCH;
        } else if (what == 7) this.act = age == Age.SMALL ? Act.CROUCH : Act.READ;
        else if (what == 8 && age == Age.TEEN) this.act = Act.CARVE;
        if (this.with != null) return;
        List<BlockPos> floor = Ground.around(level, this.who.blockPosition(), age == Age.SMALL ? 5 : 9, 90);
        if (!floor.isEmpty()) this.at = Vec3.atBottomCenterOf(floor.get(dice.nextInt(floor.size())));
        if (home != null && this.at != null && !home.pos().closerToCenterThan(this.at, 18)) this.at = Vec3.atBottomCenterOf(home.pos());
    }

    private void sleep(ServerLevel level, BlockPos home) {
        if (this.who.isSleeping()) return;
        if (this.bed == null && --this.checks < 0) {
            this.checks = 60;
            this.bed = House.bed(level, home, this.who.position(), 14, null);
        }
        if (this.bed == null) {
            // on the rug before the fire
            this.stop();
            this.who.act(Act.CROUCH);
            return;
        }
        if (this.bed.distToCenterSqr(this.who.position()) > 5) {
            this.who.act(Act.IDLE);
            this.go(Vec3.atBottomCenterOf(this.bed), 0.14);
            if (this.who.getNavigation().isDone() && ++this.checks > 200) this.who.setPos(Vec3.atBottomCenterOf(this.bed).add(0, 0.6, 0));
            return;
        }
        this.stop();
        this.who.act(Act.IDLE);
        if (!this.who.startSleeping(this.bed)) this.bed = null;
    }

    /** In somebody's arms, or on their shoulders: it stays there until it is put down, wherever they go. Only when somebody is after them it is taken out of the way. */
    private void carried(ServerPlayer p) {
        int t = this.who.tickCount;
        this.who.setDeltaMovement(Vec3.ZERO);
        this.stop();
        this.who.act(Act.IDLE);
        boolean baby = this.who.age() == Age.BABY;
        if (t % 200 == 0) Nursery.joy(this.who, 2);
        // both arms around the bundle; whoever sits on the shoulders holds on by itself
        if (baby && t % 20 == 0) dragonrealms.date.Company.gesture(p, Act.CARRY, 40);
        if (t % 20 == 0 && Nest.danger(p)) {
            if (baby && p.getInventory().getFreeSlot() >= 0) {
                Nest.in(p, this.who);
                p.sendOverlayMessage(Words.text("child.nest.danger", this.who.getDisplayName()).withColor(0xE9D8B0));
            } else {
                p.sendOverlayMessage(Words.text("child.safe", this.who.getDisplayName()).withColor(0xE9D8B0));
                this.who.home(p.level());
            }
            return;
        }
        if (this.who.age() == Age.CHILD || this.who.age() == Age.SMALL) this.watch(p);
        if (--this.talks > 0) return;
        this.talks = 700 + this.who.getRandom().nextInt(1600);
        Said.tell(this.who, Said.pick("bond.dragon_realms.child." + this.who.age().id(), this.who.getRandom()));
    }

    /** by lesson: how long it has seen its parent do that, in half seconds */
    private final java.util.Map<String, Integer> watched = new java.util.HashMap<>();

    /** A child that goes along learns from what its parent does, without anybody telling it to. */
    private void watch(ServerPlayer parent) {
        if (this.who.tickCount % 10 != 0 || parent.getSwingAnimation(1) <= 0 && !parent.isUsingItem()) return;
        String lesson = Nursery.shows(parent.isUsingItem() ? parent.getUseItem() : parent.getMainHandItem());
        if (lesson.isEmpty() || this.watched.merge(lesson, 1, Integer::sum) < 40) return;
        this.watched.clear();
        Nursery.saw((ServerLevel) this.who.level(), this.who, lesson, parent);
    }

    /** In the cradle. */
    private void baby(ServerLevel level, @Nullable GlobalPos home) {
        this.who.setDeltaMovement(Vec3.ZERO);
        int t = this.who.tickCount;
        if (t % 40 == 0 && home != null && !(level.getBlockState(this.who.blockPosition()).getBlock() instanceof CradleBlock)) {
            BlockPos cradle = Nursery.free(level, home.pos());
            if (cradle != null) Nursery.lay(this.who, level, cradle);
        }
        if (--this.talks > 0) return;
        this.talks = 700 + this.who.getRandom().nextInt(1600);
        if (this.who.parent(14) != null) Said.tell(this.who, Said.pick("bond.dragon_realms.child.baby", this.who.getRandom()));
    }
}
