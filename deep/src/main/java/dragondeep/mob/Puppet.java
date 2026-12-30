package dragondeep.mob;

import dragondeep.DragonDeep;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import olympus.rig.Animator;
import olympus.rig.Rig;
import org.jspecify.annotations.Nullable;

/** The rig of a creature that is no {@link olympus.rig.RigMob}, because it is a horse or a moth and no monster. The number of its move goes to the clients through a field of its own. */
public final class Puppet {
    public final Rig rig;
    public final Animator animator = new Animator();
    private final LivingEntity who;
    private final EntityDataAccessor<Integer> move;
    /** ticks of the walk for every block, and how much of the look of its head is left during a move */
    private final float stride;
    public final float gaze;
    private int seen;

    Puppet(LivingEntity who, String rig, EntityDataAccessor<Integer> move, float stride, float gaze) {
        this.who = who;
        this.rig = Rig.get(DragonDeep.ID + ":" + rig);
        this.move = move;
        this.stride = stride;
        this.gaze = gaze;
    }

    /** Starts a move, or stops the one of now with null. */
    void play(@Nullable String name) {
        int number = name == null ? 0 : this.rig.names.indexOf(name) + 1;
        this.who.getEntityData().set(this.move, ((this.who.getEntityData().get(this.move) >> 8) + 1 & 0xFFFF) << 8 | number);
    }

    @Nullable String playing() {
        int number = this.who.getEntityData().get(this.move) & 255;
        return number == 0 ? null : this.rig.names.get(number - 1);
    }

    /** Every tick, on the client. */
    void tick() {
        int now = this.who.getEntityData().get(this.move);
        if (now != this.seen) {
            this.seen = now;
            String name = this.playing();
            this.animator.play(name == null ? null : this.rig.move(name));
            if (this.who.tickCount <= 1) this.animator.weight = 1;
        }
        float speed = (float) Mth.length(this.who.getX() - this.who.xo, 0, this.who.getZ() - this.who.zo);
        this.animator.tick(1, Math.min(speed, 1), this.stride);
    }

    /** Falls down as its rig knows, and is gone when that is over. @return whether it is over */
    boolean dies() {
        if (this.who.deathTime == 0 && !this.who.level().isClientSide()) this.play("death");
        return ++this.who.deathTime >= this.rig.move("death").length;
    }
}
