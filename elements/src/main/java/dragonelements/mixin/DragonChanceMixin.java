package dragonelements.mixin;

import com.iafenvoy.iceandfire.world.structure.FireDragonCaveStructure;
import com.iafenvoy.iceandfire.world.structure.FireDragonRoostStructure;
import com.iafenvoy.iceandfire.world.structure.IceDragonCaveStructure;
import com.iafenvoy.iceandfire.world.structure.IceDragonRoostStructure;
import com.iafenvoy.iceandfire.world.structure.LightningDragonCaveStructure;
import com.iafenvoy.iceandfire.world.structure.LightningDragonRoostStructure;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Plains are everywhere and savannas are not: evens out how many dragons of every kind there are (over the chance of the settings). */
@Mixin({FireDragonCaveStructure.class, IceDragonCaveStructure.class, LightningDragonCaveStructure.class, FireDragonRoostStructure.class, IceDragonRoostStructure.class, LightningDragonRoostStructure.class})
public abstract class DragonChanceMixin {
    @ModifyReturnValue(method = "getGenerateChance", at = @At("RETURN"))
    private double dragonElements$balance(double chance) {
        return chance * switch ((Object) this) {
            case FireDragonCaveStructure _ -> 0.5;
            case FireDragonRoostStructure _ -> 0.7;
            case IceDragonCaveStructure _ -> 0.7;
            case IceDragonRoostStructure _ -> 1.0;
            case LightningDragonCaveStructure _ -> 0.9;
            default -> 1.3;
        };
    }
}
