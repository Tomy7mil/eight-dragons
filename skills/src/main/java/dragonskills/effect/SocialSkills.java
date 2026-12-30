package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import dragonskills.mixin.MerchantMenuAccessor;
import dragonskills.mixin.MerchantOfferAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.TradeWithVillagerEvent;

import java.util.function.BiPredicate;

/** People: prices, trust, and not being alone. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class SocialSkills {
    private static final double NEAR = 12, CROWN = 16;
    private static final int MOST = 4;
    /** Set by who knows of companions that are no pets: whether that one walks with the player. */
    public static BiPredicate<ServerPlayer, LivingEntity> companion = (_, _) -> false;

    private SocialSkills() {
    }

    // ---- prices, also asked by the shops of other mods

    /** What the player pays for something. */
    public static int price(Player player, int price) {
        float less = Skill.HAGGLER.percent(player);
        return less <= 0 ? price : Math.max(1, Math.round(price * (1 - less)));
    }

    /** What the player is paid for something: parts of a coin are a matter of luck. */
    public static int pay(Player player, int price) {
        return price + luck(player, price * Skill.GOOD_SELLER.percent(player));
    }

    private static int luck(Player player, float more) {
        int whole = Mth.floor(more);
        return whole + (player.getRandom().nextFloat() < more - whole ? 1 : 0);
    }

    @SubscribeEvent
    public static void onOpen(PlayerContainerEvent.Open event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getContainer() instanceof MerchantMenu menu) || !Skill.HAGGLER.has(player)) return;
        // villagers forget the prices of the last one when the window closes; those who wander do not, and nobody else changes theirs
        boolean villager = ((MerchantMenuAccessor) menu).dragonskills$trader() instanceof Villager;
        for (MerchantOffer offer : menu.getOffers()) {
            int cost = offer.getBaseCostA().getCount(), less = price(player, cost) - cost;
            if (!villager) offer.setSpecialPriceDiff(less);
            else if (less < 0) offer.addToSpecialPriceDiff(less);
        }
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MerchantOffer offer = event.getMerchantOffer();
        ItemStack got = offer.getResult();
        int paid = offer.getCostA().is(Items.EMERALD) ? offer.getCostA().getCount() : got.is(Items.EMERALD) ? got.getCount() * 2 : 2;
        Progress.gain(player, "trade", Math.min(12, 2 + paid * 0.35F));
        CharismaWay.dealt(player);
        if (!got.is(Items.EMERALD)) {
            // the offer has counted this one already
            if (offer.getCostA().is(Items.EMERALD) && CharismaWay.bought(player, got, offer.getCostA().getCount())) ((MerchantOfferAccessor) offer).dragonskills$setUses(offer.getUses() - 1);
            return;
        }
        int more = luck(player, got.getCount() * Skill.GOOD_SELLER.percent(player));
        if (more > 0) player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, more), Prediction.SERVER_ONLY);
    }

    // ---- company

    /** Whether somebody is on the side of the player: another player, a creature or a companion. */
    public static boolean ally(ServerPlayer player, LivingEntity e) {
        return e != player && e.isAlive() && !e.isSpectator() && (e instanceof Player || Combat.owner(e) == player || companion.test(player, e));
    }

    private static void count(ServerPlayer player, Memory memory) {
        long now = player.level().getGameTime();
        if (Math.abs(now - memory.countedAt) < 20) return;
        memory.countedAt = now;
        memory.allies = memory.pets = 0;
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16), e -> ally(player, e))) {
            if (e.distanceToSqr(player) <= NEAR * NEAR) memory.allies++;
            if (!(e instanceof Player)) memory.pets++;
        }
        memory.allies = Math.min(MOST, memory.allies);
        memory.pets = Math.min(MOST, memory.pets);
    }

    static float given(ServerPlayer player) {
        float factor = 1;
        if (Skill.GOOD_COMPANY.has(player) || Skill.PACK_LEADER.has(player)) {
            Memory memory = Memory.of(player);
            count(player, memory);
            factor *= 1 + memory.allies * Skill.GOOD_COMPANY.percent(player) + memory.pets * Skill.PACK_LEADER.percent(player);
        }
        return factor * (1 + crown(player));
    }

    static float taken(ServerPlayer player) {
        if (!Skill.GOOD_COMPANY.has(player)) return 1;
        Memory memory = Memory.of(player);
        count(player, memory);
        return 1 - memory.allies * Skill.GOOD_COMPANY.percent(player);
    }

    /** What the king without a crown gives to those around, the king included; the best of them if there are several. */
    public static float crown(LivingEntity who) {
        float best = 0;
        for (Player king : who.level().players())
            if (king instanceof ServerPlayer player && Skill.CROWNLESS.has(player) && (player == who || player.distanceToSqr(who) <= CROWN * CROWN && ally(player, who))) best = Math.max(best, Skill.CROWNLESS.percent(player));
        return best;
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        float crown = crown(event.getEntity());
        if (event.getEntity() instanceof ServerPlayer player && Skill.FULL_HEART.has(player) && player.getFoodData().getFoodLevel() >= 18) crown += Skill.FULL_HEART.percent(player) * 2;
        if (crown > 0) event.setAmount(event.getAmount() * (1 + crown));
    }

    static void inspire(ServerPlayer player) {
        if (!Skill.INSPIRE.has(player)) return;
        MobEffectInstance strength = new MobEffectInstance(MobEffects.STRENGTH, Math.round(20 * Skill.INSPIRE.value(player)), 0, false, false, true);
        player.addEffect(new MobEffectInstance(strength));
        for (LivingEntity e : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(NEAR), e -> ally(player, e))) e.addEffect(new MobEffectInstance(strength));
    }
}
