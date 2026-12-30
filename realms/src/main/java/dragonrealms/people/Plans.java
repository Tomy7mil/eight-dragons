package dragonrealms.people;

import dragonrealms.accord.Links;
import dragonrealms.realm.Job;
import dragonrealms.roam.Purpose;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** "Tomorrow we go hunting": what some friends have agreed on, and the morning on which they really go. */
final class Plans {
    private record Plan(Purpose purpose, long day, List<Long> souls) {
    }

    private final Town town;
    private final List<Plan> all = new ArrayList<>();
    /** the clock of the last plan that was made: one a day is enough */
    private long last = -9;

    Plans(Town town) {
        this.town = town;
    }

    private static long day(ServerLevel level) {
        return Math.floorDiv(level.getDefaultClockTime(), 24000L);
    }

    private static boolean goes(Citizen c) {
        return c.fair() && !c.guest && c.spot != null && !c.job().fights && c.job() != Job.PRIEST && c.job() != Job.LORD && c.job() != Job.COOK && !c.mind.is(Trait.SHY);
    }

    /** Two friends are talking; perhaps something comes out of it. */
    void make(ServerLevel level, Citizen a, Citizen b) {
        if (!goes(a) || !goes(b) || !Kin.friends(a, b) || this.last >= day(level) - 1 || !this.all.isEmpty() || level.getRandom().nextInt(3) == 0) return;
        this.set(level, a, b);
    }

    /** @return what it is */
    Purpose set(ServerLevel level, Citizen a, Citizen b) {
        this.last = day(level);
        Purpose purpose = purpose(a, b);
        List<Long> souls = new ArrayList<>(List.of(a.soul(), b.soul()));
        Citizen third = this.town.nearest(a, 60, c -> c != b && goes(c) && Kin.friends(a, c));
        if (third != null) souls.add(third.soul());
        this.all.clear();
        this.all.add(new Plan(purpose, this.last + 1, souls));
        Said.tell(a, Said.pick("plan.dragon_realms." + purpose.name().toLowerCase(java.util.Locale.ROOT), a.getRandom()));
        return purpose;
    }

    private static Purpose purpose(Citizen a, Citizen b) {
        for (Citizen c : new Citizen[]{a, b}) switch (c.job()) {
            case HUNTER -> {
                return Purpose.HUNT;
            }
            case MINER -> {
                return Purpose.MINE;
            }
            default -> {
            }
        }
        if (a.mind.is(Trait.CURIOUS) || b.mind.is(Trait.CURIOUS)) return Purpose.EXPLORE;
        return a.guise().dice(86) % 2 == 0 ? Purpose.WOOD : Purpose.GATHER;
    }

    @Override
    public String toString() {
        return this.all.toString();
    }

    /** In the morning those who had agreed on it leave together. */
    void tick(ServerLevel level) {
        if (this.all.isEmpty()) return;
        Plan plan = this.all.getFirst();
        long today = day(level);
        int hour = Routine.hour(level);
        if (today > plan.day || today == plan.day && hour > 5000) this.all.clear();
        else if (today == plan.day && hour > 600) this.go(level, plan);
    }

    void go(ServerLevel level) {
        if (!this.all.isEmpty()) this.go(level, this.all.getFirst());
    }

    private void go(ServerLevel level, Plan plan) {
        this.all.clear();
        List<Citizen> band = new ArrayList<>();
        for (long soul : plan.souls) if (Dreams.find(this.town, soul) instanceof Citizen c && c.awake() && c.visitor == null && !c.fear.on()) band.add(c);
        if (band.size() < 2 || this.town.wet() || this.town.alerted()) return;
        Said.tell(band.getFirst(), Said.pick("plan.dragon_realms.go", level.getRandom()));
        Component names = Component.literal(band.stream().map(c -> c.guise().name()).reduce((x, y) -> x + ", " + y).orElse(""));
        for (ServerPlayer player : level.players()) if (player.distanceToSqr(band.getFirst()) < 40 * 40) player.sendOverlayMessage(Component.translatable("plan.dragon_realms.leave." + plan.purpose.name().toLowerCase(java.util.Locale.ROOT), names).withColor(0xE9E0CE));
        if (Links.leave.go(level, this.town.realm, plan.purpose, band.stream().map(Citizen::soul).toList())) return;
        // without a road of their own they are away until the evening
        double turn = level.getRandom().nextDouble() * Math.PI * 2, far = this.town.realm.kind().radius + 50;
        BlockPos centre = this.town.realm.centre();
        Vec3 out = new Vec3(centre.getX() + Math.cos(turn) * far, centre.getY(), centre.getZ() + Math.sin(turn) * far);
        for (Citizen c : band) {
            Fates.change(level, c.soul()).away = level.getGameTime() + 8000;
            c.guest = true;
            c.leaves = level.getGameTime() + 2400;
            c.mind.meet(Mind.Need.COMPANY);
            c.mind.meet(Mind.Need.FUN);
            c.routine.travel(out);
        }
    }
}
