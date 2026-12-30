package dragonheroes;

import dragonskills.Progress;
import dragonskills.Skill;
import dragonskills.SkillData;
import dragonskills.XpEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import org.jspecify.annotations.Nullable;

/** The only class that touches Path of the Dragon; not loaded without it. */
public final class SkillLink {
    /** runes for what is learnt without killing */
    private static final float RUNES = 0.35F;

    private SkillLink() {
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(SkillLink::onXp);
        dragonskills.effect.SocialSkills.companion = (player, e) -> Allies.companion.test(player, e);
        if (net.neoforged.fml.ModList.get().isLoaded("dragon_relics")) {
            GearLink.levels();
            dragonskills.effect.SmithSkills.temper = (player, stack) -> GearLink.temper(player, stack, 1 + rank(player, "fine_work"));
            // one of every five pieces of a smith by trade
            dragonskills.effect.SmithSkills.made = (player, stack) -> {
                if (Traits.vocation(player) == Vocation.SMITH && player.getRandom().nextFloat() < 0.2F) GearLink.temper(player, stack, Crafts.rank(Hero.of(player)) - 1);
            };
        }
    }

    static void taught(ServerPlayer player, String kind, float amount) {
        Progress.teach(player, kind, amount);
    }

    static void dealt(ServerPlayer player) {
        dragonskills.effect.CharismaWay.dealt(player);
    }

    static boolean bought(ServerPlayer player, net.minecraft.world.item.ItemStack what, int emeralds) {
        return dragonskills.effect.CharismaWay.bought(player, what, emeralds);
    }

    static void reward(ServerPlayer player, int points) {
        Progress.set(player, Progress.data(player).reward(points));
    }

    static int rank(Player player, String id) {
        Skill skill = Skill.byId(id);
        return skill == null ? 0 : skill.rank(player);
    }

    static float percent(Player player, String id) {
        Skill skill = Skill.byId(id);
        return skill == null ? 0 : skill.percent(player);
    }

    static int learnt(Player player) {
        int all = Progress.data(player).ranks().values().stream().mapToInt(Integer::intValue).sum();
        Vocation vocation = Vocation.byId(Hero.of(player).vocation());
        return vocation == null || vocation.skill == null ? all : all - 1;
    }

    /** The first skill of a trade is known for free: a rank and the point it costs. Leaving the trade takes both away. */
    static void change(ServerPlayer player, @Nullable Vocation from, Vocation to) {
        SkillData data = Progress.data(player);
        Skill old = from == null || from.skill == null ? null : Skill.byId(from.skill), now = to.skill == null ? null : Skill.byId(to.skill);
        if (old == now) return;
        if (old != null) data = (data.rank(old) > 0 ? data.with(old, data.rank(old) - 1) : data).reward(-old.cost);
        if (now != null) data = (data.rank(now) == 0 ? data.with(now, 1) : data).reward(now.cost);
        Progress.set(player, data);
    }

    private static void onXp(XpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Race race = Traits.race(player);
        Vocation vocation = Traits.vocation(player);
        String kind = event.kind();
        boolean kill = kind == null || kind.startsWith("kill");
        float more = 1;
        if (race == Race.HUMAN) more += Blood.HUMAN_LEARNS;
        if (vocation != null && vocation.trade.contains(kill ? "kill" : kind)) more += Vocation.TRADE;
        more += Talents.learns(player) + Rest.learns(player);
        event.setAmount(event.amount() * more);
        if (!kill) Gestas.did(player, kind, event.count());
        if (!kill) Runes.gain(player, event.amount() * RUNES);
    }

    public static int level(Player player) {
        return Progress.data(player).level();
    }

    public static int points(Player player) {
        return Progress.data(player).points();
    }
}
