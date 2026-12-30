package dragonrealms.build;

import dragonrealms.realm.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

/**
 * What remains of a drawing once it stands in the world, small enough to be kept: what every building is and who may be in it,
 * the map, and the signs that show the way. Coordinates count from the centre of the place.
 */
final class Guide {
    /** a building: its back left corner on the ground, how it is turned, and the columns within its walls */
    record Lodge(String id, int x, int y, int z, Rotation turn, int w, int d, int high, BitSet cells, List<Building.Part> parts, BlockPos door, BlockPos stairs, List<BlockPos> limits) {
        /** along its front, from its left corner */
        int side(int px, int pz) {
            int a = px - this.x, b = pz - this.z;
            return switch (this.turn) {
                case NONE -> a;
                case CLOCKWISE_90 -> b;
                case CLOCKWISE_180 -> -a;
                case COUNTERCLOCKWISE_90 -> -b;
            };
        }

        /** from its back to its front */
        int deep(int px, int pz) {
            int a = px - this.x, b = pz - this.z;
            return switch (this.turn) {
                case NONE -> b;
                case CLOCKWISE_90 -> -a;
                case CLOCKWISE_180 -> -b;
                case COUNTERCLOCKWISE_90 -> a;
            };
        }

        Direction front() {
            return this.turn.rotate(Direction.SOUTH);
        }
    }

    /** a block that has to be there if this drawing is really what stands in the world */
    record Proof(BlockPos at, BlockState state) {
    }

    /** nothing under this belongs to a house: sewers and mines */
    private static final int CELLAR = -10;
    static final int GREEN = 0, STREET = 1, WALL = 2, WATER = 3;

    final Kind kind;
    final int radius;
    final long seed;
    final List<Lodge> lodges = new ArrayList<>();
    /** two blocks by two in every one, four in a byte */
    final byte[] map;
    final int side;
    final List<Mark> marks;
    final List<Proof> proofs = new ArrayList<>();
    /** some places to stand in the square, far from each other; where to wake up under a roof; and where the first road ends */
    final List<BlockPos> stands = new ArrayList<>();
    BlockPos rest, away;
    /** houses that can be bought */
    final List<Dwelling> homes;
    /** of those who do not like to be seen: where the sewer and the tunnel come out, the foot of the ivy, the door of the guild; and the treasure */
    final BlockPos sewer, tunnel, ivy, den, vault;
    /** the sand of the arena */
    final BlockPos arena;
    /** where people train, where parties leave and come back, and where envoys are received */
    BlockPos yard, caravan, envoys;
    /** how many houses are still being built */
    final int halves;
    final List<BlockPos> roads = new ArrayList<>(), squares = new ArrayList<>();

    Guide(Site site) {
        this.kind = site.kind;
        this.radius = site.land.radius;
        this.seed = site.plan.seed;
        for (Building b : site.buildings.values()) this.lodges.add(lodge(site.plan, b));
        this.side = this.radius + 1;
        this.map = new byte[(this.side * this.side + 3) / 4];
        for (int i = 0; i < this.side; i++) for (int j = 0; j < this.side; j++) {
            int what = GREEN;
            for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) what = weightier(what, this.look(site, i * 2 - this.radius + a, j * 2 - this.radius + b));
            int at = i * this.side + j;
            this.map[at >> 2] |= (byte) (what << (at & 3) * 2);
        }
        for (Site.Bed bed : site.beds) this.prove(site, bed.at());
        for (BlockPos door : site.doors) for (Direction f : Kit.SIDES) this.prove(site, door.relative(f));
        this.homes = Dwelling.list(site, this.lodges);
        this.sewer = site.burrow;
        this.tunnel = site.burrow2;
        this.ivy = site.ivy;
        this.den = site.guild;
        this.vault = site.vault;
        this.arena = site.arena;
        this.marks = Signs.of(site, this);
        this.halves = site.grown ? 0 : site.halves.size();
        this.stand(site);
        this.meeting(site);
    }

    /** the points where others meet; what a place does not have is taken from what comes closest to it */
    private void meeting(Site site) {
        for (Site.End e : site.ends) {
            int x = (int) Math.round(e.x()), z = (int) Math.round(e.z());
            this.roads.add(new BlockPos(x, site.land.level(x, z) + 1, z));
        }
        this.squares.add(new BlockPos(0, 1, 0));
        this.squares.addAll(site.squares);
        this.yard = site.yard != null ? site.yard : this.before("training_yard", "barracks", "guardhouse", "smithy");
        this.caravan = site.caravan != null ? site.caravan : this.before("caravan_yard", "stables");
        if (this.caravan == null) this.caravan = this.away;
        this.envoys = site.envoys;
        for (String id : new String[]{"envoys", "town_hall", "tavern"}) for (Lodge l : this.lodges) if (this.envoys == null && l.id.equals(id) && l.door != null) this.envoys = inside(site.plan, l);
        if (this.envoys == null) this.envoys = this.rest;
    }

    private BlockPos before(String... ids) {
        for (String id : ids) for (Lodge l : this.lodges) if (l.id.equals(id) && l.door != null) return l.door;
        return null;
    }

    private void stand(Site site) {
        if (site.drowned) return;
        Plan plan = site.plan;
        record Place(BlockPos at, double score) {
        }
        List<Place> all = new ArrayList<>();
        for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) {
            byte use = site.land.use(x, z);
            double far = Math.hypot(x, z);
            if (use != Land.PLAZA && use != Land.STREET || far < 4) continue;
            int y = site.land.level(x, z);
            int tight = 0;
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                boolean near = Math.abs(a) < 2 && Math.abs(b) < 2;
                boolean clear = plan.free(x + a, y + 1, z + b) && plan.free(x + a, y + 2, z + b) && Math.abs(site.land.level(x + a, z + b) - y) <= 1;
                if (!clear) tight += near ? 100 : 1;
            }
            if (tight >= 100 || !plan.solid(x, y, z)) continue;
            BlockPos at = new BlockPos(x, y + 1, z);
            for (Plan.Spot spot : plan.spots) if (spot.at().distSqr(at) < 4) tight += 6;
            for (Mark mark : this.marks) if (mark.at().distSqr(at) < 6) tight += 20;
            // under the sky, if it can be
            for (int q = 3; q < 24; q++) if (!plan.free(x, y + q, z)) tight += 3;
            all.add(new Place(at, tight + (use == Land.PLAZA ? 0 : 8) + Math.abs(far - 9) * 0.5));
        }
        all.sort(java.util.Comparator.comparingDouble(Place::score));
        for (int apart = 5; apart >= 2 && this.stands.size() < 8; apart--) for (Place p : all) {
            if (this.stands.size() >= 8 || p.score > 60) break;
            int min = apart * apart;
            if (this.stands.stream().allMatch(o -> o.distSqr(p.at) >= min)) this.stands.add(p.at);
        }
        for (String id : new String[]{"tavern", "temple", "town_hall"}) {
            double least = 1e9;
            for (Lodge l : this.lodges) {
                if (!l.id.equals(id) || l.door == null) continue;
                BlockPos in = inside(plan, l);
                double far = l.door.getX() * (double) l.door.getX() + l.door.getZ() * (double) l.door.getZ();
                if (in == null || far >= least) continue;
                least = far;
                this.rest = in;
            }
            if (this.rest != null) break;
        }
        if (!site.ends.isEmpty()) {
            Site.End e = site.ends.getFirst();
            int x = (int) Math.round(e.x()), z = (int) Math.round(e.z());
            this.away = new BlockPos(x, site.land.level(x, z) + 1, z);
        }
    }

    /** some steps behind the door of a building, where one can stand */
    static BlockPos inside(Plan plan, Lodge l) {
        Direction in = l.front().getOpposite();
        for (int k = 2; k <= 8; k++) for (int side : new int[]{0, 1, -1}) {
            BlockPos p = l.door.relative(in, k).relative(in.getClockWise(), side);
            if (l.cells.get(Math.max(0, l.side(p.getX(), p.getZ()) * l.d + l.deep(p.getX(), p.getZ()))) && clear(plan, p) && plan.solid(p.getX(), p.getY() - 1, p.getZ())) return p;
        }
        return null;
    }

    static boolean clear(Plan plan, BlockPos p) {
        BlockState feet = plan.get(p.getX(), p.getY(), p.getZ());
        return (feet != null && (feet.isAir() || feet.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock)) && plan.get(p.getX(), p.getY() + 1, p.getZ()) != null && plan.free(p.getX(), p.getY() + 1, p.getZ());
    }

    private static int weightier(int a, int b) {
        int[] weight = {0, 3, 2, 1};
        return weight[b] > weight[a] ? b : a;
    }

    private int look(Site site, int x, int z) {
        byte use = site.land.use(x, z);
        if (site.kind.walled() && use != Land.STREET) {
            double far = CityShape.past(site.kind, site.plan.seed, x, z) + CityShape.WALL;
            if (far >= 88.6 && far < 94) return WALL;
        }
        if (use == Land.STREET || use == Land.PLAZA) return STREET;
        return site.land.index(x, z) >= 0 && site.land.raw(x, z) < site.land.sea && (site.drowned || site.land.ground(x, z) < site.land.sea) ? WATER : GREEN;
    }

    private void prove(Site site, BlockPos at) {
        BlockState s = site.plan.get(at.getX(), at.getY(), at.getZ());
        if (s != null && (s.getBlock() instanceof net.minecraft.world.level.block.AbstractBedBlock || s.getBlock() instanceof DoorBlock && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER)) this.proofs.add(new Proof(at.immutable(), s));
    }

    private static Lodge lodge(Plan plan, Building b) {
        Site.Lot lot = b.lot;
        Brush brush = lot.brush();
        BitSet cells = b.cells == null ? new BitSet() : (BitSet) b.cells.clone();
        boolean open = Building.rules(b.id)[0] == Access.PUBLIC;
        for (int x = 0; x < lot.w(); x++) for (int z = 0; z < lot.d(); z++) {
            if (b.whole) cells.set(x * lot.d() + z);
            // whatever has a roof
            if (b.cells == null || open) for (int y = 3; y <= 14; y++) if (!brush.free(x, y, z)) {
                cells.set(x * lot.d() + z);
                break;
            }
        }
        return new Lodge(b.id, brush.ox, brush.oy, brush.oz, brush.turn, lot.w(), lot.d(), b.high, cells, List.copyOf(b.parts), b.door, b.stairs, List.copyOf(b.limits));
    }

    /** the building whose plot this column belongs to, or null */
    Lodge lodge(int x, int z) {
        for (Lodge l : this.lodges) {
            int a = l.side(x, z), b = l.deep(x, z);
            if (a >= 0 && b >= 0 && a < l.w && b < l.d) return l;
        }
        return null;
    }

    /** @param y of the block where the feet are */
    Zone zone(int x, int y, int z) {
        if (this.kind.walled()) {
            // the block between the towers of the gate, with the way under it
            boolean main = true;
            for (Outline.Gate gate : CityShape.openings(this.kind, this.seed)) {
                int[] p = CityShape.before(gate, this.seed, x, z);
                if (Math.abs(p[0]) <= 6 && p[1] >= 86 && p[1] <= 97 && y >= -1 && y <= 24) return new Zone(Math.abs(p[0]) <= CityShape.GATE + 1 && y <= CityShape.GATE_HIGH + 1 ? Access.PUBLIC : Access.FORBIDDEN, "gate");
                // the cells, and what leads to them
                if (main && y >= CityShape.CELL_DOWN - 1 && y < -1 && -p[0] >= CityShape.CELL_SIDE - 8 && -p[0] <= CityShape.CELL_SIDE + 11 && p[1] >= 64 && p[1] <= 76) return new Zone(Access.FORBIDDEN, "prison");
                main = false;
            }
        }
        for (Lodge l : this.lodges) {
            int a = l.side(x, z), b = l.deep(x, z), up = y - l.y;
            if (a < 0 || b < 0 || a >= l.w || b >= l.d) continue;
            for (Building.Part part : l.parts) if (part.has(a, up, b)) return part.zone();
            if (!l.cells.get(a * l.d + b)) {
                if (l.id.equals("palace") && up >= 0) return new Zone(Access.PUBLIC, l.id);
                continue;
            }
            if (up < CELLAR) return Zone.OPEN;
            Access[] rules = Building.rules(l.id);
            return new Zone(rules[up < 0 ? 2 : up <= l.high ? 0 : 1], l.id);
        }
        if (this.kind.walled()) {
            double far = CityShape.past(this.kind, this.seed, x, z) + CityShape.WALL;
            if (far >= 88.6 && far < 94 && y > -5) return new Zone(Access.FORBIDDEN, "wall");
        }
        return Zone.OPEN;
    }

    int pixel(int x, int z) {
        int i = Mth.floorDiv(x + this.radius, 2), j = Mth.floorDiv(z + this.radius, 2);
        if (i < 0 || j < 0 || i >= this.side || j >= this.side) return GREEN;
        int at = i * this.side + j;
        return this.map[at >> 2] >> (at & 3) * 2 & 3;
    }
}
