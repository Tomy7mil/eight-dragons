package dragonlegends.client;

import dragonlegends.DragonLegends;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import net.minecraft.client.renderer.entity.state.FelineRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import olympus.rig.Rig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** What moves in a body apart from what the game moves: eyes that blink, ears that hear something, a jaw. */
public final class WildLife {
    private record Living(ModelPart[] lids, ModelPart[] ears, ModelPart jaw, ModelPart tail) {
    }

    private static final Map<ModelPart, Living> BODIES = new WeakHashMap<>();
    /** The wolves and what they wear, and whether it is a whelp. */
    private static final Map<ModelPart, Boolean> DOGS = new WeakHashMap<>();

    private WildLife() {
    }

    /** Remembers the parts by their names in the rig: blink..., ear..., jaw, tail2. */
    static void born(String name, ModelPart root) {
        if (name.startsWith("wolf")) DOGS.put(root, name.equals("wolf_baby"));
        Rig rig = Rig.get(DragonLegends.ID + ":" + name);
        ModelPart[] parts = new ModelPart[rig.bones.size()];
        List<ModelPart> lids = new ArrayList<>(), ears = new ArrayList<>();
        ModelPart jaw = null, tail = null;
        for (int i = 0; i < parts.length; i++) {
            Rig.Bone bone = rig.bones.get(i);
            ModelPart part = parts[i] = (bone.parent() < 0 ? root : parts[bone.parent()]).getChild(bone.name());
            if (bone.name().startsWith("blink")) {
                part.visible = false;
                lids.add(part);
            } else if (bone.name().equals("ear1") || bone.name().equals("ear-1")) ears.add(part);
            else if (bone.name().equals("jaw")) jaw = part;
            else if (bone.name().equals("tail2")) tail = part;
        }
        if (lids.isEmpty()) return;
        Living body = new Living(lids.toArray(new ModelPart[0]), ears.toArray(new ModelPart[0]), jaw, tail);
        BODIES.put(root, body);
        // some models keep only what hangs from the bone of that name
        if (root.hasChild("root")) BODIES.put(root.getChild("root"), body);
    }

    /** After the game has posed the body. */
    public static void live(ModelPart root, LivingEntityRenderState state) {
        if (state instanceof WolfRenderState wolf && wolf.isSitting) {
            Boolean whelp = DOGS.get(root);
            if (whelp != null) sit(root, wolf, whelp);
        }
        Living body = BODIES.get(root);
        if (body == null) return;
        // no two of them do it at the same moment, and nobody has to be remembered: the place where one stands is enough
        int own = Math.floorMod(Mth.floor(state.x) * 31 + Mth.floor(state.z) * 17, 97);
        float age = state.ageInTicks + own * 7;
        boolean asleep = state.deathTime > 0 || state.hasPose(Pose.SLEEPING) || state instanceof FelineRenderState cat && cat.lieDownAmount > 0.95F && age % 240 > 40;
        float beat = age % (74 + own % 23);
        boolean shut = asleep || beat < 2.5F || own % 3 == 0 && beat > 6 && beat < 8.5F;
        for (ModelPart lid : body.lids) lid.visible = shut;
        for (int i = 0; i < body.ears.length; i++) {
            float listen = (age + i * 61) % (133 + own % 40);
            if (listen < 9) body.ears[i].zRot += Mth.sin(listen * (float) Math.PI / 4.5F) * 0.2F;
        }
        // set, not added: the moan of the dead moves every jaw that it finds
        if (body.jaw != null) body.jaw.xRot = body.jaw.getInitialPose().xRot() + jaw(state, age);
        if (body.tail != null && state instanceof WolfRenderState wolf && !wolf.isAngry) body.tail.zRot += Mth.sin(age * 0.22F) * 0.12F;
    }

    /**
     * The game lets a wolf sit by turning its three blocks, each on its own. This body has knees: the haunches are on the ground, the forelegs straight,
     * the back slopes and the neck is up. Heights are over the ground, turns in degrees.
     */
    private static void sit(ModelPart root, WolfRenderState wolf, boolean whelp) {
        if (whelp) {
            put(root, "body", 4.35F, 0.5F, -30);
            put(root, "head", 6.7F, -3.7F, Float.NaN);
            put(root, "tail", 2, 3.6F, 84);
        } else {
            put(root, "body", 6.9F, 0.2F, 46);
            put(root, "upper_body", 9.8F, -2.6F, 66);
            put(root, "head", 12.2F, -6, Float.NaN);
            put(root, "tail", 2.3F, 6.4F, 82);
        }
        for (String side : SIDES) {
            put(root, side + "_front_leg", whelp ? 3.2F : 8, whelp ? -2.6F : -3.4F, whelp ? 6 : -3);
            put(root, side + "_hind_leg", whelp ? 1.1F : 3, whelp ? 3.4F : 5.6F, whelp ? -90 : -96);
            ModelPart leg = root.getChild(side + "_hind_leg");
            if (whelp || !leg.hasChild(side + "_shin")) continue;
            ModelPart shin = leg.getChild(side + "_shin"), foot = shin.getChild(side + "_foot"), paw = foot.getChild(side + "_paw");
            shin.xRot = 106 * Mth.DEG_TO_RAD;
            foot.xRot = -88 * Mth.DEG_TO_RAD;
            paw.xRot = 78 * Mth.DEG_TO_RAD;
        }
        // it lies on the ground, and one that belongs to somebody sweeps it
        if (wolf.collarColor != null) root.getChild("tail").yRot = Mth.sin(wolf.ageInTicks * 0.25F) * 0.35F * Math.max(0, Mth.sin(wolf.ageInTicks * 0.02F));
    }

    private static final String[] SIDES = {"left", "right"};

    private static void put(ModelPart root, String name, float height, float z, float turn) {
        ModelPart part = root.getChild(name);
        part.y = 24 - height;
        part.z = z;
        if (!Float.isNaN(turn)) part.xRot = turn * Mth.DEG_TO_RAD;
    }

    private static float jaw(LivingEntityRenderState state, float age) {
        if (state instanceof WolfRenderState wolf) {
            if (wolf.isAngry) return 0.3F + 0.05F * Mth.sin(age * 0.9F);
            // a dog that has come to rest pants for a while
            return wolf.collarColor != null && age % 400 < 140 ? 0.16F + 0.05F * Mth.sin(age * 1.1F) : 0;
        }
        if (state instanceof EquineRenderState horse) return Math.max(horse.eatAnimation, horse.feedingAnimation) * (0.1F + 0.09F * Mth.sin(age * 0.7F));
        if (state instanceof FelineRenderState) return Math.max(0, Mth.sin(age * 0.011F) - 0.985F) * 26;
        return 0;
    }
}
