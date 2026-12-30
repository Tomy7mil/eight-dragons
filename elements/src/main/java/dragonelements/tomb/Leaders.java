package dragonelements.tomb;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.world.DangerousGeneration;
import dragonelements.DragonElements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

import java.util.List;

/**
 * The key of a mausoleum has to be won. The one of the ice is with the liches that wander about its land at night; in the lands of the
 * others somebody who leads the guards does the same, as seldom. They are creatures of the dungeons, which never came on their own before,
 * so the game has to be told that they need dark ground to stand on.
 */
public final class Leaders {
    private static final List<String> WHO = List.of("dragon_dungeons:rogue_mage", "dragon_dungeons:necromancer", "dragon_dungeons:root_shaman");

    private Leaders() {
    }

    /** As the lich: never near where the world begins, and most of the times that one could come, nobody does. It comes by day too; these only in the dark, and so twice as easily. */
    private static boolean may(EntityType<? extends Monster> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        if (!Monster.checkMonsterSpawnRules(type, level, reason, pos, random)) return false;
        return reason != EntitySpawnReason.NATURAL || random.nextDouble() < IafCommonConfig.INSTANCE.lich.spawnChance.getValue() * 2 && new DangerousGeneration() {
        }.isFarEnoughFromSpawn(level, pos);
    }

    @SuppressWarnings("unchecked")
    public static void places(RegisterSpawnPlacementsEvent event) {
        for (String id : WHO) BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).ifPresentOrElse(
                type -> event.register((EntityType<? extends Monster>) type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Leaders::may, RegisterSpawnPlacementsEvent.Operation.REPLACE),
                () -> org.slf4j.LoggerFactory.getLogger(DragonElements.ID).debug("{} is not here to lead the guards of a mausoleum", id));
    }
}
