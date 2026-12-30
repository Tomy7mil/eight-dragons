package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.ChatFormatting;
import net.minecraft.util.Prediction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerDestroyItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/** Gear: making it, keeping it whole, and dragonsteel. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class SmithSkills {
    /** What a legendary smith puts in everything they make. */
    public static final float LEGEND_WEAR = 0.2F, LEGEND_DAMAGE = 0.06F;

    /** Set by who can temper gear: gives a piece its temper, if it can have one. */
    public static java.util.function.BiPredicate<ServerPlayer, ItemStack> temper = (_, _) -> false;
    /** Told of every piece of gear that somebody makes, while it is being taken out. */
    public static java.util.function.BiConsumer<ServerPlayer, ItemStack> made = (_, _) -> {
    };

    private SmithSkills() {
    }

    /** The player near a place who is best at something, or null if nobody can do it. */
    @Nullable
    public static ServerPlayer best(Level level, BlockPos pos, double distance, Skill skill) {
        ServerPlayer best = null;
        for (Player player : level.players())
            if (player instanceof ServerPlayer candidate && candidate.distanceToSqr(Vec3.atCenterOf(pos)) <= distance * distance && skill.rank(candidate) > (best == null ? 0 : skill.rank(best))) best = candidate;
        return best;
    }

    /** Points of durability that some gear loses in the end. */
    public static int wear(ItemStack stack, int amount, LivingEntity user) {
        if (amount <= 0) return amount;
        float kept = user instanceof Player player ? Skill.TEMPER.percent(player) : 0;
        if (user instanceof Player player) kept = 1 - (1 - kept) * (1 - MinerWay.kept(player, stack));
        if (stack.has(DragonSkills.FORGED_BY)) kept = 1 - (1 - kept) * (1 - LEGEND_WEAR);
        if (kept <= 0) return amount;
        RandomSource random = user.getRandom();
        int lost = 0;
        for (int i = 0; i < amount; i++) if (random.nextFloat() >= kept) lost++;
        return lost;
    }

    /** @return what is lost after all, if a smith has not made it anew */
    public static int saved(ItemStack stack, int lost, LivingEntity user) {
        return lost > 0 && user instanceof ServerPlayer player && SmithWay.reborn(player, stack, lost) ? 0 : lost;
    }

    public static void onCrafted(ItemStack stack, Player player) {
        if (!stack.isDamageableItem()) return;
        if (Skill.LEGEND.has(player)) stack.set(DragonSkills.FORGED_BY, player.getName().copy());
        if (player instanceof ServerPlayer smith) {
            made.accept(smith, stack);
            SmithWay.crafted(smith, stack);
        }
        if (player instanceof ServerPlayer smith && Skill.FINE_WORK.roll(smith)) {
            if (smith.getRandom().nextBoolean() && temper.test(smith, stack) || stack.isEnchanted() || !stack.isEnchantable()) return;
            EnchantmentHelper.enchantItem(smith.getRandom(), stack, 6 + 4 * Skill.FINE_WORK.rank(smith), smith.registryAccess(), smith.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE));
            smith.level().playSound(null, smith, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
    }

    /** Something of the metal is always left. */
    @SubscribeEvent
    public static void onBroken(PlayerDestroyItemEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer smith) || !event.getOriginal().has(DataComponents.MAX_DAMAGE) || !Skill.SALVAGE.roll(smith)) return;
        var repair = event.getOriginal().get(DataComponents.REPAIRABLE);
        if (repair == null || repair.items().size() == 0) return;
        smith.getInventory().placeItemBackInInventory(new ItemStack(repair.items().get(0), 1 + smith.getRandom().nextInt(2)), Prediction.SERVER_ONLY);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAnvil(AnvilUpdateEvent event) {
        float less = Skill.FRIENDLY_ANVIL.percent(event.getPlayer());
        if (less > 0 && !event.getOutput().isEmpty()) event.setXpCost(Math.max(1, Math.round(event.getXpCost() * (1 - less))));
    }

    /** What is worn and held mends itself slowly out of combat. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 400 != 0 || !Skill.UPKEEP.has(player) || player.level().getGameTime() - Memory.of(player).foughtAt < 200) return;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isDamaged()) stack.setDamageValue(Math.max(0, stack.getDamageValue() - Math.round(Skill.UPKEEP.value(player))));
        }
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Component smith = event.getItemStack().get(DragonSkills.FORGED_BY);
        if (smith != null) event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable("tooltip." + DragonSkills.ID + ".forged_by", smith).withStyle(ChatFormatting.GOLD));
    }

    // ---- out of the furnace and off the bench

    @SubscribeEvent
    public static void onSmelted(PlayerEvent.ItemSmeltedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getSmelting();
        boolean food = stack.has(DataComponents.FOOD), ingot = stack.is(Tags.Items.INGOTS);
        int amount = event.getAmountRemoved();
        Progress.gain(player, food ? "cook" : "smelt", amount * (food || ingot ? 1.2F : 0.3F), amount);
        if (ingot) SmithWay.smelted(player, amount);
        Skill skill = food ? Skill.EXTRA_PORTION : Skill.DOUBLE_POUR;
        if (!food && !ingot || !skill.has(player)) return;
        int extra = 0;
        for (int i = 0; i < amount; i++) if (skill.roll(player)) extra++;
        if (extra > 0) player.getInventory().placeItemBackInInventory(stack.copyWithCount(extra), Prediction.SERVER_ONLY);
    }

    @SubscribeEvent
    public static void onCraft(PlayerEvent.ItemCraftedEvent event) {
        if (event.getCrafting().isDamageableItem()) Progress.gain(event.getEntity(), "craft", Math.clamp(event.getCrafting().getMaxDamage() / 60F, 1, 40));
        else if (event.getCrafting().has(DataComponents.FOOD)) Progress.gain(event.getEntity(), "cook", 1.5F);
    }

    @SubscribeEvent
    public static void onSmithed(PlayerEvent.ItemSmithedEvent event) {
        Progress.gain(event.getEntity(), "craft", 25);
    }

    /** @return how many ingots of dragonsteel the forge gives on top */
    public static int forged(ServerLevel level, BlockPos pos) {
        for (Player player : level.players()) if (player.distanceToSqr(Vec3.atCenterOf(pos)) <= 16 * 16) Progress.gain(player, "dragonsteel", 30);
        ServerPlayer legend = best(level, pos, 16, Skill.LEGEND);
        return legend != null && Skill.LEGEND.roll(legend) ? 1 : 0;
    }
}
