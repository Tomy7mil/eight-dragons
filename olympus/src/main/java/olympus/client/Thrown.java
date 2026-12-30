package olympus.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import olympus.entity.Missile;
import org.jspecify.annotations.Nullable;

/** Whether the weapon that somebody holds is in the air just now: there is only one hammer of Thor, and while it flies the hand is empty. */
record Thrown(Missile.Kind kind) implements ConditionalItemModelProperty {
    static final MapCodec<Thrown> CODEC = Codec.STRING.xmap(name -> Missile.Kind.valueOf(name.toUpperCase(java.util.Locale.ROOT)), kind -> kind.name().toLowerCase(java.util.Locale.ROOT)).fieldOf("missile").xmap(Thrown::new, Thrown::kind);

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext context) {
        if (level == null || owner == null) return false;
        for (Entity entity : level.entitiesForRendering()) if (entity instanceof Missile missile && missile.kind() == this.kind && missile.isAlive() && missile.getOwner() == owner) return true;
        return false;
    }

    @Override
    public MapCodec<Thrown> type() {
        return CODEC;
    }
}
