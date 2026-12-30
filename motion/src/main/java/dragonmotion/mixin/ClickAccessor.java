package dragonmotion.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface ClickAccessor {
    @Invoker("startAttack")
    boolean dragonMotion$attack();

    @Accessor("missTime")
    void dragonMotion$miss(int ticks);
}
