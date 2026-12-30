package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Design.Family;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Livelihood;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;

/**
 * Inns, hamlets, great hamlets and towns since version 20: the streets come from {@link Lanes}, and what stands along them from what the
 * place lives from, how rich and how old it is, and who lives there.
 */
final class Settlement {
    private final Site site;
    private final Design design;
    private final Land land;
    private final RandomSource dice;
    private final Race race;
    private final Kind kind;
    private final Lanes lanes;
    private final Works works;
    private final Trades trades;
    private final Crafts crafts;
    private final Folk folk;
    private final Green green;
    private final Homestead homes;
    private final Landmarks marks;
    private final Taste near, mid, far;

    private Settlement(Site site) {
        this.site = site;
        this.design = site.design;
        this.land = site.land;
        this.dice = site.dice;
        this.race = site.race;
        this.kind = site.kind;
        this.lanes = new Lanes(site);
        this.works = new Works(site);
        this.trades = new Trades(site);
        this.crafts = new Crafts(site);
        this.folk = new Folk(site);
        this.green = new Green(site);
        this.homes = new Homestead(site);
        this.marks = new Landmarks(site);
        this.near = (x, z, _, _) -> this.lanes.near().of(x, z, null, 0);
        this.mid = (x, z, _, _) -> this.lanes.mid(0.45).of(x, z, null, 0);
        this.far = (x, z, _, _) -> this.lanes.far().of(x, z, null, 0);
    }

    static void draw(Site site) {
        new Settlement(site).all();
    }

    private int roll(int least, int most) {
        return least + this.dice.nextInt(most - least + 1);
    }

    private void times(int n, java.util.function.BooleanSupplier what) {
        for (int i = 0; i < n; i++) if (!what.getAsBoolean()) return;
    }

    private boolean town() {
        return this.kind == Kind.TOWN;
    }

    private boolean big() {
        return this.kind == Kind.BIG_HAMLET || this.town();
    }

    private BlockPos hall;

    private void all() {
        Family family = this.design.family();
        boolean halls = this.race == Race.DWARF && this.kind != Kind.INN && !this.town() && (family == Family.CROSS || family == Family.ROAD);
        this.lanes.early = () -> {
            if (halls) this.hall = Halls.place(this.site);
            if (this.race == Race.ELF && this.kind != Kind.INN) this.trees();
        };
        this.lanes.late = () -> {
            if (this.hall != null) this.site.street(this.site.way(0, 0, this.hall.getX(), this.hall.getZ(), 1, 0.3, false), 2);
        };
        this.lanes.lay();
        if (this.hall != null) Halls.draw(this.site);
        boolean stakes = this.race == Race.ORC && this.kind != Kind.INN && family != Family.SHORE && family != Family.TERRACE && family != Family.HOLLOW && this.dice.nextInt(4) > 0;
        if (stakes) this.folk.palisade(this.lanes.r + 3, false);
        if (this.design.living() == Livelihood.TRADE || family == Family.SHORE) this.site.strangers = 4;
        this.square();
        if (this.lanes.fort > 0) Keep.draw(this.site, this.lanes.crown, this.lanes.fort, this.lanes.crownFront);
        switch (this.kind) {
            case INN -> this.inn();
            case HAMLET -> this.hamlet();
            case BIG_HAMLET -> this.village();
            default -> this.market();
        }
        this.lanes.raise();
        this.lanes.finish();
        this.site.pave();
        if (stakes) this.folk.palisade(this.lanes.r + 3, true);
        this.finish();
    }

    // ---- elves

    /** great trees with houses in them, as many as there is room for, and bridges from one to the next */
    private void trees() {
        int want = this.kind == Kind.HAMLET ? this.roll(2, 5) : this.roll(3, 7);
        List<BlockPos> decks = new ArrayList<>();
        double r = this.lanes.r;
        for (int t = 0; t < 400 && decks.size() < want; t++) {
            double a = this.dice.nextDouble() * Math.PI * 2, far = r * (0.5 + this.dice.nextDouble() * 0.3);
            BlockPos at = new BlockPos((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far));
            if (this.lanes.clear(at.getX(), at.getZ(), 11.5) && decks.stream().allMatch(o -> o.distSqr(at) > 25 * 25)) decks.add(at);
        }
        if (decks.size() < 2) return;
        decks.sort(java.util.Comparator.comparingDouble(p -> Math.atan2(p.getZ(), p.getX())));
        float high = -99;
        for (BlockPos t : decks) high = Math.max(high, this.land.soft(t.getX(), t.getZ()));
        int up = Math.clamp(Math.round(high) + 8, 9, 22);
        decks.removeIf(t -> up - this.land.soft(t.getX(), t.getZ()) > 25 || up - this.land.soft(t.getX(), t.getZ()) < 6);
        this.folk.roomy = this.big();
        if (!decks.isEmpty()) this.folk.trees(decks, up);
    }

    // ---- the middle

    private void square() {
        double r = this.lanes.hearts.getFirst().r();
        if (this.design.family() == Family.TERRACE || this.design.family() == Family.GRID) r = Math.max(r, 9);
        this.marks.heart(r);
        if (this.kind != Kind.INN) {
            int n = switch (this.kind) {
                case HAMLET -> this.design.living() == Livelihood.TRADE ? 2 : 1;
                case BIG_HAMLET -> this.roll(2, 4);
                default -> this.roll(4, 7);
            };
            this.stalls(0, 0, r, n);
        }
        // the other squares have something of their own
        for (Lanes.Heart h : this.lanes.hearts) if (h.rank() > 0) {
            int y = this.land.pad(h.x(), h.z());
            if (y == Short.MIN_VALUE || this.land.use(h.x(), h.z()) != Land.PLAZA) continue;
            Brush b = new Brush(this.site.plan, h.x(), y, h.z(), Rotation.NONE);
            Landmarks.Mark m = h.r() < 6 ? this.dice.nextBoolean() ? Landmarks.Mark.CROSS : Landmarks.Mark.WELL : List.of(Landmarks.Mark.WELL, Landmarks.Mark.CROSS, Landmarks.Mark.BELL, Landmarks.Mark.STATUE, Landmarks.Mark.OBELISK).get(this.dice.nextInt(5));
            if (m == Landmarks.Mark.WELL && y <= this.land.sea + 3) m = Landmarks.Mark.CROSS;
            this.marks.draw(m, b);
            if (this.town() && h.r() > 7) this.stalls(h.x(), h.z(), h.r(), 3);
        }
    }

    private static final List<String> COLOURS = List.of("red", "blue", "yellow", "green", "orange", "purple", "light_blue");

    /** stalls of cloth around the middle of a square */
    private void stalls(int cx, int cz, double r, int n) {
        double turn = this.dice.nextDouble() * 6.28;
        String own = switch (this.design.living()) {
            case HERDING, CRAFT -> "shop_cloth";
            case HUNTING, ARMS -> "shop_hunt";
            case ARCANE -> "shop_mage";
            case MINING -> "shop_smith";
            default -> "shop_food";
        };
        String[] goods = {own, "shop_food", "shop_cloth", "shop_hunt", "shop_food", "shop_mage", "shop_smith"};
        int first = this.dice.nextInt(COLOURS.size());
        for (int i = 0, t = 0; i < n && t < n * 5; t++) {
            double a = turn + t * Math.PI * 2 / n * (t < n ? 1 : 0.37), far = Math.max(4.8, r * 0.72);
            int x = cx + (int) Math.round(Math.cos(a) * far), z = cz + (int) Math.round(Math.sin(a) * far), y = this.land.pad(x, z);
            boolean clear = y != Short.MIN_VALUE;
            for (int px = -2; px <= 2; px++) for (int pz = -2; pz <= 2; pz++) {
                if (this.land.use(x + px, z + pz) != Land.PLAZA || this.land.pad(x + px, z + pz) != y) clear = false;
                var ground = this.site.plan.get(x + px, y, z + pz);
                clear &= ground == null || ground.getFluidState().isEmpty();
                for (int q = 1; q <= 4; q++) clear &= this.site.plan.free(x + px, y + q, z + pz);
            }
            if (!clear) continue;
            int dx = x - cx, dz = z - cz;
            Rotation turned = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90 : dz > 0 ? Rotation.CLOCKWISE_180 : Rotation.NONE;
            String loot = goods[i % goods.length];
            this.works.stall(new Brush(this.site.plan, x, y, z, turned).at(-1, 0, -1), COLOURS.get((first + i) % COLOURS.size()), loot, loot.equals("shop_food") && i > 0 ? Job.COOK : loot.equals("shop_hunt") ? Job.HUNTER : Job.MERCHANT);
            i++;
        }
    }

    // ---- houses

    /** how often a family builds in the way that only its lineage knows, of ten times */
    private int own() {
        return switch (this.race) {
            case ELF, LYCAN -> 4;
            case FELINE, TIEFLING, REVENANT -> 5;
            case DRAGONBORN, ORC -> 7;
            case STONEKIN, FAE -> 8;
            default -> 0;
        };
    }

    private boolean dwelling(Taste taste, int beds, boolean tight) {
        if (this.dice.nextInt(10) < this.own()) {
            int size = beds > 3 ? 2 : 1;
            boolean built = switch (this.race) {
                case FELINE -> this.folk.adobe(taste, size);
                case ELF -> this.folk.bower(taste);
                case TIEFLING -> this.folk.crooked(taste, size + 1);
                case LYCAN -> this.folk.lodge(taste, size);
                case DRAGONBORN -> this.folk.pagoda(taste, size);
                case REVENANT -> this.folk.gaunt(taste);
                case STONEKIN -> this.folk.barrow(taste, size);
                case FAE -> this.folk.mushroom(taste, size);
                case ORC -> this.folk.tent(taste);
                default -> false;
            };
            if (built) return true;
        }
        this.homes.gap = tight && this.town() ? 0 : 1;
        return this.homes.home(taste, beds, tight);
    }

    /** the old middle first, close together; then the newer ones with their gardens */
    private void dwellings(int beds) {
        int before = this.site.beds.size(), n = 0, core = this.kind == Kind.HAMLET ? 0 : this.design.age() == 0 ? 4 : 8 + this.design.age() * 2;
        for (int t = 0; t < 70 && this.site.beds.size() - before < beds; t++) {
            boolean tight = n < core;
            Taste taste = tight ? this.near : this.dice.nextInt(3) == 0 ? this.lanes.mid(0.35 + this.dice.nextDouble() * 0.5) : this.near;
            int want = this.dice.nextInt(6) < this.design.wealth() ? this.roll(5, 7) : this.roll(2, 5);
            if (this.dwelling(taste, want, tight)) n++;
            else if (n > 5) break;
        }
        if (this.design.wealth() == 0) this.times(this.town() ? 4 : 2, () -> Palace.hut(this.site, this.far));
    }

    // ---- what a place lives from

    private boolean dry() {
        return !this.site.style.turf.equals("grass_block");
    }

    /** one more thing that belongs to a way to live. @param i which of them */
    private boolean work(Livelihood living, int i) {
        Taste mid = this.lanes.mid(0.75);
        return switch (living) {
            case FARMING -> switch (i % 6) {
                case 0 -> this.crafts.barn(mid);
                case 1, 4 -> this.green.field(this.far);
                case 2 -> this.works.mill(this.far);
                case 3 -> this.crafts.orchard(this.far);
                default -> this.green.pen(this.far);
            };
            case HERDING -> switch (i % 5) {
                case 0, 3 -> this.crafts.fold(this.far);
                case 1 -> this.green.pen(this.far);
                case 2 -> this.crafts.barn(mid);
                default -> this.crafts.dyers(mid);
            };
            case LUMBER -> switch (i % 4) {
                case 0 -> this.crafts.sawyard(this.far);
                case 1 -> this.crafts.charcoal(this.far);
                case 2 -> this.crafts.warehouse(mid);
                default -> this.works.lumber(this.far);
            };
            case MINING -> switch (i % 4) {
                case 0 -> this.works.mine(this.far);
                case 1 -> this.crafts.spoil(this.far);
                case 2 -> this.trades.smithy(mid);
                default -> this.crafts.charcoal(this.far);
            };
            case CRAFT -> switch (i % 4) {
                case 0 -> this.crafts.pottery(mid);
                case 1 -> this.crafts.dyers(mid);
                case 2 -> this.trades.shop("shop_cloth", Job.MERCHANT, this.near);
                default -> this.crafts.warehouse(mid);
            };
            case TRADE -> switch (i % 4) {
                case 0 -> this.crafts.caravan(mid);
                case 1 -> this.big() ? this.crafts.marketHall(this.near) : this.trades.shop("shop_cloth", Job.MERCHANT, this.near);
                case 2 -> this.crafts.warehouse(mid);
                default -> this.trades.shop("shop_hunt", Job.HUNTER, this.near);
            };
            case HUNTING -> switch (i % 4) {
                case 0 -> this.crafts.smokehouse(mid, this.folk);
                case 1 -> this.folk.lookout(this.far, this.roll(7, 10));
                case 2 -> this.trades.shop("shop_hunt", Job.HUNTER, this.near);
                default -> this.green.pen(this.far);
            };
            case HOLY -> switch (i % 4) {
                case 0 -> this.crafts.hostel(mid);
                case 1 -> this.crafts.herbs(mid);
                case 2 -> this.folk.graveyard(this.far);
                default -> this.crafts.orchard(this.far);
            };
            case ARMS -> switch (i % 4) {
                case 0 -> this.crafts.training(mid);
                case 1 -> this.trades.guardhouse(this.big() ? 6 : 3, mid);
                case 2 -> this.crafts.watch(this.far, this.roll(2, 3));
                default -> this.trades.smithy(mid);
            };
            case ARCANE -> switch (i % 4) {
                case 0 -> this.trades.mageTower(mid);
                case 1 -> this.crafts.herbs(mid);
                case 2 -> this.trades.shop("shop_mage", Job.MAGE, this.near);
                default -> this.crafts.hostel(mid);
            };
        };
    }

    /** all that belongs to how the place lives, and a little of something else */
    private void living(int many, int others) {
        for (int i = 0; i < many; i++) this.work(this.design.living(), i);
        Livelihood[] fit = Livelihood.fit(this.race);
        for (int i = 0; i < others; i++) {
            Livelihood other = fit[this.dice.nextInt(fit.length)];
            if (other != this.design.living()) this.work(other, i % 2);
            else this.work(this.dry() ? Livelihood.HERDING : Livelihood.FARMING, 1 + i % 4);
        }
        // everybody eats
        if (this.design.living() != Livelihood.FARMING) this.times(this.town() ? 4 : this.big() ? 3 : 1 + this.dice.nextInt(2), () -> this.green.field(this.far));
        if (this.design.living() != Livelihood.HERDING) this.times(this.big() ? 2 : 1, () -> this.green.pen(this.far));
    }

    /** the great and the small temple stand where the plan wants them */
    private void temple(boolean great) {
        Taste taste = this.design.family() == Family.HOLY || this.design.family() == Family.KNOLL && this.site.faith != dragonrealms.realm.Faith.OLD && this.dice.nextBoolean() ? this.lanes.crown() : this.dice.nextInt(3) == 0 ? this.mid : this.near;
        Temples temples = new Temples(this.site);
        boolean holy = this.design.family() == Family.HOLY || this.design.living() == Livelihood.HOLY;
        if (!temples.temple(great || holy && this.kind != Kind.INN, taste) && !temples.temple(false, taste)) temples.temple(false, this.near);
    }

    // ---- one by one

    private void inn() {
        this.site.strangers = 2;
        int form = this.dice.nextInt(3);
        this.trades.tavern(this.near, form == 0 ? 2 : 1);
        if (this.dice.nextInt(3) == 0) this.crafts.caravan(this.mid);
        else this.works.stables(this.near);
        this.trades.smithy(this.mid);
        if (this.dice.nextInt(3) > 0) this.stalls(0, 0, this.lanes.hearts.getFirst().r(), 1);
        if (this.lanes.fort == 0) this.trades.guardhouse(2, this.mid);
        if (this.design.family() == Family.HOLY || this.dice.nextInt(3) == 0) this.temple(false);
        this.dwelling(this.mid, 2, false);
        this.work(this.design.living(), this.dice.nextInt(2));
        if (this.dice.nextBoolean()) this.green.field(this.far);
        if (this.dice.nextBoolean()) this.green.pen(this.far);
    }

    private void hamlet() {
        this.temple(false);
        boolean orc = this.race == Race.ORC;
        if (orc) this.folk.longhouse(this.near);
        this.trades.tavern(this.near, 0);
        if (this.hall == null) this.trades.smithy(this.near);
        this.dwellings(this.roll(6, 10));
        this.living(3 + (this.design.wealth() > 0 ? 1 : 0), 1);
        if (this.design.age() == 2 || this.dice.nextInt(5) == 0) this.crafts.ruin(this.far);
        else if (this.design.age() == 0 || this.dice.nextInt(4) == 0) this.homes.unfinished(this.lanes.mid(0.7));
        if (this.dice.nextInt(3) == 0) this.works.shop("shop_food", Job.COOK, this.near);
        if (this.dice.nextInt(3) == 0) this.crafts.washhouse(this.mid);
        else if (this.dice.nextInt(3) == 0) this.crafts.dovecote(this.far);
        this.dwellings(2);
    }

    private void village() {
        this.temple(this.dice.nextInt(3) > 0);
        this.trades.tavern(this.near, this.roll(1, 2));
        if (this.race == Race.ORC) this.folk.longhouse(this.near);
        else if (this.hall == null) this.trades.hall(this.near);
        if (this.hall == null) this.trades.smithy(this.near);
        this.trades.shop("shop_food", Job.COOK, this.near);
        this.trades.shop(this.race == Race.TIEFLING || this.race == Race.ELF || this.race == Race.FAE ? "shop_mage" : this.dice.nextBoolean() ? "shop_cloth" : "shop_hunt", this.race == Race.TIEFLING || this.race == Race.ELF || this.race == Race.FAE ? Job.MAGE : Job.MERCHANT, this.near);
        if (this.lanes.fort == 0) this.trades.guardhouse(5, this.mid);
        if (this.lanes.fort == 0 && this.design.living() != Livelihood.ARMS) this.crafts.training(this.lanes.mid(0.7));
        if (this.design.living() != Livelihood.TRADE) this.crafts.caravan(this.lanes.mid(0.8));
        this.dwellings(this.roll(20, 30));
        this.living(5, 3);
        this.extras(3);
        this.dwellings(6);
    }

    private void market() {
        this.temple(true);
        this.trades.hall(this.near);
        this.trades.tavern(this.near, this.roll(1, 2));
        this.trades.smithy(this.near);
        this.trades.shop("shop_food", Job.COOK, this.near);
        this.trades.shop("shop_mage", Job.MAGE, this.near);
        this.trades.shop("shop_cloth", Job.MERCHANT, this.near);
        this.trades.shop("shop_hunt", Job.HUNTER, this.near);
        this.trades.envoys(this.near);
        if (this.design.living() != Livelihood.ARCANE) this.trades.mageTower(this.mid);
        if (this.lanes.fort == 0) this.trades.guardhouse(8, this.mid);
        if (this.design.living() != Livelihood.ARMS || this.lanes.fort > 0) this.crafts.training(this.lanes.mid(0.6));
        if (this.design.living() != Livelihood.TRADE) this.crafts.caravan(this.lanes.mid(0.8));
        if (this.dice.nextBoolean() && this.design.living() != Livelihood.TRADE) this.crafts.marketHall(this.near);
        // a second tavern where the road comes in
        if (this.design.wealth() > 0) this.trades.tavern(this.lanes.mid(0.8), 0);
        this.dwellings(this.roll(42, 60));
        this.living(6, 4);
        this.extras(6);
        this.dwellings(10);
    }

    /** what a place has besides, some here and others there */
    private void extras(int n) {
        // a young place still builds
        int sites = this.design.age() == 0 ? 2 : this.design.wealth() == 2 ? 1 : this.dice.nextInt(3) == 0 ? 1 : 0;
        for (int i = 0; i < sites; i++) this.homes.unfinished(this.lanes.mid(0.7));
        List<java.util.function.BooleanSupplier> all = new ArrayList<>(List.of(() -> this.crafts.washhouse(this.mid), () -> this.crafts.dovecote(this.far), () -> this.crafts.watch(this.far, 2), () -> this.crafts.herbs(this.mid), () -> this.folk.graveyard(this.far), () -> this.crafts.orchard(this.far),
                () -> this.crafts.warehouse(this.mid), () -> this.works.stables(this.mid), () -> this.crafts.hostel(this.mid), () -> this.crafts.barn(this.lanes.mid(0.8))));
        java.util.Collections.shuffle(all, new java.util.Random(this.dice.nextLong()));
        if (this.design.age() == 2) all.addFirst(() -> this.crafts.ruin(this.lanes.mid(0.7)));
        for (int i = 0; i < Math.min(n, all.size()); i++) all.get(i).getAsBoolean();
    }

    // ---- all that is small

    private void finish() {
        Family family = this.design.family();
        double r = this.lanes.r;
        this.lanes.rocks();
        this.lanes.dig();
        if (!this.lanes.quay.isEmpty()) this.crafts.jetties(this.lanes.quay, this.kind == Kind.INN ? 1 : this.town() ? 6 : 3);
        int marks = this.kind == Kind.INN ? this.dice.nextInt(2) : this.kind == Kind.HAMLET ? 1 : this.town() ? 3 : 2;
        for (int i = 0; i < marks; i++) this.marks.somewhere(this.green, r * 0.35, r * 1.02, 7);
        if (family == Family.KNOLL && this.lanes.crown != null && this.land.use(this.lanes.crown.getX(), this.lanes.crown.getZ()) == Land.PLAZA) this.marks.on(this.lanes.crown, this.kind == Kind.INN ? 2 : 4);
        this.green.things(switch (this.kind) {
            case INN -> 7;
            case HAMLET -> 13;
            case BIG_HAMLET -> 22;
            default -> 30;
        }, r);
        if (this.race == Race.DRAGONBORN) new Hamlets(this.site).scars();
        this.green.lamps(12 - this.design.wealth() + this.dice.nextInt(2));
        this.wild();
        double dense = switch (this.race) {
            case ELF, LYCAN -> 0.9;
            case ORC, DRAGONBORN -> 0.25;
            default -> 0.45;
        };
        if (family == Family.CLEARINGS) dense += 0.5;
        if (this.dry()) dense = Math.min(dense, 0.2);
        this.green.trees(dense, r + 14, this.kinds());
        this.green.weeds(this.dry() ? 0.04 : 0.17, this.race == Race.FAE ? 0.2 : 0.05);
        this.people();
    }

    private Green.Tree[] kinds() {
        String trunk = this.site.style.trunk;
        if (trunk.startsWith("spruce")) return new Green.Tree[]{Green.Tree.CONE, Green.Tree.CONE, Green.Tree.ROUND};
        if (trunk.startsWith("acacia") || trunk.startsWith("jungle") || trunk.startsWith("mangrove")) return new Green.Tree[]{Green.Tree.WIDE, Green.Tree.WIDE, Green.Tree.ROUND};
        return switch (this.race) {
            case ELF -> new Green.Tree[]{Green.Tree.GREAT, Green.Tree.GREAT, Green.Tree.ROUND};
            case ORC, TIEFLING, DRAGONBORN -> new Green.Tree[]{Green.Tree.WIDE, Green.Tree.ROUND};
            default -> new Green.Tree[]{Green.Tree.ROUND, Green.Tree.ROUND, Green.Tree.GREAT};
        };
    }

    /** what grows between the houses of this lineage only */
    private void wild() {
        if (this.race != Race.FELINE && this.race != Race.FAE && this.race != Race.STONEKIN || this.kind == Kind.INN) return;
        Hamlets old = new Hamlets(this.site);
        for (int i = 0; i < this.lanes.r * 0.8; i++) {
            double a = this.dice.nextDouble() * 6.28, far = 12 + this.dice.nextDouble() * (this.lanes.r - 8);
            int x = (int) (Math.cos(a) * far), z = (int) (Math.sin(a) * far), y = this.land.level(x, z);
            if (!this.green.clear(x, z, 3) || this.land.near(x, z) > 5 || this.land.wet(x, z)) continue;
            switch (this.race) {
                case FELINE -> {
                    if (i % 2 == 0 && this.dry()) old.palm(x, y, z);
                }
                case FAE -> this.folk.flower(x, y, z);
                default -> {
                    Brush at = new Brush(this.site.plan, x, y, z, Rotation.NONE);
                    if (i % 2 == 0) this.folk.crystal(at, 0, 1, 0, 1 + this.dice.nextInt(3));
                    else for (int q = 0; q <= 3 + i % 3; q++) at.set(0, q, 0, q % 2 == 0 ? "stone" : "andesite");
                    this.land.use(x, z, Land.PROP);
                }
            }
        }
    }

    private void people() {
        double r = this.lanes.r;
        int most = switch (this.kind) {
            case INN -> this.roll(9, 12);
            case HAMLET -> this.roll(12, 19);
            case BIG_HAMLET -> this.roll(38, 52);
            default -> this.roll(62, 82);
        };
        if (this.kind != Kind.INN) {
            this.site.patrol(this.big() ? 3 : 2, 5, this.big() ? 16 : 13, 6);
            this.site.patrol(this.town() ? 6 : this.big() ? 3 : 1, r * 0.5, r * 1.02, 20);
        }
        if (this.kind != Kind.HAMLET) {
            BlockPos beggar = this.site.corner(this.kind == Kind.INN ? 4 : 10, r * 0.5);
            if (beggar != null) this.site.post(beggar, Job.BEGGAR, this.kind == Kind.INN ? 12 : 34, -1);
        } else {
            // somebody who buys and sells, somebody who hunts
            BlockPos at = this.site.corner(4, 20);
            if (at != null) this.site.post(at, Job.MERCHANT, 6, -1);
            at = this.site.corner(6, 30);
            if (at != null) this.site.post(at, Job.HUNTER, 9, -1);
            if (this.race == Race.ELF || this.race == Race.FAE || this.race == Race.TIEFLING) {
                at = this.site.corner(4, 26);
                if (at != null) this.site.post(at, Job.MAGE, 8, -1);
            }
        }
        if (this.kind == Kind.INN) this.site.settle(most, () -> {
            BlockPos at = this.site.corner(3, 24);
            Job[] jobs = {Job.MERCHANT, Job.HUNTER, Job.MAGE, Job.MINER, Job.TAMER};
            return at == null ? null : new Site.Post(at, jobs[this.dice.nextInt(jobs.length)], 90, -1);
        });
        else this.site.settle(most, () -> this.site.idle(r * 0.72));
    }

    static Direction side(double x, double z) {
        return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.EAST : Direction.WEST : z > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
