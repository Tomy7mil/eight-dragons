package com.iafenvoy.iceandfire.render.model.animator;

import com.iafenvoy.iceandfire.IceAndFire;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.render.dragon.DragonBones;
import com.iafenvoy.iceandfire.render.model.util.DragonPoses;
import com.iafenvoy.iceandfire.render.model.util.IEnumDragonModelTypes;
import com.iafenvoy.iceandfire.render.model.util.IEnumDragonPoses;
import com.iafenvoy.uranus.client.model.AdvancedModelBox;
import com.iafenvoy.uranus.client.model.ITabulaModelAnimator;
import com.iafenvoy.uranus.client.model.TabulaModel;
import com.iafenvoy.uranus.client.model.util.TabulaModelHandlerHelper;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives the model of a dragon the pose of the moment. How they move is in the package render.dragon and is the same for
 * all elements; from the models of a type come only its bones and the poses that its artists drew.
 */
public abstract class DragonTabulaModelAnimator<T extends DragonBaseEntity> extends IceAndFireTabulaModelAnimator<T> implements ITabulaModelAnimator<T> {
    protected final IEnumDragonModelTypes modelType;
    private DragonBones bones;

    public DragonTabulaModelAnimator(IEnumDragonPoses pose, IEnumDragonModelTypes modelType) {
        super(TabulaModelHandlerHelper.getModel(buildId(pose, modelType)));
        this.modelType = modelType;
    }

    public static Identifier buildId(IEnumDragonPoses pose, IEnumDragonModelTypes modelType) {
        return buildId(pose.getPose(), modelType);
    }

    private static Identifier buildId(String pose, IEnumDragonModelTypes modelType) {
        return Identifier.fromNamespaceAndPath(IceAndFire.MOD_ID, modelType.getModelType() + "dragon/" + modelType.getModelType() + "dragon_" + pose);
    }

    @Override
    public void setRotationAngles(TabulaModel<T> model, T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float rotationYaw, float rotationPitch, float scale) {
        if (this.bones == null || this.bones.model != model) this.bones = new DragonBones(model, this::pose, this.pose(DragonPoses.MALE.getPose()), this.pose(DragonPoses.FEMALE.getPose()));
        this.bones.move(entity, Math.clamp(ageInTicks - entity.tickCount, 0, 1));
    }

    /** Position and rotation in degrees of every cube in one of the poses, or null when the type has no such pose. */
    private Map<String, float[]> pose(String name) {
        TabulaModel<T> pose = TabulaModelHandlerHelper.getModel(buildId(name, this.modelType));
        if (pose == null) return null;
        Map<String, float[]> out = new HashMap<>();
        for (Map.Entry<String, AdvancedModelBox> e : pose.getCubes().entrySet()) {
            AdvancedModelBox c = e.getValue();
            out.put(e.getKey(), new float[]{c.defaultPositionX, c.defaultPositionY, c.defaultPositionZ,
                    (float) Math.toDegrees(c.defaultRotationX), (float) Math.toDegrees(c.defaultRotationY), (float) Math.toDegrees(c.defaultRotationZ)});
        }
        return out;
    }
}
