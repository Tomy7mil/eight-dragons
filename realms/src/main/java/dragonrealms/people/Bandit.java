package dragonrealms.people;

import dragonheroes.Race;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;
import dragonrealms.saga.Arm;
import dragonrealms.saga.Outfit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Those who live from others at the edge of the law: people like the rest, in dark clothes, whom every guard goes for. Never saved. */
public final class Bandit {
    /** whatever one gets without asking where it comes from */
    private static final Arm[] ARMS = {Arm.SABER, Arm.AXE, Arm.MACE, Arm.DAGGER, Arm.SPEAR, Arm.SWORD, Arm.BATTLEAXE, Arm.HAMMER, Arm.KATANA};

    private Bandit() {
    }

    /** One more of them, out of sight of the players if there is such a place. @param town where, or null on the open road */
    @Nullable
    static Citizen come(ServerLevel level, @Nullable Town town, Vec3 near, int least, int most) {
        BlockPos best = Roads.place(level, near, least, most);
        return best == null ? null : at(level, best);
    }

    @Nullable
    static Citizen at(ServerLevel level, BlockPos best) {
        var dice = level.getRandom();
        Citizen one = People.CITIZEN.get().create(level, EntitySpawnReason.EVENT);
        if (one == null) return null;
        Race race = dice.nextInt(3) == 0 ? Race.values()[dice.nextInt(Race.values().length)] : Race.HUMAN;
        one.setPos(best.getX() + 0.5, best.getY(), best.getZ() + 0.5);
        one.become(Guise.born(Job.HUNTER, race, Faith.OLD, Kind.TOWN, 5, dice.nextLong() | 1));
        one.bandit();
        one.home = best;
        one.guest = true;
        one.leaves = level.getGameTime() + 6000;
        level.addFreshEntity(one);
        return one;
    }

    /** What makes a hunter in a hood dangerous. */
    static void arm(Citizen one) {
        int d = one.guise().dice(31) % 4, level = one.saga().level();
        one.getAttribute(Attributes.MAX_HEALTH).setBaseValue(27 + d * 4 + level * 0.8);
        one.getAttribute(Attributes.ARMOR).setBaseValue(5);
        one.setHealth(one.getMaxHealth());
        ItemStack arm = Outfit.common(ARMS[one.guise().dice(32) % ARMS.length]);
        if (one.getMainHandItem().isEmpty()) one.hold(EquipmentSlot.MAINHAND, d == 0 ? one.guise().dice(35) % 2 == 0 ? new ItemStack(Items.CROSSBOW) : new ItemStack(Items.BOW) : arm.isEmpty() ? new ItemStack(Items.IRON_AXE) : arm);
        one.fight.stand();
        one.hold(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
    }
}
