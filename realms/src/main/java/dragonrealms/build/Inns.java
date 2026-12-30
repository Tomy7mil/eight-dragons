package dragonrealms.build;

import dragonrealms.build.Site.Taste;
import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;

/** An inn where two roads cross, far from everybody else: beds, warm food, a stable, and people who are on their way. */
final class Inns {
    private Inns() {
    }

    static void draw(Site site) {
        Land land = site.land;
        Works works = new Works(site);
        Green green = new Green(site);
        land.smooth(5, 2);
        land.homing(26, 40, Math::hypot);
        site.strangers = 2;
        site.plaza(0, 0, 8, 0.35, 0);
        double turn = site.dice.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2 + (site.dice.nextDouble() - 0.5) * 0.5;
            site.lane(site.way(Math.cos(a) * 6, Math.sin(a) * 6, Math.cos(a) * 36, Math.sin(a) * 36, 1, 1.2, false), 1.7);
        }
        land.grade();
        Taste near = (x, z, _, _) -> Math.hypot(x, z) * 0.4, far = (x, z, _, _) -> Math.abs(Math.hypot(x, z) - 24) * 0.3;
        works.fountain(2);
        works.tavern(near);
        works.stables(near);
        if (site.dice.nextBoolean()) works.smithy(far);
        else works.shop("shop_food", Job.COOK, far);
        works.guardhouse(2, far);
        works.cottage(far);
        green.pen(far);
        green.field(far);
        green.things(7, 30);
        site.pave();
        green.lamps(9);
        green.trees(0.5, 44, Green.Tree.ROUND, Green.Tree.GREAT);
        green.weeds(0.16, 0.05);
        BlockPos beggar = site.corner(4, 14);
        if (beggar != null) site.post(beggar, Job.BEGGAR, 12, -1);
        site.settle(11, () -> {
            BlockPos at = site.corner(3, 24);
            Job[] jobs = {Job.MERCHANT, Job.HUNTER, Job.MAGE, Job.MINER, Job.TAMER};
            return at == null ? null : new Site.Post(at, jobs[site.dice.nextInt(jobs.length)], 90, -1);
        });
    }
}
