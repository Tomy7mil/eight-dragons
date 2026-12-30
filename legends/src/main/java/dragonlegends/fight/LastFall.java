package dragonlegends.fight;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonelements.arcane.ArcaneDragonEntity;
import dragonelements.arcane.ArcaneElement;
import dragonelements.arcane.StarParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The dragon of the End is an arcane dragon, the father of them all, and it dies like one: it falls out of the sky onto
 * its island and lies there, and whoever has killed it takes its scales, its blood, its heart and in the end its skull.
 */
public final class LastFall {
    /** blocks for 16 units of its body, and its age in days: the oldest there are */
    public static final float SIZE = 4.4F;
    private static final int AGE = 128;

    private record Way(Vec3 from, Vec3 to, float yaw, float turn, int begin, int ticks) {
    }

    private static final Map<EnderDragon, Way> ALL = new WeakHashMap<>();

    private LastFall() {
    }

    /** Makes an arcane dragon look like it. */
    public static void dress(DragonBaseEntity body) {
        body.setAgeInDays(AGE);
        body.setVariant("midnight");
        body.setGender(true);
        var scale = body.getAttribute(Attributes.SCALE);
        if (scale != null) scale.setBaseValue(SIZE * 3 / body.getRenderSize());
    }

    /** One tick of the death that the game would have it rise in. */
    public static void tick(EnderDragon d) {
        if (!(d.level() instanceof ServerLevel level)) return;
        Way w = ALL.computeIfAbsent(d, LastFall::begin);
        if (w.ticks > 0) {
            float x = Math.min(1, (d.dragonDeathTime - w.begin) / (float) w.ticks), far = 1 - (float) Math.pow(1 - x, 1.5);
            boolean over = x >= 1;
            d.setPos(Mth.lerp(far, w.from.x, w.to.x), Mth.lerp(x * x, w.from.y, w.to.y), Mth.lerp(far, w.from.z, w.to.z));
            d.setYRot(w.yaw + w.turn * Math.min(1, x * 1.6F));
            d.setDeltaMovement(Vec3.ZERO);
            if (over && d.dragonDeathTime - w.begin == w.ticks) level.playSound(null, d.getX(), d.getY(), d.getZ(), SoundEvents.GENERIC_EXPLODE.value(), d.getSoundSource(), 6, 0.5F);
        }
        if (d.dragonDeathTime > w.begin + w.ticks && d.dragonDeathTime % 3 == 0)
            level.sendParticles(new StarParticleType(1.6F), true, true, d.getX(), d.getY() + 2, d.getZ(), 5, 4, 1.4, 4, 0.05);
    }

    private static Way begin(EnderDragon d) {
        Vec3 from = d.position();
        Vec3 to = Legends.of(d) instanceof DragonFight fight ? fight.grave() : null;
        if (to == null) return new Way(from, from, d.getYRot(), 0, d.dragonDeathTime, 0);
        double high = Math.max(0, from.y - to.y), wide = to.subtract(from).horizontalDistance();
        if (high < 1 && wide < 1) return new Way(from, from, d.getYRot(), 0, d.dragonDeathTime, 0);
        // it dives on in the direction in which it falls
        float yaw = (float) (Mth.atan2(to.x - from.x, -(to.z - from.z)) * Mth.RAD_TO_DEG), turn = wide < 4 ? 0 : Mth.wrapDegrees(yaw - d.getYRot());
        int ticks = (int) Math.clamp(Math.max(14 + 6.2 * Math.sqrt(high), wide * 0.95), 16, Math.max(16, 150 - d.dragonDeathTime));
        return new Way(from, to, d.getYRot(), turn, d.dragonDeathTime, ticks);
    }

    /** Its light is gone; what lies there now can be harvested like any other dragon. */
    public static @Nullable ArcaneDragonEntity leave(EnderDragon d) {
        ALL.remove(d);
        if (!(d.level() instanceof ServerLevel level)) return null;
        ArcaneDragonEntity body = ArcaneElement.DRAGON.get().create(level, EntitySpawnReason.EVENT);
        if (body == null) return null;
        dress(body);
        body.snapTo(d.getX(), d.getY() + 0.05, d.getZ(), d.getYRot() + 180, 0);
        body.yBodyRot = body.yHeadRot = body.getYRot();
        body.setPersistenceRequired();
        body.setHealth(0);
        body.setDeathStage(0);
        body.setModelDead(true);
        level.addFreshEntity(body);
        return body;
    }
}
