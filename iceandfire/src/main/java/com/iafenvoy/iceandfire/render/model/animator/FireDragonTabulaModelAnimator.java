package com.iafenvoy.iceandfire.render.model.animator;

import com.iafenvoy.iceandfire.entity.FireDragonEntity;
import com.iafenvoy.iceandfire.render.model.util.DragonModelTypes;
import com.iafenvoy.iceandfire.render.model.util.DragonPoses;
import com.iafenvoy.iceandfire.render.model.util.IEnumDragonModelTypes;

public class FireDragonTabulaModelAnimator extends DragonTabulaModelAnimator<FireDragonEntity> {
    public FireDragonTabulaModelAnimator() {
        this(DragonModelTypes.FIRE_DRAGON_MODEL);
    }

    /** For the dragons of other elements that move like this one. */
    protected FireDragonTabulaModelAnimator(IEnumDragonModelTypes type) {
        super(DragonPoses.GROUND_POSE, type);
    }
}
