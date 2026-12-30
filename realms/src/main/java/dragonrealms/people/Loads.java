package dragonrealms.people;

import dragonrealms.realm.Job;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What one makes the other one needs: the miner brings iron to the smith, the farmer grain to the tavern, the cook something hot to the guard at the gate, and somebody their
 * dinner to the one with whom they live. First they get it ready at their place, then they carry it through the streets on both arms, and hand it over.
 */
final class Loads {
    /**
     * @param who  who brings it, and to whom
     * @param what the name of it in the texts
     * @param load what is seen of it on the arms
     */
    private record Load(Job who, Job to, String what, Item load) {
    }

    private static final List<Load> ALL = List.of(
            new Load(Job.FARMER, Job.COOK, "grain", Items.HAY_BLOCK), new Load(Job.FARMER, Job.TAMER, "hay", Items.HAY_BLOCK), new Load(Job.FARMER, Job.MERCHANT, "greens", Items.BARREL),
            new Load(Job.MINER, Job.SMITH, "iron", Items.RAW_IRON_BLOCK), new Load(Job.MINER, Job.MERCHANT, "stone", Items.COBBLESTONE), new Load(Job.MINER, Job.MAGE, "crystals", Items.AMETHYST_BLOCK),
            new Load(Job.SMITH, Job.GUARD, "arrows", Items.BARREL), new Load(Job.SMITH, Job.FARMER, "tools", Items.CRAFTING_TABLE), new Load(Job.SMITH, Job.MINER, "picks", Items.CRAFTING_TABLE),
            new Load(Job.HUNTER, Job.COOK, "game", Items.BARREL), new Load(Job.HUNTER, Job.MERCHANT, "hides", Items.WOOL.brown()),
            new Load(Job.COOK, Job.GUARD, "stew", Items.BARREL), new Load(Job.COOK, Job.BEGGAR, "bread", Items.BARREL),
            new Load(Job.MERCHANT, Job.COOK, "spices", Items.BARREL), new Load(Job.MERCHANT, Job.MAGE, "paper", Items.CHISELED_BOOKSHELF), new Load(Job.MERCHANT, Job.LORD, "order", Items.CHEST),
            new Load(Job.TAMER, Job.COOK, "eggs", Items.BARREL), new Load(Job.TAMER, Job.MERCHANT, "wool", Items.WOOL.white()),
            new Load(Job.MAGE, Job.PRIEST, "candles", Items.BARREL), new Load(Job.MAGE, Job.GUARD, "potions", Items.BARREL),
            new Load(Job.PRIEST, Job.BEGGAR, "blankets", Items.WOOL.red()));

    private Loads() {
    }

    static boolean brings(Job job) {
        for (Load l : ALL) if (l.who == job) return true;
        return false;
    }

    private static Component thing(String what) {
        return Component.translatable("load.dragon_realms." + what);
    }

    /** Whoever is at their place and has a hand free to take something. */
    private static boolean there(Citizen c) {
        return c.awake() && c.fair() && !c.guest && c.spot != null && c.visitor == null && !c.fear.on() && !c.fight.on() && !c.fight.seeks() && !c.routine.follows() && c.distanceToSqr(Vec3.atBottomCenterOf(c.spot)) < 60 && !c.act().seated();
    }

    /** Something out of their own work for a neighbour who can use it. */
    static Routine.@Nullable Errand work(ServerLevel level, Citizen w) {
        if (w.spot == null) return null;
        List<Load> mine = new ArrayList<>();
        for (Load l : ALL) if (l.who == w.job()) mine.add(l);
        java.util.Collections.shuffle(mine, new java.util.Random(w.getRandom().nextLong()));
        for (Load l : mine) {
            Citizen to = w.town.nearest(w, 90, c -> c.job() == l.to && there(c) && c.distanceToSqr(w) > 64 && !Kin.rivals(w, c));
            if (to != null) return pack(level, w, to, l.what, new ItemStack(l.load));
        }
        return null;
    }

    /** Dinner for the one with whom they live, who cannot leave their work. */
    static Routine.@Nullable Errand dinner(ServerLevel level, Citizen w) {
        long spouse = Minds.spouse(w);
        Citizen to = spouse == 0 ? null : w.town.nearest(w, 110, c -> c.soul() == spouse && there(c) && c.distanceToSqr(w) > 100);
        return to == null ? null : pack(level, w, to, "dinner", new ItemStack(Items.BARREL));
    }

    /** Gets it ready where they are at home or at work, and then goes. */
    private static Routine.Errand pack(ServerLevel level, Citizen w, Citizen to, String what, ItemStack load) {
        w.mind.meet(Mind.Need.HAND);
        BlockPos from = what.equals("dinner") && level.isLoaded(w.home) && w.home.distToCenterSqr(w.position()) < 40 * 40 ? Room.start(level, w.home) : w.spot;
        Routine.Errand e = new Routine.Errand(from == null ? w.spot : from).act(Act.PICK_UP, 50).aim("pack", thing(what), Report.name(to));
        long soul = to.soul();
        e.then = (world, me) -> {
            Citizen one = me.town == null ? null : me.town.nearest(me, 120, c -> c.soul() == soul && there(c));
            return one == null ? null : bring(world, me, one, what, load);
        };
        return e;
    }

    private static Routine.@Nullable Errand bring(ServerLevel level, Citizen w, Citizen to, String what, ItemStack load) {
        BlockPos at = Pastimes.around(level, w, to.position(), 1, 2);
        if (at == null) return null;
        Component where = Component.translatable("load.dragon_realms.to." + to.job().id());
        Routine.Errand e = new Routine.Errand(at).act(Act.TALK, 130);
        e.aim = what.equals("dinner") ? new Report.Aim("load.dinner", Report.name(to)) : to.job() == Job.BEGGAR ? new Report.Aim("load.person", thing(what), Report.name(to)) : new Report.Aim("load.place", thing(what), where);
        e.load = load;
        e.trades = to;
        e.says = "load";
        w.mind.meet(Mind.Need.COMPANY);
        if (to.job() == Job.BEGGAR || what.equals("dinner") || what.equals("stew")) to.mind.meet(Mind.Need.FOOD);
        to.mind.touch(6);
        dragonrealms.accord.Links.earn(w, dragonrealms.saga.Craft.TRADE, 1);
        return e;
    }
}
