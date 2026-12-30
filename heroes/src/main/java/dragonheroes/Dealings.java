package dragonheroes;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/**
 * What other mods tell and ask about dealing with people, sleeping and working: one place for the skills of Path of the Dragon, that may be missing, for rest and for quests.
 * Everything here may be called at any time on the server.
 */
public final class Dealings {
    static final boolean PATH = ModList.get().isLoaded("dragon_skills");

    private Dealings() {
    }

    /** Somebody did something that teaches: see dragonskills.Lesson for the names. */
    public static void teach(ServerPlayer player, String kind, float amount) {
        if (PATH) SkillLink.taught(player, kind, amount);
    }

    /** Points of the Path for nothing. */
    public static void reward(ServerPlayer player, int points) {
        if (PATH) SkillLink.reward(player, points);
    }

    /** The level of the Path. */
    public static int path(Player player) {
        return PATH ? SkillLink.level(player) : 0;
    }

    /** The rank of a skill, 0 without the mod or the skill. */
    public static int rank(Player player, String skill) {
        return PATH ? SkillLink.rank(player, skill) : 0;
    }

    /** The number of a skill out of a hundred, 0 without it. */
    public static float percent(Player player, String skill) {
        return PATH ? SkillLink.percent(player, skill) : 0;
    }

    /** Ranks that this player has learnt, without the one that the vocation gave. */
    public static int learnt(Player player) {
        return PATH ? SkillLink.learnt(player) : 0;
    }

    /** A scroll with some simple spell, or nothing without magic. */
    public static net.minecraft.world.item.ItemStack scroll(ServerPlayer player) {
        return net.neoforged.fml.ModList.get().isLoaded("dragon_grimoires") ? GrimoireLink.scroll(player) : net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** Whether this player holds a weapon in each hand. */
    public static boolean dual(Player player) {
        return net.neoforged.fml.ModList.get().isLoaded("dragon_motion") && MotionLink.dual(player);
    }

    /** Whether this is a weapon that flies because somebody threw it. */
    public static boolean thrown(net.minecraft.world.entity.Entity shot) {
        return net.neoforged.fml.ModList.get().isLoaded("spartan_weaponry_unofficial") && ArmouryLink.thrown(shot);
    }

    // ---- shops

    /** What this player pays for something, in emeralds. */
    public static int price(Player player, int price) {
        return Math.max(1, Math.round(price * (1 - percent(player, "haggler"))));
    }

    /** What this player is paid for something. */
    public static int pay(Player player, int price) {
        return Math.round(price * (1 + percent(player, "good_seller")));
    }

    /** Something was bought or sold in a shop. */
    public static void dealt(ServerPlayer player, int emeralds) {
        teach(player, "trade", Math.min(12, 2 + emeralds * 0.35F));
        if (PATH) SkillLink.dealt(player);
        if (!PATH) Gestas.did(player, "trade", 1);
    }

    /** Something was bought and handed over: some get a gift with it, or their money back. @return whether it does not count for what is left on the shelf */
    public static boolean bought(ServerPlayer player, net.minecraft.world.item.ItemStack what, int emeralds) {
        return PATH && SkillLink.bought(player, what, emeralds);
    }

    // ---- people

    /** What a crime costs in the eyes of a realm. */
    public static int shame(Player player, int shame) {
        return Math.round(shame * (1 - percent(player, "angel_face")));
    }

    /** What somebody comes to like a player more. */
    public static int liking(Player player, int more) {
        if (more <= 0) return more;
        float now = more * (1 + percent(player, "good_friend"));
        int whole = (int) now;
        return whole + (player.getRandom().nextFloat() < now - whole ? 1 : 0);
    }

    /** Trust that is won or lost. */
    public static int regard(Player player, int more) {
        if (more == 0) return 0;
        float times = percent(player, "silver_tongue");
        float now = more > 0 ? more * (1 + times) : more * (1 - times * 0.53F);
        int whole = (int) now;
        return whole + (player.getRandom().nextFloat() < Math.abs(now - whole) ? more > 0 ? 1 : -1 : 0);
    }

    /** What the law asks this player for. */
    public static int fine(Player player, int emeralds) {
        return Math.max(1, Math.round(emeralds * (1 - percent(player, "good_name"))));
    }

    /** How likely it is that a hand in a pocket is felt. */
    public static float risk(Player player, float risk) {
        return risk * (1 - percent(player, "light_fingers"));
    }

    /** Something came out of a pocket. @param worth in emeralds */
    public static void stole(ServerPlayer player, float worth) {
        teach(player, "steal", Math.min(10, 3 + worth * 0.4F));
        if (!PATH) Gestas.did(player, "steal", 1);
    }

    /** Errands and quests pay more to some. */
    public static float wages(Player player) {
        return 1 + percent(player, "errand_runner");
    }

    /** An errand was paid. @param tier from 0 to 3 */
    public static void errand(ServerPlayer player, int tier) {
        teach(player, "errand", 25 + 18 * tier);
        if (!PATH) Gestas.did(player, "errand", 1);
    }

    /** A bed was paid for in an inn: the rest that follows is better. */
    public static void inn(ServerPlayer player) {
        Rest.inn(player);
    }
}
