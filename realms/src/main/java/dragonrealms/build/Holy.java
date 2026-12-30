package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.realm.Faith;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** What the temples are furnished with. The faith package brings the real pieces; without it, something like them. */
final class Holy {
    interface Source {
        BlockState of(Faith faith, String role, Direction front, Race god);
    }

    /** set by {@link Builds} */
    static Source source = (faith, role, front, _) -> {
        boolean dark = faith == Faith.SATANIC;
        return switch (role) {
            case "altar" -> Kit.of(dark ? "chiseled_polished_blackstone" : "chiseled_quartz_block");
            case "font" -> Kit.of("water_cauldron[level=3]");
            case "confessional" -> Kit.facing(Kit.of("barrel"), front);
            case "bell" -> Kit.of("bell[attachment=ceiling]");
            case "pentagram" -> Kit.of("red_carpet");
            case "pulpit" -> Kit.facing(Kit.of("lectern"), front);
            case "brazier" -> Kit.of(dark ? "soul_campfire" : "campfire");
            case "statue" -> Kit.of(dark ? "polished_blackstone_wall" : "polished_calcite_wall");
            case "candelabra" -> Kit.of("candle[lit=true,candles=4]");
            case "crucifix" -> Kit.of("oak_fence");
            default -> Kit.of(dark ? "red_stained_glass" : "yellow_stained_glass");
        };
    };

    private Holy() {
    }

    /** @param front where it looks */
    static BlockState block(Faith faith, String role, Direction front, Race god) {
        return source.of(faith, role, front, god);
    }
}
