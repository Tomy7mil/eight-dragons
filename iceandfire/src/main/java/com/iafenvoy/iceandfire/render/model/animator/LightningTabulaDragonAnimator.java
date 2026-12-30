package com.iafenvoy.iceandfire.render.model.animator;

import com.iafenvoy.iceandfire.entity.LightningDragonEntity;
import com.iafenvoy.iceandfire.render.model.util.DragonModelTypes;
import com.iafenvoy.iceandfire.render.model.util.DragonPoses;

public class LightningTabulaDragonAnimator extends DragonTabulaModelAnimator<LightningDragonEntity> {
    public LightningTabulaDragonAnimator() {
        super(DragonPoses.GROUND_POSE, DragonModelTypes.LIGHTNING_DRAGON_MODEL);
    }
}
