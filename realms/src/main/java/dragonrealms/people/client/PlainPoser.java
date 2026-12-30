package dragonrealms.people.client;

import net.minecraft.client.model.HumanoidModel;
import dragonrealms.people.Act;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/** On top of what the game does with any body. */
final class PlainPoser implements Poser {
    @Override
    public void look(LivingEntity who, PersonState state) {
        // seats hold the body as a saddle does
        if (state.act.seated()) state.isPassenger = true;
    }

    @Override
    public void pose(HumanoidModel<?> m, PersonState s) {
        float t = s.actTime, w = s.actWeight;
        switch (s.act) {
            case HAMMER, MINE, HOE, SWEEP -> {
                float a = Mth.sin(t * 0.24F);
                m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, -1.2F + a * 0.6F);
                m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, s.act == Act.HAMMER ? -0.3F : -1.1F + a * 0.5F);
                m.body.xRot += 0.1F * w;
            }
            case READ, STIR, CARVE, EAT, DRINK, AIM -> {
                m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, -1.1F + Mth.sin(t * 0.1F) * 0.05F);
                m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, -1.0F);
                m.head.xRot += 0.35F * w;
            }
            case PRAY, BEG, COWER -> {
                m.rightArm.xRot = m.leftArm.xRot = -1.3F * w;
                m.rightArm.yRot = -0.5F * w;
                m.leftArm.yRot = 0.5F * w;
                m.head.xRot += 0.5F * w;
            }
            case WAVE, ALARM, PREACH, CAST -> {
                m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, -2.6F);
                m.rightArm.zRot = Mth.sin(t * 0.4F) * 0.3F * w;
                if (s.act != Act.WAVE) m.leftArm.xRot = Mth.lerp(w, m.leftArm.xRot, -2.6F);
            }
            case TALK -> m.rightArm.xRot = Mth.lerp(w, m.rightArm.xRot, -0.8F + Mth.sin(t * 0.2F) * 0.3F);
            default -> {
            }
        }
    }
}
