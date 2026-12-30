package dragonrealms.date;

import dragonrealms.bond.Companion;
import dragonrealms.bond.Ground;
import dragonrealms.bond.Stride;
import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/** One of those who play a part in an evening: walks to a place, sits down, and does with the body what the scene asks for. */
final class Actor implements Drive {
    final Citizen body;
    /** where to go, and where to look from there */
    @Nullable
    private Vec3 goal;
    private float yaw;
    private Venue.@Nullable Seat seat;
    private boolean seated, free;
    private Act rest = Act.IDLE, now;
    private int until, tries;
    @Nullable
    LivingEntity eyes;
    @Nullable
    Vec3 far;
    @Nullable
    Consumer<ServerPlayer> clicked;

    Actor(Citizen body) {
        this.body = body;
        Folks.drop(body);
        if (body instanceof Companion mate) {
            mate.chores.stop();
            mate.stride.stop();
        }
        body.drive = this;
        this.hold(ItemStack.EMPTY);
        if (!(body instanceof Companion)) {
            this.helmet = body.getItemBySlot(EquipmentSlot.HEAD).copy();
            this.shield = body.getItemBySlot(EquipmentSlot.OFFHAND).copy();
            body.hold(EquipmentSlot.HEAD, ItemStack.EMPTY);
            body.hold(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    /** what is laid aside meanwhile */
    private ItemStack helmet = ItemStack.EMPTY, shield = ItemStack.EMPTY;

    /** goes along with a player for now, as they always do */
    private boolean loose;

    boolean gone() {
        return this.body.isRemoved() || !this.body.isAlive() || this.free || !this.loose && this.body.drive != this;
    }

    void loose(boolean on) {
        if (this.loose == on) return;
        this.loose = on;
        this.body.drive = on ? null : this;
    }

    void sit(Venue.Seat at, Act rest) {
        this.rise();
        this.seat = at;
        this.goal = at.out();
        this.yaw = at.yaw();
        this.rest = rest;
        this.tries = 0;
    }

    void go(@Nullable Vec3 to, float yaw) {
        this.rise();
        this.seat = null;
        this.goal = to;
        this.yaw = yaw;
        this.tries = 0;
    }

    boolean seated() {
        return this.seated;
    }

    boolean there() {
        return this.goal == null || this.seated || this.body.position().distanceToSqr(this.goal) < 0.09;
    }

    /** Does that for a while, and then again what one does there. */
    void act(Act act, int ticks) {
        this.now = act;
        this.until = this.body.tickCount + ticks;
    }

    void rest(Act act) {
        this.rest = act;
    }

    void hold(ItemStack stack) {
        if (this.body instanceof Companion mate) {
            mate.prop = stack;
            mate.dress();
        } else this.body.hold(EquipmentSlot.MAINHAND, stack);
    }

    @Override
    public void touched(ServerPlayer by, Citizen who) {
        if (this.clicked != null) this.clicked.accept(by);
    }

    @Override
    public boolean tick(ServerLevel level, Citizen who) {
        if (this.free) return false;
        if (this.now != null && who.tickCount > this.until) this.now = null;
        Act act = this.now != null ? this.now : this.rest;
        if (this.seated) {
            who.setDeltaMovement(Vec3.ZERO);
            if (who.position().distanceToSqr(this.seat.at()) > 1.0E-4) who.setPos(this.seat.at());
            who.setYRot(this.yaw);
            who.setYBodyRot(this.yaw);
            who.act(act);
        } else if (this.goal != null) this.walk(level, who, act);
        else who.act(act);
        if (this.eyes != null && !this.eyes.isRemoved()) who.getLookControl().setLookAt(this.eyes, 25, 25);
        else if (this.far != null) who.getLookControl().setLookAt(this.far.x, this.far.y, this.far.z, 10, 10);
        return true;
    }

    private void walk(ServerLevel level, Citizen who, Act act) {
        double far = this.goal.distanceToSqr(who.position());
        if (far > (this.seat == null ? 0.09 : 0.9)) {
            this.tries++;
            who.act(Act.IDLE);
            Folks.doors(level, who);
            // the way is not found: nobody has to look at that
            if (this.tries > 160 && Folks.unseen(level, who.position()) && Folks.unseen(level, this.goal) || this.tries > 700 || far > 60 * 60) {
                who.getNavigation().stop();
                who.snapTo(this.goal.x, this.goal.y, this.goal.z, this.yaw, 0);
                who.needsSync = true;
                return;
            }
            boolean close = far < 2.2;
            if (who instanceof Companion mate) {
                if (!close) mate.stride.go(this.goal, Stride.WALK * 0.9, 0);
                else if (!mate.stride.idle()) mate.stride.stop();
            } else if (!close) {
                if (this.tries % 15 == 1 || who.getNavigation().isDone()) who.getNavigation().moveTo(this.goal.x, this.goal.y, this.goal.z, 0.95);
            } else who.getNavigation().stop();
            // the last steps are taken by hand, as nobody finds the way to half a block
            if (close) {
                Vec3 step = this.goal.subtract(who.position());
                double long_ = step.length();
                who.setPos(who.position().add(step.scale(Math.min(1, 0.1 / long_))));
                this.turn(who, this.yaw, 14);
            }
            return;
        }
        if (this.seat != null) {
            if (who instanceof Companion mate) mate.stride.stop();
            else who.getNavigation().stop();
            who.setNoGravity(true);
            who.noPhysics = true;
            who.setDeltaMovement(Vec3.ZERO);
            who.setPos(this.seat.at());
            who.face(this.yaw);
            who.needsSync = true;
            this.seated = true;
            who.act(act);
            return;
        }
        if (this.eyes != null) this.turn(who, who.yawTo(this.eyes.position()), 14);
        else this.turn(who, this.yaw, 14);
        who.act(act);
    }

    private void turn(Citizen who, float to, float most) {
        float yaw = net.minecraft.util.Mth.approachDegrees(who.getYRot(), to, most);
        who.setYRot(yaw);
        who.setYBodyRot(yaw);
    }

    /** On the feet again, beside the chair. */
    void rise() {
        if (!this.seated) return;
        this.seated = false;
        this.body.noPhysics = false;
        this.body.setNoGravity(false);
        Vec3 out = this.body.level() instanceof ServerLevel level && Ground.floor(level, this.seat.out(), 1) instanceof Vec3 floor ? floor : this.seat.out();
        this.body.setPos(out);
        this.body.needsSync = true;
        this.body.act(Act.IDLE);
    }

    /** Their own again. */
    void release() {
        if (this.free) return;
        this.rise();
        this.free = true;
        if (this.body.drive == this) this.body.drive = null;
        this.body.noPhysics = false;
        this.body.setNoGravity(false);
        if (this.body.isRemoved()) return;
        this.body.act(Act.IDLE);
        if (this.body instanceof Companion mate) {
            mate.prop = null;
            mate.dress();
        } else {
            this.body.hold(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.body.hold(EquipmentSlot.HEAD, this.helmet);
            this.body.hold(EquipmentSlot.OFFHAND, this.shield);
            Folks.arm(this.body);
        }
    }
}
