package com.iafenvoy.iceandfire.render.dragon;

import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.uranus.client.model.AdvancedModelBox;
import com.iafenvoy.uranus.client.model.TabulaModel;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** Writes a {@link Posture} into the cubes of the model of one type of dragon. */
public final class DragonBones {
    private static final int[] SWELLS = {Rig.BODY, Rig.NECK1, Rig.NECK2, Rig.NECK3};
    public final TabulaModel<?> model;
    private final Posture posture;
    private final AdvancedModelBox[] bones, extras;
    /** What females have different, in degrees, three for each of the extras. */
    private final float[] female;

    public DragonBones(TabulaModel<?> model, Rig.Poses poses, Map<String, float[]> male, Map<String, float[]> female) {
        this.model = model;
        this.posture = new Posture(new Rig(poses));
        String[] names = Rig.names(), more = this.posture.extras();
        this.bones = new AdvancedModelBox[names.length];
        for (int i = 0; i < names.length; i++) this.bones[i] = model.getCube(names[i]);
        this.extras = new AdvancedModelBox[more.length];
        this.female = new float[more.length * 3];
        for (int i = 0; i < more.length; i++) {
            this.extras[i] = model.getCube(more[i]);
            float[] m = male == null ? null : male.get(more[i]), f = female == null ? null : female.get(more[i]);
            if (m != null && f != null) for (int k = 0; k < 3; k++) this.female[i * 3 + k] = Ease.wrap(f[3 + k] - m[3 + k]);
        }
    }

    public void move(DragonBaseEntity dragon, float partial) {
        if (dragon.isNoAi() && !dragon.isModelDead()) {
            // those that a gorgon looked at stand still
            for (AdvancedModelBox cube : this.model.getCubes().values()) {
                cube.resetToDefaultPose();
                cube.setScale(1, 1, 1);
            }
            return;
        }
        LivingDragon living = LivingDragon.of(dragon);
        DragonMotion m = living.motion;
        Posture q = this.posture;
        q.make(m, partial);
        for (int i = 0; i < this.bones.length; i++) turn(this.bones[i], q.r[i * 3], q.r[i * 3 + 1], q.r[i * 3 + 2]);
        AdvancedModelBox body = this.bones[Rig.BODY];
        body.rotationPointX = q.x;
        body.rotationPointY = q.y;
        body.rotationPointZ = q.z;
        for (int i = 0; i < 4; i++) {
            float s = q.swell[i];
            this.bones[SWELLS[i]].setScale(s, s, 1 + (s - 1) * 0.3F);
        }
        boolean female = !dragon.isMale();
        for (int i = 0; i < this.extras.length; i++) {
            AdvancedModelBox c = this.extras[i];
            if (c == null) continue;
            float k = female ? 1 : 0;
            c.rotateAngleX = c.defaultRotationX + (float) Math.toRadians(q.extra[i * 3] + k * this.female[i * 3]);
            c.rotateAngleY = c.defaultRotationY + (float) Math.toRadians(q.extra[i * 3 + 1] + k * this.female[i * 3 + 1]);
            c.rotateAngleZ = c.defaultRotationZ + (float) Math.toRadians(q.extra[i * 3 + 2] + k * this.female[i * 3 + 2]);
        }
        this.mouth(living, m, q, partial);
    }

    private static void turn(AdvancedModelBox cube, float x, float y, float z) {
        if (cube == null) return;
        cube.rotateAngleX = (float) Math.toRadians(x);
        cube.rotateAngleY = (float) Math.toRadians(y);
        cube.rotateAngleZ = (float) Math.toRadians(z);
    }

    /** From the model to the world, the way the renderer goes. */
    private void mouth(LivingDragon living, DragonMotion m, Posture q, float p) {
        Vec3 at = toWorld(m, q.mouth[0], q.mouth[1], q.mouth[2], p), behind = toWorld(m, q.throat[0], q.throat[1], q.throat[2], p);
        living.drawn(at, at.subtract(behind).normalize());
    }

    private static Vec3 toWorld(DragonMotion m, float x, float y, float z, float p) {
        double size = m.unit, mx = x * size, my = (y - 24.016) * size, mz = z * size;
        double tip = Math.toRadians(m.tip(p)), turn = Math.toRadians(180 - m.heading(p));
        double ty = my * Math.cos(tip) - mz * Math.sin(tip), tz = my * Math.sin(tip) + mz * Math.cos(tip);
        double wx = -mx * Math.cos(turn) + tz * Math.sin(turn), wz = mx * Math.sin(turn) + tz * Math.cos(turn);
        return new Vec3(Ease.lerp(p, m.ox, m.x) + wx, Ease.lerp(p, m.oy, m.y) - ty, Ease.lerp(p, m.oz, m.z) + wz);
    }
}
