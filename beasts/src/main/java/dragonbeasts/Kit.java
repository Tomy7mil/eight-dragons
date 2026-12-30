package dragonbeasts;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import olympus.Theme;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/** All the tricks of one kind of creature. */
public final class Kit {
    public final List<Trick> tricks;
    final Theme theme;
    /** what a blow of it is worth when that is not one of its attributes */
    final float blow;
    /** who it fights against; not everybody has a target of their own */
    Function<Mob, @Nullable LivingEntity> prey = Mob::getTarget;

    /**
     * What is different for a creature of another mod that is one of these in another body: the colour of its warnings, what it does where the first one sets on fire,
     * and what is in the air, in a wound and to be heard in the place of what the first one has there.
     */
    public record Other(Theme theme, ObjFloatConsumer<LivingEntity> burn, UnaryOperator<ParticleOptions> air, UnaryOperator<Holder<MobEffect>> wound, UnaryOperator<SoundEvent> voice) {
        static final Other NONE = new Other(Theme.FIRE, LivingEntity::igniteForSeconds, p -> p, e -> e, s -> s);
    }

    public interface ObjFloatConsumer<T> {
        void accept(T what, float much);
    }

    final Other other;

    Kit(Theme theme, double blow, Trick... tricks) {
        this.theme = theme;
        this.blow = (float) blow;
        this.tricks = List.of(tricks);
        this.other = Other.NONE;
    }

    /** The very same tricks, as strong and as often. */
    Kit(Kit twin, Other other) {
        this.theme = other.theme;
        this.blow = twin.blow;
        this.tricks = twin.tricks;
        this.prey = twin.prey;
        this.other = other;
    }

    /** It has no quarrel with anybody, but it remembers for some seconds who has hurt it. */
    Kit revenge() {
        this.prey = m -> {
            LivingEntity by = m.getLastHurtByMob();
            return by != null && m.tickCount - m.getLastHurtByMobTimestamp() < 120 && m.canAttack(by) ? by : null;
        };
        return this;
    }

    /** Whoever rides it says against whom. */
    Kit ridden() {
        this.prey = m -> m.getFirstPassenger() instanceof Mob rider ? rider.getTarget() : m.getTarget();
        return this;
    }
}
