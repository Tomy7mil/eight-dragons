package com.iafenvoy.iceandfire.render.model.animator;

import com.iafenvoy.iceandfire.entity.IceDragonEntity;
import com.iafenvoy.iceandfire.render.model.util.DragonModelTypes;
import com.iafenvoy.iceandfire.render.model.util.IEnumDragonModelTypes;
import com.iafenvoy.iceandfire.render.model.util.DragonPoses;

public class IceDragonTabulaModelAnimator extends DragonTabulaModelAnimator<IceDragonEntity> {
    public IceDragonTabulaModelAnimator() {
        this(DragonModelTypes.ICE_DRAGON_MODEL);
    }

    /** For the dragons of other elements that share the poses of this one. */
    protected IceDragonTabulaModelAnimator(IEnumDragonModelTypes type) {
        super(DragonPoses.GROUND_POSE, type);
    }
}
