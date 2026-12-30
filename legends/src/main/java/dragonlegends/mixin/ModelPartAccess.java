package dragonlegends.mixin;

import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** To put boxes that know when they are not seen into a body. */
@Mixin(ModelPart.class)
public interface ModelPartAccess {
    @Accessor("cubes")
    List<ModelPart.Cube> getCubes();

    @Mutable
    @Final
    @Accessor("cubes")
    void setCubes(List<ModelPart.Cube> cubes);
}
