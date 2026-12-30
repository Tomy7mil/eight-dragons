package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import dragonskills.mixin.FishingHookAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/** The gardener, and the innkeeper, whose table is for everybody. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class CookWay {
    private static final TagKey<Item> MEAT = food("cooked_meat"), FISH = food("cooked_fish"), BREAD = food("bread"), PIE = food("pie"), COOKIE = food("cookie"), SOUP = food("soup");
    private static final int FEAST_WAIT = 3600, FEAST = 2400;
    private static boolean harvesting, sharing;

    private CookWay() {
    }

    private static TagKey<Item> food(String name) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "foods/" + name));
    }

    // ---- the garden

    static void tick(ServerLevel level, ServerPlayer player) {
        if (player.tickCount % 80 != 4 || !Skill.GREEN_THUMB.has(player)) return;
        // as many ticks of growth as the world would have given in this time, times the share of the skill
        float chance = 80 * level.getGameRules().get(GameRules.RANDOM_TICK_SPEED) / 4096F * Skill.GREEN_THUMB.percent(player);
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-8, -2, -8), player.blockPosition().offset(8, 2, 8))) {
            if (player.getRandom().nextFloat() >= chance) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.CROPS) || state.getBlock() instanceof NetherWartBlock || state.getBlock() instanceof CocoaBlock) state.randomTick(level, pos.immutable(), level.getRandom());
        }
    }

    /** What is ripe sows itself again, with one of its own seeds. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(BlockDropsEvent event) {
        if (event.isCanceled() || !(event.getBreaker() instanceof ServerPlayer player) || !MinerSkills.ripe(event.getState()) || !Skill.RESOW.roll(player)) return;
        BlockState state = event.getState(), young = state.getBlock() instanceof CropBlock crop ? crop.getStateForAge(0) : state.getBlock() instanceof CocoaBlock ? state.setValue(CocoaBlock.AGE, 0) : state.setValue(NetherWartBlock.AGE, 0);
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos().immutable();
        Item seed = state.getCloneItemStack(level, pos, false).getItem();
        for (ItemEntity drop : event.getDrops()) if (drop.getItem().is(seed)) {
            drop.getItem().shrink(1);
            event.getDrops().removeIf(d -> d.getItem().isEmpty());
            Ways.after(level, () -> {
                if (level.isLoaded(pos) && level.getBlockState(pos).isAir() && young.canSurvive(level, pos)) level.setBlockAndUpdate(pos, young);
            });
            return;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (harvesting || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player) || !player.getMainHandItem().is(ItemTags.HOES) || !Skill.GREAT_HARVEST.has(player) || !MinerSkills.ripe(event.getState())) return;
        int r = Math.round(Skill.GREAT_HARVEST.value(player));
        BlockPos at = event.getPos().immutable();
        harvesting = true;
        try {
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, -1, -r), at.offset(r, 1, r))) if (!pos.equals(at) && MinerSkills.ripe(player.level().getBlockState(pos)) && !player.getMainHandItem().isEmpty()) player.gameMode.destroyBlock(pos.immutable());
        } finally {
            harvesting = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBonemeal(BonemealEvent event) {
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player) || player.isCreative() || !event.isValidBonemealTarget() || !event.getStack().is(Items.BONE_MEAL) || !Skill.COMPOST.roll(player)) return;
        Ways.after(player.level(), () -> player.getInventory().placeItemBackInInventory(new ItemStack(Items.BONE_MEAL), Prediction.SERVER_ONLY));
    }

    @SubscribeEvent
    public static void onAnger(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Bee && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && Skill.BEE_FRIEND.has(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onShear(VanillaGameEvent event) {
        if (!event.getVanillaEvent().is(GameEvent.SHEAR.unwrapKey().orElseThrow()) || !(event.getCause() instanceof ServerPlayer player)) return;
        BlockPos pos = BlockPos.containing(event.getEventPosition());
        if (event.getLevel().getBlockState(pos).is(BlockTags.BEEHIVES)) {
            if (Skill.BEE_FRIEND.roll(player)) Block.popResource(event.getLevel(), pos, new ItemStack(Items.HONEYCOMB));
        } else TamerWay.shorn(player, event.getEventPosition());
    }

    /** Fish that come sooner: some ticks of the wait count twice. */
    static void fish(ServerPlayer player) {
        if (player.fishing == null || !Skill.PATIENT_ANGLER.has(player)) return;
        FishingHookAccessor hook = (FishingHookAccessor) player.fishing;
        float sooner = Skill.PATIENT_ANGLER.percent(player);
        int left = hook.dragonskills$untilLured();
        if (left > 1) hook.dragonskills$setUntilLured(Math.max(1, left - ArcherSkills.extras(player.tickCount, sooner / (1 - sooner))));
    }

    // ---- the table

    /** Before anything else that eating does: from here on what comes is shared. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEatFirst(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && meal(event.getItem())) Memory.of(player).tableAt = player.level().getGameTime();
    }

    private static boolean meal(ItemStack stack) {
        return stack.has(DataComponents.FOOD) || stack.has(DataComponents.POTION_CONTENTS);
    }

    @SubscribeEvent
    public static void onEat(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = event.getItem();
        if (stack.has(DataComponents.POTION_CONTENTS) && Skill.REVIVING_SWIG.has(player)) player.heal(2 * Skill.REVIVING_SWIG.value(player));
        if (!stack.has(DataComponents.FOOD)) return;
        Holder<MobEffect> spice = stack.is(FISH) ? MobEffects.WATER_BREATHING : stack.is(MEAT) ? MobEffects.HASTE : stack.is(BREAD) || stack.is(PIE) || stack.is(COOKIE) ? MobEffects.SPEED : stack.is(SOUP) ? MobEffects.FIRE_RESISTANCE : null;
        if (spice != null && Skill.SPICES.has(player)) player.addEffect(new MobEffectInstance(spice, 20 * Math.round(Skill.SPICES.value(player)), 0));
        if (stack.is(CookSkills.COOKED) && Skill.HERO_FEAST.has(player) && Memory.of(player).may(Skill.HERO_FEAST, player.level().getGameTime(), FEAST_WAIT)) {
            // two hearts for each step of the effect
            MobEffectInstance hearts = new MobEffectInstance(MobEffects.ABSORPTION, FEAST, Math.round(Skill.HERO_FEAST.value(player) / 2) - 1, false, true, true);
            player.addEffect(new MobEffectInstance(hearts));
            if (!Skill.SHARED_TABLE.has(player)) for (LivingEntity friend : Ways.allies(player, 10)) friend.addEffect(new MobEffectInstance(hearts));
        }
        if (!player.isCreative() && Skill.LEFTOVERS.roll(player)) {
            if (!stack.has(DataComponents.USE_REMAINDER)) player.getInventory().placeItemBackInInventory(stack.copyWithCount(1), Prediction.SERVER_ONLY);
            else if (stack.getMaxStackSize() == 1) event.setResultStack(stack.copy());
        }
    }

    /** What is good about a meal reaches those who sit close. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added event) {
        if (sharing || !(event.getEntity() instanceof ServerPlayer player) || !Skill.SHARED_TABLE.has(player)) return;
        MobEffectInstance effect = event.getEffectInstance();
        boolean table = Memory.of(player).tableAt == player.level().getGameTime() || player.isUsingItem() && player.getUseItemRemainingTicks() <= 0 && meal(player.getUseItem());
        if (!table || !effect.getEffect().value().isBeneficial() || effect.isInfiniteDuration()) return;
        sharing = true;
        try {
            for (LivingEntity friend : Ways.allies(player, 10)) {
                friend.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
                player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER, friend.getX(), friend.getY(1), friend.getZ(), 4, 0.3, 0.2, 0.3, 0);
            }
        } finally {
            sharing = false;
        }
    }

    /** What is raw or rotten does no harm to some. */
    @SubscribeEvent
    public static void onSick(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getEffectInstance().getEffect().value().getCategory() == MobEffectCategory.HARMFUL && player.isUsingItem() && player.getUseItemRemainingTicks() <= 0 && player.getUseItem().has(DataComponents.FOOD)
                && Skill.IRON_STOMACH.has(player)) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Asked by the mixin of hunger. */
    public static float hunger(Player player, float amount) {
        return amount * (1 - Skill.SLOW_FIRE.percent(player));
    }
}
