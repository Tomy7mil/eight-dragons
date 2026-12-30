package dragonrealms.build;

import dragonheroes.Race;
import dragonrealms.build.Kit.Paint;
import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;
import java.util.List;

/** Small villages, each lineage in its own way. */
final class Hamlets {
    private final Site site;
    private final Works works;
    private final Folk folk;
    private final Green green;
    private final Temples temples;
    private final Taste near = (x, z, _, _) -> Math.hypot(x, z) * 0.4, far = (x, z, _, _) -> -Math.hypot(x, z) * 0.3;

    Hamlets(Site site) {
        this.site = site;
        this.works = new Works(site);
        this.folk = new Folk(site);
        this.green = new Green(site);
        this.temples = new Temples(site);
    }

    static void draw(Site site) {
        if (site.race == Race.TRITON) Depths.draw(site);
        else new Hamlets(site).all();
    }

    private void all() {
        Site site = this.site;
        Land land = site.land;
        Race race = site.race;
        land.smooth(4, 2);
        land.homing(32, 50, Math::hypot);
        site.plaza(0, 0, race == Race.ORC || race == Race.DRAGONBORN || race == Race.LYCAN || race == Race.STONEKIN ? 12 : 10, 0.4, 0);
        List<BlockPos> decks = new ArrayList<>();
        double turn = site.dice.nextDouble() * Math.PI * 2;
        if (race == Race.ELF) {
            for (int i = 0; i < 5; i++) {
                double a = turn + (i + 0.5) * Math.PI * 2 / 5, r = 27 + site.dice.nextInt(4);
                decks.add(new BlockPos((int) (Math.cos(a) * r), 0, (int) (Math.sin(a) * r)));
            }
            float high = 0;
            for (BlockPos t : decks) high = Math.max(high, land.soft(t.getX(), t.getZ()));
            this.folk.trees(decks, Math.max(9, Math.round(high) + 7));
        }
        int n = race == Race.ELF ? 5 : 3 + site.dice.nextInt(2);
        BlockPos hall = race == Race.DWARF ? Halls.place(site) : null;
        for (int i = 0; i < n; i++) {
            double a = turn + i * Math.PI * 2 / n, r = 47;
            site.lane(site.way(Math.cos(a) * 8, Math.sin(a) * 8, Math.cos(a) * r, Math.sin(a) * r, 1, 1.4, false), race == Race.HUMAN ? 1.5 : 1.2);
        }
        if (hall != null) site.street(site.way(0, 0, hall.getX(), hall.getZ(), 1, 0.3, false), 2);
        land.grade();
        if (hall != null) Halls.draw(site);
        switch (race) {
            case HUMAN -> this.human();
            case ELF -> this.elf();
            case DWARF -> this.dwarf();
            case ORC -> this.orc();
            case DRAGONBORN -> this.dragonborn();
            case FELINE -> this.feline();
            case LYCAN -> this.lycan();
            case TIEFLING -> this.tiefling();
            case FAE -> this.fae();
            case REVENANT -> this.revenant();
            case STONEKIN -> this.stonekin();
            default -> {
            }
        }
        site.patrol(2, 6, 14, 6);
        site.patrol(1, 30, 45, 30);
        site.settle(16, () -> site.idle(30));
    }

    private void times(int n, Runnable what) {
        for (int i = 0; i < n; i++) what.run();
    }

    /** people who work out in the open */
    private void out(Job... jobs) {
        int rank = 7;
        for (Job job : jobs) {
            BlockPos at = this.site.corner(4, 26);
            if (at != null) this.site.post(at, job, rank++, -1);
        }
    }

    private void finish(int lamps, double trees, Green.Tree[] kinds, double grass, double flowers) {
        this.site.pave();
        this.green.lamps(lamps);
        if (trees > 0) this.green.trees(trees, 56, kinds);
        this.green.weeds(grass, flowers);
    }

    private static Green.Tree[] kinds(Green.Tree... all) {
        return all;
    }

    /** a pond in the middle of the square, with whatever grows in it */
    void pond(double r, String rim, boolean lilies) {
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        Paint edge = this.site.mix(rim);
        for (int x = Mth.floor(-r - 2); x <= r + 2; x++) for (int z = Mth.floor(-r - 2); z <= r + 2; z++) {
            double far = Math.hypot(x, z) + (this.site.plan.noise(x * 0.3, 2, z * 0.3) - 0.5) * 1.5;
            if (far > r + 1) continue;
            if (far > r) b.set(x, 0, z, edge.at(x, 0, z));
            else {
                b.set(x, -2, z, edge.at(x, -2, z));
                b.set(x, -1, z, far < r - 1.4 ? Kit.of("water") : edge.at(x, -1, z));
                b.set(x, 0, z, "water");
                if (lilies && this.site.dice.nextInt(5) == 0) b.set(x, 1, z, "lily_pad");
            }
        }
    }

    // ---- one by one

    private void human() {
        this.works.fountain(2);
        this.temples.temple(false, this.near);
        this.works.smithy(this.near);
        this.times(3, () -> this.works.house(this.near));
        this.times(3, () -> this.works.cottage(this.near));
        this.times(3, () -> this.green.field(this.far));
        this.green.pen(this.far);
        this.works.lumber(this.far);
        this.green.things(14, 42);
        this.finish(10, 0.45, kinds(Green.Tree.ROUND, Green.Tree.ROUND, Green.Tree.GREAT), 0.18, 0.05);
        this.out(Job.MERCHANT, Job.HUNTER);
    }

    private void elf() {
        this.pond(3.6, "moss_block*2,polished_calcite,calcite", true);
        this.temples.temple(false, this.near);
        this.times(3, () -> this.folk.bower(this.near));
        this.green.field(this.far);
        this.green.things(10, 40);
        this.finish(9, 0.75, kinds(Green.Tree.GREAT, Green.Tree.ROUND), 0.25, 0.10);
        this.out(Job.HUNTER, Job.MAGE, Job.HUNTER, Job.TAMER, Job.MERCHANT, Job.COOK);
    }

    private void dwarf() {
        this.works.fountain(2);
        this.temples.temple(false, this.near);
        this.times(3, () -> this.works.cottage(this.near));
        this.works.mine(this.far);
        this.green.things(8, 40);
        this.finish(10, 0.45, kinds(Green.Tree.CONE), 0.12, 0.02);
        this.out(Job.MINER, Job.MERCHANT);
    }

    private void orc() {
        this.folk.palisade(33, false);
        // the great fire
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        b.drum(0, 0, 2.6, 3.6, 0, 0, "cobblestone,blackstone");
        b.drum(0, 0, -1, 2.6, 0, 0, "netherrack,magma_block,coal_block");
        b.drum(0, 0, -1, 1.5, 1, 1, "campfire[lit=true,signal_fire=true]");
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3, x = Math.cos(a), z = Math.sin(a);
            b.line(x * 4.4, 1, z * 4.4, x * 3.4, 4, z * 3.4, 0, (_, _, _) -> Kit.of("bone_block"));
            b.set((int) Math.round(Math.cos(a + 0.5) * 6), 1, (int) Math.round(Math.sin(a + 0.5) * 6), "stripped_spruce_log[axis=x]");
        }
        Taste within = (x, z, _, _) -> Math.hypot(x, z) * 0.4 + (Math.hypot(x, z) > 29 ? 1e19 : 0);
        this.folk.longhouse(within);
        this.temples.temple(false, within);
        this.times(5, () -> this.folk.tent(within));
        this.times(2, () -> this.folk.lookout((x, z, _, _) -> Math.abs(Math.hypot(x, z) - 27) + (Math.hypot(x, z) > 30 ? 1e19 : 0), 7));
        this.green.pen(this.near);
        this.green.things(10, 30);
        this.finish(12, 0.25, kinds(Green.Tree.WIDE), 0.10, 0.03);
        this.folk.palisade(33, true);
        this.out(Job.SMITH, Job.HUNTER, Job.COOK, Job.TAMER);
    }

    private void dragonborn() {
        this.folk.dragon(0, 1, 0, "cinnabar_bricks*2,polished_cinnabar,red_terracotta", "bone_block");
        this.folk.pagoda(this.near, 2);
        this.temples.temple(false, this.near);
        this.times(5, () -> this.folk.pagoda(this.near, 1));
        this.works.smithy(this.near);
        this.green.things(8, 40);
        this.site.pave();
        this.scars();
        this.green.lamps(10);
        this.green.trees(0.25, 50, Green.Tree.WIDE);
        this.green.weeds(0.05, 0.04);
        this.out(Job.LORD, Job.MAGE, Job.TAMER, Job.HUNTER, Job.MERCHANT);
    }

    /** the ground of a volcano: black patches with embers in them */
    void scars() {
        Land land = this.site.land;
        Paint rock = this.site.mix("smooth_basalt*2,blackstone*2,basalt,tuff,magma_block");
        for (int x = -land.radius; x <= land.radius; x++) for (int z = -land.radius; z <= land.radius; z++) {
            int y = land.level(x, z);
            if (land.near(x, z) > 6 || !this.site.open(x, z) || land.wet(x, z) || this.site.plan.noise(x * 0.09, 12, z * 0.09) < 0.45) continue;
            if (land.near(x, z) <= 2) this.site.plan.set(x, y, z, rock.at(x, y, z));
        }
    }

    private void feline() {
        this.pond(4, "smooth_sandstone*2,cut_sandstone", false);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.6;
            this.palm((int) Math.round(Math.cos(a) * 6), 0, (int) Math.round(Math.sin(a) * 6));
        }
        this.temples.temple(false, this.near);
        this.times(2, () -> this.folk.adobe(this.near, 2));
        this.times(4, () -> this.folk.adobe(this.near, 1));
        for (int i = 0; i < 2; i++) this.folk.perch(this.green.nook(7, 7, 12, 34));
        for (int i = 0; i < 3; i++) {
            Brush b = this.green.nook(4, 4, 11, 26);
            if (b != null) this.works.stall(b, List.of("orange", "magenta", "cyan").get(i), i == 1 ? "shop_cloth" : "shop_food", i == 1 ? Job.COOK : Job.MERCHANT);
        }
        this.green.field(this.far);
        this.green.things(8, 40);
        this.site.pave();
        this.green.lamps(9);
        for (int i = 0; i < 12; i++) {
            double a = this.site.dice.nextDouble() * 6.28, r = 14 + this.site.dice.nextInt(30);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (this.green.clear(x, z, 3) && this.site.land.near(x, z) < 6) this.palm(x, this.site.land.level(x, z), z);
        }
        this.green.weeds(0.03, 0.02);
        this.out(Job.HUNTER, Job.TAMER, Job.MAGE);
    }

    void palm(int x, int y, int z) {
        Plan plan = this.site.plan;
        int tall = 6 + this.site.dice.nextInt(4), dx = this.site.dice.nextInt(3) - 1, dz = dx == 0 ? 1 : 0, px = x, pz = z;
        for (int i = 1; i <= tall; i++) {
            if (i == tall / 2 || i == tall - 1) {
                px += dx;
                pz += dz;
            }
            plan.set(px, y + i, pz, Kit.of("stripped_jungle_log"));
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            for (int k = 1; k <= 4; k++) {
                int lx = px + (int) Math.round(Math.cos(a) * k), lz = pz + (int) Math.round(Math.sin(a) * k), ly = y + tall + (k < 3 ? 1 : k == 3 ? 0 : -1);
                if (plan.get(lx, ly, lz) == null || plan.free(lx, ly, lz)) plan.set(lx, ly, lz, Kit.of("jungle_leaves[persistent=true]"));
            }
        }
        plan.set(px, y + tall + 1, pz, Kit.of("jungle_leaves[persistent=true]"));
        this.site.land.use(x, z, Land.PROP);
    }

    private void lycan() {
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        b.drum(0, 0, -1, 4.2, 0, 0, "polished_andesite,smooth_stone");
        b.drum(0, 0, -1, 3, 0, 0, "quartz_block,smooth_quartz");
        // a crescent of light on the floor
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (Math.hypot(x, z) <= 3 && Math.hypot(x - 1.5, z) > 2.6) b.set(x, 0, z, "sea_lantern");
        this.folk.henge(0, 0, 0, 8.4, 8, "stone*2,mossy_cobblestone,andesite,mossy_stone_bricks", "soul_lantern");
        this.folk.lodge(this.near, 2);
        this.temples.temple(false, this.near);
        this.times(4, () -> this.folk.lodge(this.near, 1));
        for (int i = 0; i < 3; i++) this.folk.rack(this.green.nook(5, 1, 12, 34));
        this.folk.lookout(this.far, 8);
        this.green.things(8, 40);
        this.finish(11, 1.0, kinds(Green.Tree.CONE, Green.Tree.CONE, Green.Tree.GREAT), 0.2, 0.06);
        this.out(Job.LORD, Job.HUNTER, Job.HUNTER, Job.TAMER, Job.SMITH, Job.COOK);
    }

    private void tiefling() {
        this.works.fountain(2);
        this.temples.temple(this.site.faith == Faith.SATANIC, this.near);
        this.times(3, () -> this.folk.crooked(this.near, 3));
        this.times(3, () -> this.folk.crooked(this.near, 2));
        this.works.shop("shop_mage", Job.MAGE, this.near);
        this.green.things(8, 40);
        this.finish(8, 0.55, kinds(Green.Tree.WIDE, Green.Tree.ROUND), 0.14, 0.08);
        this.out(Job.MERCHANT, Job.MAGE, Job.COOK, Job.SMITH);
    }

    private void fae() {
        this.pond(4, "moss_block*3,rooted_dirt", true);
        this.temples.temple(false, this.near);
        this.times(3, () -> this.folk.mushroom(this.near, 2));
        this.times(4, () -> this.folk.mushroom(this.near, 1));
        this.green.field(this.far);
        this.green.things(8, 40);
        this.site.pave();
        this.green.lamps(12);
        for (int i = 0; i < 40; i++) {
            double a = this.site.dice.nextDouble() * 6.28, r = 12 + this.site.dice.nextInt(32);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (this.green.clear(x, z, 3) && this.site.land.near(x, z) < 5) this.folk.flower(x, this.site.land.level(x, z), z);
        }
        this.green.trees(0.45, 54, Green.Tree.ROUND, Green.Tree.WIDE);
        this.green.weeds(0.2, 0.22);
        this.out(Job.MAGE, Job.FARMER, Job.MERCHANT, Job.TAMER, Job.COOK);
    }

    private void revenant() {
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        b.drum(0, 0, -1, 3.4, 0, 0, "cobbled_deepslate,soul_soil");
        b.drum(0, 0, -1, 1.4, 1, 1, "polished_andesite");
        b.set(0, 1, 0, "soul_soil");
        // a dead tree with lights on it
        for (int y = 2; y <= 8; y++) b.set(0, y, 0, "pale_oak_log");
        for (int i = 0; i < 5; i++) {
            double a = i * 1.26;
            int ex = (int) Math.round(Math.cos(a) * 3.4), ez = (int) Math.round(Math.sin(a) * 3.4), ey = 8 + i % 3;
            b.line(0, 6 + i % 2, 0, ex, ey, ez, 0, (_, _, _) -> Kit.of("pale_oak_wood"));
            b.set(ex, ey - 1, ez, "iron_chain");
            b.set(ex, ey - 2, ez, "soul_lantern[hanging=true]");
        }
        this.folk.graveyard(this.near);
        this.temples.temple(false, this.near);
        this.times(6, () -> this.folk.gaunt(this.near));
        this.green.things(5, 40);
        this.finish(9, 0.5, kinds(Green.Tree.GREAT, Green.Tree.WIDE), 0.10, 0.05);
        this.out(Job.LORD, Job.MAGE, Job.MINER, Job.MERCHANT, Job.SMITH, Job.HUNTER);
    }

    private void stonekin() {
        this.folk.henge(0, 0, 0, 8.6, 9, "stone*2,andesite,tuff,mossy_cobblestone", null);
        Brush b = new Brush(this.site.plan, 0, 0, 0, Rotation.NONE);
        b.drum(0, 0, -1, 3.2, 0, 0, "smooth_basalt,calcite");
        this.folk.crystal(b, 0, 1, 0, 5);
        for (Direction f : Kit.SIDES) this.folk.crystal(b, f.getStepX() * 2 + f.getStepZ(), 1, f.getStepZ() * 2 - f.getStepX(), 1 + this.site.dice.nextInt(3));
        this.temples.temple(false, this.near);
        this.times(2, () -> this.folk.barrow(this.near, 2));
        this.times(5, () -> this.folk.barrow(this.near, 1));
        this.works.mine(this.far);
        this.site.pave();
        this.green.lamps(11);
        for (int i = 0; i < 24; i++) {
            double a = this.site.dice.nextDouble() * 6.28, r = 13 + this.site.dice.nextInt(32);
            int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            if (!this.green.clear(x, z, 2) || this.site.land.near(x, z) > 5) continue;
            Brush at = new Brush(this.site.plan, x, this.site.land.level(x, z), z, Rotation.NONE);
            if (i % 2 == 0) this.folk.crystal(at, 0, 1, 0, 1 + this.site.dice.nextInt(3));
            else for (int y = 0; y <= 3 + i % 3; y++) at.set(0, y, 0, y % 2 == 0 ? "stone" : "andesite");
            this.site.land.use(x, z, Land.PROP);
        }
        this.green.trees(0.35, 54, Green.Tree.ROUND);
        this.green.weeds(0.2, 0.06);
        this.out(Job.MINER, Job.MINER, Job.SMITH, Job.MAGE, Job.FARMER);
    }
}
