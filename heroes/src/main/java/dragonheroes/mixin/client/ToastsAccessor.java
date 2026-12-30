package dragonheroes.mixin.client;

import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** What slides into the corner: the story waits until it is gone. */
@Mixin(ToastManager.class)
public interface ToastsAccessor {
    @Accessor("visibleToasts")
    List<?> dragonheroes$visible();
}
