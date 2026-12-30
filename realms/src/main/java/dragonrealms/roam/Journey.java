package dragonrealms.roam;

import dragonrealms.accord.Accords;
import dragonrealms.bond.Soul;
import dragonrealms.saga.Boon;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Saga;
import dragonrealms.saga.Sagas;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What becomes of a party while nobody sees it: steps along a line, work by the hour, wounds and finds by the dice. It costs next to nothing. */
final class Journey {
    /** blocks in a tick, with all the stops of a road */
    private static final double PACE = 0.13;
    /** ticks that a day's work takes */
    private static final int WORK = 5200;

    private Journey() {
    }

    static void advance(ServerLevel level, Parties all, Party p, int ticks) {
        long now = level.getGameTime();
        RandomSource dice = level.getRandom();
        // nobody walks with those whom nobody can see
        p.fellows.clear();
        if (p.sent && now > p.ends) {
            all.over(level, p, p.flat(p.site) < 400);
            return;
        }
        if (!p.sent && now > p.ends && p.stage != Party.Stage.BACK) p.stage(Party.Stage.BACK, now);
        switch (p.stage) {
            case REST -> {
            }
            case CAMP -> {
                if (Camp.late(level)) {
                    heal(p, ticks * 0.02F);
                    return;
                }
                p.count(Party.Tally.NIGHTS, 1);
                for (Soul s : p.folk) earn(level, s, Craft.ROAD, 6);
                p.fire = null;
                all.leave(p);
                p.stage(p.then == Party.Stage.CAMP ? Party.Stage.GO : p.then, now);
            }
            case GO, BACK -> {
                if (Camp.late(level) && !p.sent) {
                    p.then = p.stage;
                    p.stage(Party.Stage.CAMP, now);
                    return;
                }
                boolean out = p.stage == Party.Stage.GO;
                BlockPos to = out ? p.site : p.home != null ? p.home.centre() : p.from;
                double far = p.flat(to), close = !out && p.home != null ? p.home.kind().radius : 6, pace = PACE * (1 + walk(level, p));
                // who is sent somewhere gets there in time, however far it is
                if (p.sent) pace = Math.max(pace, far / Math.max(2000, p.ends - now - 4000));
                double step = pace * ticks;
                if (step < far - close) {
                    Vec3 way = new Vec3(to.getX() + 0.5 - p.at.x, 0, to.getZ() + 0.5 - p.at.z).normalize().scale(step);
                    p.at = p.at.add(way);
                    if (dice.nextInt(20) == 0) earn(level, p.folk.get(dice.nextInt(p.folk.size())), Craft.ROAD, 3);
                    danger(level, p, ticks);
                    return;
                }
                p.at = new Vec3(to.getX() + 0.5, p.at.y, to.getZ() + 0.5);
                if (out && p.goal != null) all.over(level, p, true);
                else if (out) p.stage(p.purpose == Purpose.WANDER ? Party.Stage.BACK : Party.Stage.WORK, now);
                else if (p.home != null) all.over(level, p, true);
                else {
                    // the road never ends
                    double turn = dice.nextDouble() * Math.PI * 2;
                    p.from = BlockPos.containing(p.at);
                    p.site = p.from.offset((int) (Math.cos(turn) * 220), 0, (int) (Math.sin(turn) * 220));
                    p.purpose = dice.nextInt(3) == 0 && !p.outlaw ? Work.calls(level, p, dice) : Purpose.WANDER;
                    p.need = Work.need(p.purpose, p.folk.size());
                    java.util.Arrays.fill(p.tally, 0);
                    p.done = 0;
                    p.ends = now + 72000;
                    p.stage(Party.Stage.GO, now);
                }
            }
            case WORK -> {
                if (Camp.late(level)) {
                    p.then = Party.Stage.WORK;
                    p.stage(Party.Stage.CAMP, now);
                    return;
                }
                float before = p.done;
                p.done = Math.min(1, p.done + ticks / (float) WORK * (0.8F + 0.12F * p.folk.size()));
                int got = Math.round(p.need * p.done) - p.tally(Party.Tally.GOT);
                if (got > 0) {
                    p.count(Party.Tally.GOT, got);
                    Soul s = p.folk.get(dice.nextInt(p.folk.size()));
                    for (ItemStack stack : finds(p.purpose, got, dice)) p.load(stack);
                    earn(level, s, switch (p.purpose) {
                        case WOOD -> Craft.WOOD;
                        case MINE -> Craft.MINING;
                        case GATHER -> Craft.LAND;
                        case HUNT -> Craft.BOW;
                        case DELVE -> Craft.BLADE;
                        default -> Craft.ROAD;
                    }, 2 + got);
                }
                danger(level, p, ticks);
                if (p.done >= 1 || before >= 1) p.stage(Party.Stage.BACK, now);
            }
        }
    }

    private static void earn(ServerLevel level, Soul s, Craft craft, float xp) {
        Sagas.of(level.getServer()).earn(s.id, s.guise, craft, xp);
    }

    private static float walk(ServerLevel level, Party p) {
        Saga saga = Sagas.of(level.getServer()).of(p.first().id, p.first().guise);
        return saga.boon(Boon.WALK);
    }

    private static void heal(Party p, float by) {
        for (Soul s : p.folk) if (s.health >= 0) {
            s.health += by;
            if (s.health > 60) s.health = -1;
        }
    }

    static ItemStack[] finds(Purpose purpose, int n, RandomSource dice) {
        String thing = switch (purpose) {
            case WOOD -> dice.nextInt(3) == 0 ? "birch_log" : dice.nextBoolean() ? "spruce_log" : "oak_log";
            case MINE -> switch (dice.nextInt(9)) {
                case 0, 1, 2 -> "coal";
                case 3, 4 -> "raw_iron";
                case 5 -> "raw_copper";
                case 6 -> "raw_gold";
                case 7 -> "redstone";
                default -> dice.nextInt(4) == 0 ? "diamond" : "lapis_lazuli";
            };
            case HUNT -> dice.nextInt(4) == 0 ? "leather" : dice.nextBoolean() ? "beef" : "mutton";
            case GATHER -> switch (dice.nextInt(5)) {
                case 0 -> "sweet_berries";
                case 1 -> "brown_mushroom";
                case 2 -> "dandelion";
                case 3 -> "cod";
                default -> "poppy";
            };
            default -> "";
        };
        return thing.isEmpty() ? new ItemStack[]{Work.find(dice, purpose)} : new ItemStack[]{dragonheroes.Growth.thing(thing + "*" + Math.clamp(n, 1, 32))};
    }

    /** Out there something can always happen: wounds, now and then a grave. Those who are strong, and many, have less to fear. */
    private static void danger(ServerLevel level, Party p, int ticks) {
        RandomSource dice = level.getRandom();
        if (dice.nextFloat() > ticks / 6000F * (level.isDarkOutside() ? 2 : 1)) return;
        Sagas sagas = Sagas.of(level.getServer());
        float strength = 0;
        for (Soul s : p.folk) strength += sagas.of(s.id, s.guise).level() + 4;
        p.count(Party.Tally.SLAIN, 1 + dice.nextInt(2));
        for (Soul s : p.folk) earn(level, s, s.guise.job() == dragonrealms.realm.Job.HUNTER ? Craft.BOW : s.guise.job() == dragonrealms.realm.Job.MAGE ? Craft.MAGIC : Craft.BLADE, 5);
        if (dice.nextFloat() * 40 < strength) return;
        Soul hurt = p.folk.get(dice.nextInt(p.folk.size()));
        if (hurt.health < 0) hurt.health = 24;
        hurt.health -= 6 + dice.nextInt(12);
        if (hurt.health > 0) return;
        // somebody whom a player knows well is only carried home
        if (dragonrealms.bond.Bonds.of(level.getServer()).soul(hurt.id) != null || p.folk.size() < 2 || dice.nextInt(3) > 0) {
            hurt.health = 4;
            if (!p.sent) p.stage(Party.Stage.BACK, level.getGameTime());
            return;
        }
        p.folk.remove(hurt);
        p.count(Party.Tally.LOST, 1);
        Parties all = Parties.of(level);
        all.dead(level, hurt);
        all.sort();
    }

    /** Two of them come across each other where nobody sees it. */
    static void cross(ServerLevel level, Party a, Party b) {
        boolean foes = a.outlaw != b.outlaw || a.home != null && b.home != null && Accords.of(level).state(a.home, b.home) == Accords.State.WAR;
        RandomSource dice = level.getRandom();
        if (!foes) {
            // news and goods change hands
            earn(level, a.first(), Craft.TRADE, 4);
            earn(level, b.first(), Craft.TRADE, 4);
            return;
        }
        Sagas sagas = Sagas.of(level.getServer());
        float x = 0, y = 0;
        for (Soul s : a.folk) x += sagas.of(s.id, s.guise).level() + 3;
        for (Soul s : b.folk) y += sagas.of(s.id, s.guise).level() + 3;
        Party loser = dice.nextFloat() * (x + y) < x ? b : a, winner = loser == a ? b : a;
        for (Soul s : loser.folk) s.health = s.health < 0 ? 12 : Math.max(3, s.health - 12);
        for (Soul s : winner.folk) earn(level, s, Craft.BLADE, 8);
        for (Soul s : loser.folk) for (int i = 0; i < s.pack.getContainerSize(); i++) if (dice.nextInt(3) == 0) winner.load(s.pack.removeItemNoUpdate(i));
        if (!loser.sent) loser.stage(Party.Stage.BACK, level.getGameTime());
    }
}
