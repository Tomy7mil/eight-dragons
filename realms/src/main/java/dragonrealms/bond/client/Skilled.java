package dragonrealms.bond.client;

import dragonheroes.Growth;
import dragonrealms.bond.Repertoire;
import dragonrealms.saga.Gift;
import dragonrealms.saga.Knack;
import dragonrealms.saga.SagaNet;
import dragonrealms.saga.client.SagaScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** How the things that people of the band can do are called and drawn, wherever they are shown: in their window, in their row at the left, and over their heads when they use one. */
public final class Skilled {
    private static final boolean RELICS = ModList.get().isLoaded("dragon_relics");
    private static final Map<Gift, String> GIFTS = new EnumMap<>(Map.of(Gift.SLAM, "mace", Gift.BANNER, "white_banner", Gift.MARK, "spyglass", Gift.SURGE, "amethyst_shard", Gift.PRAYER, "ghast_tear", Gift.EMBER, "blaze_powder", Gift.ROCKFALL, "pointed_dripstone", Gift.FEAST, "cake",
            Gift.WOLVES, "bone", Gift.SHADOWS, "ender_pearl"));
    private static final Map<String, ItemStack> ICONS = new HashMap<>();
    /** what somebody has just done, by number of the body, and until when it is said */
    private static final Map<Integer, Flash> NOW = new HashMap<>();
    private static final int SAID = 34;

    private record Flash(String id, long until) {
    }

    private Skilled() {
    }

    static {
        GIFTS.put(Gift.WIND, "feather");
    }

    // ---- names

    private static String rest(String id) {
        return id.substring(id.indexOf(':') + 1);
    }

    public static Component title(String id) {
        if (id.startsWith("knack:") && Knack.byId(rest(id)) instanceof Knack k) return k.title();
        if (id.startsWith("gift:") && Gift.byId(rest(id)) instanceof Gift g) return g.title();
        if (id.startsWith("relic:")) return RELICS ? Relics.title(rest(id)) : Component.literal(rest(id));
        if (id.startsWith("perk:")) return Component.translatable("bond.dragon_realms.perk." + rest(id) + ".name");
        return BondClient.text("skill." + rest(id));
    }

    static Component what(SagaNet.Skill skill) {
        String id = skill.id();
        int rank = Math.max(1, skill.rank());
        if (id.startsWith("knack:") && Knack.byId(rest(id)) instanceof Knack k) return k.describe(rank);
        if (id.startsWith("gift:") && Gift.byId(rest(id)) instanceof Gift g) return g.describe(rank);
        if (id.startsWith("relic:")) return RELICS ? Relics.what(rest(id), rank) : Component.empty();
        if (id.startsWith("perk:")) return BondClient.text("perk." + rest(id) + ".what");
        return BondClient.text("skill." + rest(id) + ".what");
    }

    static ItemStack icon(String id) {
        return ICONS.computeIfAbsent(id, _ -> {
            if (id.startsWith("knack:") && Knack.byId(rest(id)) instanceof Knack k) return SagaScreen.icon(k);
            if (id.startsWith("gift:") && Gift.byId(rest(id)) instanceof Gift g) return Growth.thing(GIFTS.getOrDefault(g, "stick"));
            if (id.startsWith("relic:")) return Growth.thing("dragon_relics:" + rest(id) + "|amethyst_shard");
            return Growth.thing(id.startsWith("perk") ? "nether_star" : id.equals(Repertoire.LEAP) ? "rabbit_foot" : "leather_boots");
        });
    }

    // ---- what they have just done

    static void used(SagaNet.Used used) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (NOW.size() > 32) NOW.values().removeIf(f -> f.until < mc.level.getGameTime());
        NOW.put(used.who(), new Flash(used.what(), mc.level.getGameTime() + SAID));
    }

    /** What is to be said of somebody right now, or null. */
    @Nullable
    public static Component now(int who) {
        Flash flash = NOW.isEmpty() ? null : NOW.get(who);
        var level = Minecraft.getInstance().level;
        if (flash == null || level == null) return null;
        long left = flash.until - level.getGameTime();
        if (left <= 0 || left > SAID) {
            NOW.remove(who);
            return null;
        }
        return title(flash.id);
    }

    static void clear() {
        NOW.clear();
    }

    /** Only loaded with that mod. */
    private static final class Relics {
        static Component title(String id) {
            var relic = dragonrelics.Relic.get(id);
            return relic == null ? Component.literal(id) : relic.ability();
        }

        static Component what(String id, int level) {
            var relic = dragonrelics.Relic.get(id);
            if (relic == null) return Component.empty();
            // the relic speaks to whoever wears it, and here that is somebody else: the same figures in other words
            Component own = relic.description(level);
            String key = "gift.dragon_realms.relic." + id;
            return net.minecraft.locale.Language.getInstance().has(key) && own.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? Component.translatable(key, t.getArgs()) : own;
        }
    }
}
