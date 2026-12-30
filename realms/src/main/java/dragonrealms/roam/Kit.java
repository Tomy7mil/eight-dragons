package dragonrealms.roam;

import dragonheroes.Race;
import dragonrealms.bond.Soul;
import dragonrealms.people.Guise;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.realm.Realm;
import dragonrealms.saga.Craft;
import dragonrealms.saga.Saga;
import dragonrealms.saga.Sagas;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.jspecify.annotations.Nullable;

/** What people take along, and what becomes of it. */
final class Kit {
    private Kit() {
    }

    /** Arms and clothes for the road, out of what they own. */
    static void outfit(ServerLevel level, Soul soul, @Nullable Realm realm) {
        dragonrealms.saga.Outfit.outfit(level, soul, realm);
    }

    /** Whether it is better than what they have: then they use it from now on, and what they had goes into the bag. */
    static boolean better(Wanderer who, ItemStack found) {
        Soul soul = who.bond();
        if (soul == null || found.getCount() != 1 || !found.isDamageableItem()) return false;
        for (int place : new int[]{Soul.HEAD, Soul.CHEST, Soul.LEGS, Soul.FEET, Soul.WEAPON, Soul.BOW}) {
            if (!dragonrealms.bond.Arms.fits(place, found)) continue;
            ItemStack had = soul.gear.getItem(place);
            if (had.isEmpty() && place == Soul.BOW || dragonrealms.saga.Outfit.worth(found) < dragonrealms.saga.Outfit.worth(had) + 0.5F) return false;
            soul.gear.setItem(place, found);
            if (!had.isEmpty()) who.chores.keep(had);
            who.battle.study();
            who.dress();
            if (who.level() instanceof ServerLevel level) Sagas.of(level.getServer()).equip(soul.id, soul.guise, place, found);
            who.say("roam.dragon_realms.better");
            return true;
        }
        return false;
    }

    /** What a place sends to another one: whatever it has more of than it needs. */
    static void cargo(Soul soul, Realm home) {
        String all = switch (dragonrealms.realm.Livelihood.of(home)) {
            case FARMING -> "wheat*48 carrot*32 honey_bottle*6";
            case HERDING -> "leather*18 white_wool*24 cooked_mutton*12";
            case LUMBER -> "oak_log*48 spruce_log*32 charcoal*20";
            case MINING -> "raw_iron*24 coal*32 iceandfire:raw_silver*12|raw_copper*24";
            case CRAFT -> "iron_ingot*16 glass*24 lantern*8";
            case TRADE -> "emerald*9 paper*24 white_dye*12";
            case HUNTING -> "leather*14 arrow*48 cooked_beef*16";
            case HOLY -> "candle*16 book*4 honey_bottle*6";
            case ARMS -> "iron_ingot*18 arrow*32 shield";
            case ARCANE -> "amethyst_shard*14 glowstone_dust*16 dragon_grimoires:arcane_ink*4|ink_sac*4";
        };
        for (String one : all.split(" ")) soul.pack.addItem(dragonheroes.Growth.thing(one));
    }

    /** Food, torches, and something for the wounds. */
    static void provisions(Soul soul, Purpose purpose) {
        if (soul.pack.countItem(Items.BREAD) < 4) soul.pack.addItem(new ItemStack(soul.guise.dice(41) % 3 == 0 ? Items.COOKED_BEEF : Items.BREAD, 5));
        if (soul.pack.countItem(Items.TORCH) < 8) soul.pack.addItem(new ItemStack(Items.TORCH, 12));
        if (soul.guise.dice(42) % 3 == 0 && soul.pack.countItem(Items.POTION) == 0) soul.pack.addItem(PotionContents.createItemStack(Items.POTION, Potions.HEALING));
    }

    /** Somebody who belongs nowhere. @param level how far they have got in life */
    static Soul stranger(ServerLevel world, RandomSource dice, boolean outlaw, int level, int place) {
        Job[] jobs = outlaw ? new Job[]{Job.HUNTER, Job.BEGGAR, Job.GUARD} : place == 0 ? new Job[]{Job.GUARD, Job.HUNTER, Job.HUNTER, Job.MAGE, Job.TAMER, Job.MINER} : new Job[]{Job.HUNTER, Job.MAGE, Job.PRIEST, Job.GUARD, Job.MINER, Job.TAMER, Job.BEGGAR, Job.COOK, Job.SMITH};
        Race race = dice.nextInt(100) < 45 ? Race.HUMAN : Race.values()[dice.nextInt(Race.values().length)];
        // those of the sea do not get far on foot
        if (race == Race.TRITON) race = Race.ELF;
        int f = dice.nextInt(10);
        long seed = dice.nextLong() | 1;
        Soul soul = new Soul(seed, Guise.born(jobs[dice.nextInt(jobs.length)], race, f < 2 ? Faith.CATHOLIC : f < 4 ? Faith.SATANIC : Faith.OLD, Kind.TOWN, dice.nextLong(), seed));
        Sagas sagas = Sagas.of(world.getServer());
        for (int i = 0; i < 40 && sagas.of(seed, soul.guise).level() < level; i++) sagas.earn(seed, soul.guise, i % 4 == 3 ? Craft.ROAD : sagas.of(seed, soul.guise).calling(), Saga.need(sagas.of(seed, soul.guise).level()));
        return soul;
    }

    /** What they have brought makes them better off. */
    static void home(ServerLevel level, Soul soul, Party party) {
        Sagas sagas = Sagas.of(level.getServer());
        sagas.earn(soul.id, soul.guise, Craft.ROAD, 40);
        for (int i = 0; i < Saga.GEAR; i++) if (!soul.gear.getItem(i).isEmpty()) sagas.equip(soul.id, soul.guise, i, soul.gear.getItem(i));
    }
}
