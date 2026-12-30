package dragondeep;

import dragondeep.noise.Noise;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Set;

/** The lands of the Echo are written down when one has been in them, and those who do no harm when one has come close to them without a sound. */
@EventBusSubscriber(modid = DragonDeep.ID)
public final class Watching {
    private static final Set<String> SEEN = Set.of("lamp_moth", "sigh", "bell_snail", "lantern_stag");
    private static final double NEAR = 9;

    private Watching() {
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 21 || !DragonDeep.here(player.level()) || player.isSpectator()) return;
        player.level().getBiome(player.blockPosition()).unwrapKey().filter(k -> k.identifier().getNamespace().equals(DragonDeep.ID)).ifPresent(k -> dragonheroes.Chronicle.learn(player, "echo." + k.identifier().getPath()));
        if (Noise.of(player) >= Noise.WARN) return;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(NEAR), m -> m.getType().builtInRegistryHolder().key().identifier().getNamespace().equals(DragonDeep.ID))) {
            String name = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
            if (SEEN.contains(name) && player.hasLineOfSight(mob)) dragonheroes.Chronicle.learn(player, "echo." + name);
        }
    }
}
