package dragonrealms.build;

import dragonrealms.build.Site.Lot;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/** What is known of a building of a place, noted down while it is drawn. Its own coordinates are those of its plot. */
final class Building {
    /** a piece of it, corners included, that is something else than the rest */
    record Part(Zone zone, int x0, int y0, int z0, int x1, int y1, int z1) {
        boolean has(int x, int y, int z) {
            return x >= this.x0 && x <= this.x1 && y >= this.y0 && y <= this.y1 && z >= this.z0 && z <= this.z1;
        }
    }

    final Lot lot;
    String id = "house";
    /** where one stands before its door, or null */
    BlockPos door;
    /** the highest block that one can stand in on its lowest floor */
    int high = 4;
    /** the columns within its walls: x * d + z. Without them, all that has a roof */
    BitSet cells;
    /** all of its plot is it, yard and all */
    boolean whole;
    final List<Part> parts = new ArrayList<>();
    /** before the first step to the floor over it, or null */
    BlockPos stairs;
    /** where it has to be said that one may not go on, in the coordinates of the plan */
    final List<BlockPos> limits = new ArrayList<>();

    Building(Lot lot) {
        this.lot = lot;
    }

    Building is(String id) {
        this.id = id;
        return this;
    }

    Building high(int high) {
        this.high = high;
        return this;
    }

    Building whole() {
        this.whole = true;
        return this;
    }

    Building part(Access access, String id, int x0, int y0, int z0, int x1, int y1, int z1) {
        this.parts.add(new Part(new Zone(access, id), Math.min(x0, x1), y0, Math.min(z0, z1), Math.max(x0, x1), y1, Math.max(z0, z1)));
        return this;
    }

    Building limit(int x, int y, int z) {
        this.limits.add(this.lot.brush().pos(x, y, z));
        return this;
    }

    /** who may come in, where people live over it, and into its cellar */
    static Access[] rules(String id) {
        return switch (id) {
            case "training_yard", "caravan_yard", "market_hall", "sheepfold", "orchard", "vineyard", "charcoal", "smelter", "pottery", "dyers", "smokehouse", "washhouse", "dovecote", "herb_garden", "ruin", "works" -> new Access[]{Access.PUBLIC, Access.PUBLIC, Access.PUBLIC};
            case "granary", "warehouse", "envoys", "hostel" -> new Access[]{Access.PUBLIC, Access.PRIVATE, Access.PRIVATE};
            case "keep", "watchtower" -> new Access[]{Access.FORBIDDEN, Access.FORBIDDEN, Access.FORBIDDEN};
            case "tavern", "arena", "theatre", "baths" -> new Access[]{Access.PUBLIC, Access.PUBLIC, Access.PRIVATE};
            case "smithy", "food_shop", "cloth_shop", "hunt_shop", "mage_shop", "mage_tower", "mill", "town_hall", "university" -> new Access[]{Access.PUBLIC, Access.PRIVATE, Access.PRIVATE};
            case "stables", "mine", "lumber" -> new Access[]{Access.PUBLIC, Access.PUBLIC, Access.PUBLIC};
            case "temple" -> new Access[]{Access.PUBLIC, Access.FORBIDDEN, Access.FORBIDDEN};
            case "palace", "court", "guardhouse", "barracks", "tower" -> new Access[]{Access.FORBIDDEN, Access.FORBIDDEN, Access.FORBIDDEN};
            default -> new Access[]{Access.PRIVATE, Access.PRIVATE, Access.PRIVATE};
        };
    }

    /** strangers may come in at its door */
    boolean open() {
        return rules(this.id)[0] == Access.PUBLIC || this.id.equals("palace");
    }
}
