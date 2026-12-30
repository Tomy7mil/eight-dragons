package dragonheroes;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/** Being born, growing with runes, and the attributes that come of it. Server side. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Growth {
    private Growth() {
    }

    public static void set(ServerPlayer player, Hero hero) {
        player.setData(Content.HERO, hero);
        apply(player);
    }

    /** The first time, or with the mirror: attributes bought before are given back in runes. */
    public static void choose(ServerPlayer player, Look look, Vocation vocation) {
        Hero before = Hero.of(player);
        if (before.born() && !player.getData(Content.REBIRTH)) return;
        become(player, look, vocation);
    }

    /** Without asking whether it may be. */
    static void become(ServerPlayer player, Look look, Vocation vocation) {
        Hero before = Hero.of(player);
        int back = 0;
        for (int level = Stat.level(before) - 1; level > 0; level--) back += Stat.price(level);
        player.setData(Content.REBIRTH, false);
        if (ModList.get().isLoaded("dragon_skills")) SkillLink.change(player, before.born() ? Vocation.byId(before.vocation()) : null, vocation);
        set(player, new Hero(true, look, vocation.id(), List.of(), before.runes() + back, before.title()));
        player.setHealth(player.getMaxHealth());
        if (!player.getData(Content.KIT)) {
            player.setData(Content.KIT, true);
            for (String thing : vocation.kit) player.getInventory().placeItemBackInInventory(thing(thing), net.minecraft.util.Prediction.SERVER_ONLY);
        }
        Fx.birth(player, look);
        player.level().getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message." + DragonHeroes.ID + (before.born() ? ".reborn" : ".born"), player.getDisplayName(),
                look.race().title().withColor(look.race().color), vocation.title().withColor(vocation.color)), false);
    }

    /** Who goes on for somebody that has died: another blood and trade, with what is left to them. The skills stay as they are. */
    public static void inherit(ServerPlayer player, Look look, Vocation vocation, List<Integer> stats, int runes) {
        Hero before = Hero.of(player);
        if (ModList.get().isLoaded("dragon_skills")) SkillLink.change(player, before.born() ? Vocation.byId(before.vocation()) : null, vocation);
        set(player, new Hero(true, look, vocation.id(), List.copyOf(stats), Math.max(0, runes), ""));
        player.setHealth(player.getMaxHealth());
    }

    /** Shape and colours can be changed whenever one likes, the lineage cannot. */
    public static void restyle(ServerPlayer player, Look look) {
        Hero hero = Hero.of(player);
        if (hero.born() && hero.look().race() == look.race()) set(player, hero.withLook(look.with(hero.look().mix())));
    }

    /** @param thing like the ones in {@link Vocation#kit}: "id|other id*how many". The first that exists counts; each may have a number of its own, or else that of the last one */
    public static ItemStack thing(String thing) {
        String[] all = thing.split("\\|");
        int star = all[all.length - 1].indexOf('*'), last = star < 0 ? 1 : Integer.parseInt(all[all.length - 1].substring(star + 1));
        for (String one : all) {
            star = one.indexOf('*');
            var item = BuiltInRegistries.ITEM.get(Identifier.parse(star < 0 ? one : one.substring(0, star)));
            if (item.isPresent()) return new ItemStack(item.get().value(), star < 0 ? last : Integer.parseInt(one.substring(star + 1)));
        }
        return ItemStack.EMPTY;
    }

    /** @param more points for every stat, paid all at once or not at all */
    public static void buy(ServerPlayer player, List<Integer> more) {
        Hero hero = Hero.of(player);
        if (!hero.born() || player.isSpectator()) return;
        int level = Stat.level(hero), cost = 0;
        Hero next = hero;
        for (Stat stat : Stat.values()) {
            int n = stat.ordinal() < more.size() ? more.get(stat.ordinal()) : 0;
            if (n < 0 || stat.of(hero) + n > Stat.MOST) return;
            for (int i = 0; i < n; i++) cost += Stat.price(level++);
            next = next.with(stat.ordinal(), hero.bought(stat.ordinal()) + n);
        }
        if (cost == 0 || cost < 0 || cost > hero.runes() && !player.isCreative()) return;
        set(player, next.withRunes(player.isCreative() ? hero.runes() : hero.runes() - cost));
        player.heal(player.getMaxHealth() * 0.25F);
        player.level().playSound(null, player, Chimes.ATTRIBUTE, SoundSource.PLAYERS, 1, 1);
        Fx.level(player);
    }

    /** Gives and takes. Health is kept with the player, or it would be lost on every login. */
    private static void apply(ServerPlayer player) {
        Hero hero = Hero.of(player);
        Race race = Traits.race(player);
        Vocation vocation = Traits.vocation(player);
        for (Race r : Race.values()) give(player, "race/" + r.id(), Traits.of(r), r == race ? 1 : 0);
        for (Vocation v : Vocation.values()) give(player, "vocation/" + v.id(), v.boosts, v == vocation ? 1 : 0);
        for (Stat stat : Stat.values()) give(player, "stat/" + stat.id(), stat.boosts, stat.worth(hero));
        for (Title title : Title.values()) if (!title.boosts.isEmpty()) give(player, "title/" + title.id(), title.boosts, hero.born() && title.id().equals(hero.title()) ? 1 : 0);
        Talents.apply(player);
        Blood.hours(player, race);
    }

    static void give(ServerPlayer player, String source, List<Boost> boosts, double times) {
        for (Boost boost : boosts) boost.holder().ifPresent(a -> modify(player, a, DragonHeroes.id(source), times * boost.amount(), boost.operation()));
    }

    private static void modify(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        AttributeModifier old = instance.getModifier(id);
        if (amount == 0) {
            if (old == null) return;
            instance.removeModifier(id);
        } else if (old == null || old.amount() != amount) {
            AttributeModifier modifier = new AttributeModifier(id, amount, operation);
            if (attribute.is(Attributes.MAX_HEALTH)) instance.addOrReplacePermanentModifier(modifier);
            else instance.addOrUpdateTransientModifier(modifier);
        } else return;
        if (attribute.is(Attributes.MAX_HEALTH) && player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 10 == 0) apply(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // so that whoever comes in knows it for sure, also when nothing has been chosen yet
        player.setData(Content.HERO, Hero.of(player));
        apply(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        apply(player);
        if (!event.isEndConquered()) player.setHealth(player.getMaxHealth());
    }
}
