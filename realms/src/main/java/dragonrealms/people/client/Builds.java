package dragonrealms.people.client;

import dragonheroes.Race;
import dragonrealms.people.Guise;
import dragonrealms.realm.Job;

/** The builds that grown people come in: slight, common, stout and strong, of women and of men. Children have none. */
final class Builds {
    /** bust, waist, hips, shoulders, belly, chest, arms, legs: see dragonmotion.client.Figure */
    static final float[][] ALL = {null,
            {0.8F, 0.55F, 0.2F, -0.1F, 0, 0, 0, 0}, {1.05F, 0.55F, 0.5F, 0, 0, 0, 0, 0.1F}, {1.25F, 0.05F, 0.75F, 0.1F, 0.45F, 0, 0.25F, 0.3F}, {0.85F, 0.4F, 0.4F, 0.3F, 0, 0, 0.3F, 0.2F},
            {0, 0.35F, -0.1F, 0.1F, 0, 0, 0, 0}, {0, 0.15F, 0, 0.35F, 0, 0.2F, 0.1F, 0}, {0, -0.35F, 0.35F, 0.35F, 1.15F, 0.15F, 0.3F, 0.3F}, {0, 0.25F, 0, 0.75F, 0, 0.5F, 0.55F, 0.2F}};
    private static final int SLIGHT = 0, COMMON = 1, STOUT = 2, STRONG = 3;

    private Builds() {
    }

    static int of(Guise g) {
        if (g.age().child()) return 0;
        // skin and bones, or stone
        if (g.race() == Race.REVENANT || g.race() == Race.STONEKIN) return g.woman() ? 1 : 0;
        int n = g.dice(61) % 100, build = n < 30 ? SLIGHT : n < 72 ? COMMON : n < 86 ? STOUT : STRONG;
        Job job = g.job();
        boolean labour = job.fights || job == Job.SMITH || job == Job.MINER, table = job == Job.COOK || job == Job.MERCHANT || job == Job.LORD;
        if (labour && (build == STOUT && job.fights || n % 2 == 0)) build = STRONG;
        else if (table && n % 3 == 0) build = STOUT;
        if ((g.race() == Race.ELF || g.race() == Race.FAE) && build != STRONG) build = n % 3 == 0 ? COMMON : SLIGHT;
        else if (g.race() == Race.ORC && build == SLIGHT) build = STRONG;
        else if (g.race() == Race.DWARF && build == SLIGHT) build = n % 2 == 0 ? STOUT : STRONG;
        if (job == Job.BEGGAR) build = SLIGHT;
        return (g.woman() ? 1 : 5) + build;
    }
}
