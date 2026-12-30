package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import dragonrelics.network.FxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

import java.util.ArrayList;
import java.util.List;

/** Loot, experience, food, potions, mines and fields. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Bounty {
    private static final String ROBBED = DragonRelics.ID + ":robbed";

    private Bounty() {
    }

    /** One of the things a creature would leave behind, once for each. */
    static void steal(ServerLevel level, LivingEntity player, LivingEntity target) {
        if (!(target instanceof Mob mob) || !target.isAlive() || Power.isStrong(target) || target.entityTags().contains(ROBBED) || level.getRandom().nextFloat() >= Relic.THIEF_GLOVES.a(player)) return;
        var table = mob.getLootTable();
        if (table.isEmpty()) return;
        List<ItemStack> loot = new ArrayList<>();
        mob.dropFromLootTable(level, player instanceof ServerPlayer thief ? level.damageSources().playerAttack(thief) : level.damageSources().mobAttack(player), true, table.get(), loot::add);
        if (loot.isEmpty()) return;
        target.addTag(ROBBED);
        ItemStack stolen = loot.get(level.getRandom().nextInt(loot.size()));
        level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(0.5), player.getZ(), stolen));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY(0.7), target.getZ(), 8, 0.3, 0.3, 0.3, 0);
        Power.sound(level, player.position(), SoundEvents.ITEM_PICKUP, 0.8F, 1.6F);
    }

    /** What the lucky die may bring. */
    static void boon(ServerLevel level, LivingEntity player) {
        int face = 1 + level.getRandom().nextInt(6);
        switch (face) {
            case 1 -> {
                if (player instanceof ServerPlayer learner) learner.giveExperiencePoints(12);
                else player.heal(3);
            }
            case 2 -> player.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
            case 3 -> player.heal(5);
            case 4 -> player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200));
            case 5 -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1));
            default -> {
                for (Relic relic : dragonrelics.Worn.of(player).relics()) dragonrelics.Cooldowns.start(player, relic, 1);
            }
        }
        if (player instanceof ServerPlayer thrower) thrower.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message." + DragonRelics.ID + ".die." + face).withStyle(net.minecraft.ChatFormatting.GOLD));
        Power.fx(level, FxKind.MEND, 0xFFD24A, 0xFFFFFF, null, player.position(), player.position(), 1, 20, player);
        Power.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 0.6F + face * 0.2F);
    }

    // ---- experience

    @SubscribeEvent
    public static void onExperience(PlayerXpEvent.XpChange event) {
        if (event.getAmount() <= 0 || !(event.getEntity() instanceof ServerPlayer player)) return;
        float more = event.getAmount() * (Relic.GREED_RING.b(player) + Relic.LAUREL_CROWN.a(player));
        // small amounts would never grow otherwise
        event.setAmount(event.getAmount() + (int) more + (player.getRandom().nextFloat() < more - (int) more ? 1 : 0));
    }

    @SubscribeEvent
    public static void onLevel(PlayerXpEvent.LevelChange event) {
        if (event.getLevels() <= 0 || !(event.getEntity() instanceof ServerPlayer player) || !Relic.LAUREL_CROWN.on(player)) return;
        player.heal(Relic.LAUREL_CROWN.b(player));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200));
        Power.fx(player.level(), FxKind.MEND, 0xA8D84A, 0xFFF3A8, null, player.position(), player.position(), 1, 24, player);
    }

    // ---- food and potions

    @SubscribeEvent
    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Relic.FEAST_BELT.on(player)) return;
        var food = event.getItem().get(DataComponents.FOOD);
        if (food == null) return;
        player.getFoodData().setSaturation(Math.min(player.getFoodData().getFoodLevel(), player.getFoodData().getSaturationLevel() + food.nutrition() * Relic.FEAST_BELT.a(player)));
        float shield = Relic.FEAST_BELT.b(player);
        if (player.getAbsorptionAmount() >= shield) return;
        // each step of absorption is four points
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, (int) Math.ceil(shield / 4) - 1, false, false, true));
        player.setAbsorptionAmount(shield);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added event) {
        LivingEntity player = event.getEntity();
        if (!dragonrelics.Guests.wears(player) || !Relic.ALCHEMIST_BELT.on(player)) return;
        MobEffectInstance effect = event.getEffectInstance();
        // what is renewed all the time is not a potion
        if (effect.isInfiniteDuration() || effect.isAmbient() || effect.getDuration() < 100) return;
        MobEffectCategory category = effect.getEffect().value().getCategory();
        float factor = category == MobEffectCategory.BENEFICIAL ? 1 + Relic.ALCHEMIST_BELT.a(player) : category == MobEffectCategory.HARMFUL ? 1 - Relic.ALCHEMIST_BELT.b(player) : 1;
        ((dragonrelics.mixin.MobEffectInstanceAccessor) effect).dragonrelics$setDuration(Math.round(effect.getDuration() * factor));
    }

    /** For those who eat in a way of their own. */
    public static void eaten(LivingEntity who) {
        float shield = Relic.FEAST_BELT.b(who);
        if (shield <= 0 || who.getAbsorptionAmount() >= shield) return;
        who.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, (int) Math.ceil(shield / 4) - 1, false, false, true));
        who.setAbsorptionAmount(shield);
    }

    /** What comes out of the ground in gloves of the forge, for those who dig in a way of their own. */
    public static ItemStack forged(ServerLevel level, LivingEntity who, BlockState state, ItemStack raw) {
        if (!Relic.FORGE_GLOVES.on(who) || !state.is(Tags.BlockItems.ORES.block())) return raw;
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(raw), level);
        ItemStack done = recipe.isEmpty() ? ItemStack.EMPTY : recipe.get().value().assemble(new SingleRecipeInput(raw));
        return done.isEmpty() ? raw : done.copyWithCount(done.getCount() * raw.getCount());
    }

    // ---- blocks

    @SubscribeEvent
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player)) return;
        ServerLevel level = event.getLevel();
        BlockState state = event.getState();
        BlockPos pos = event.getPos();
        if (Relic.TOOL_BELT.on(player) && state.getDestroySpeed(level, pos) > 0) {
            Memory memory = Memory.of(player);
            memory.digging = Math.min(10, memory.digging + 1);
            memory.digUntil = level.getGameTime() + 100;
        }
        if (Relic.FORGE_GLOVES.on(player) && state.is(Tags.BlockItems.ORES.block())) for (ItemEntity drop : event.getDrops()) {
            ItemStack raw = drop.getItem();
            var recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(raw), level);
            if (recipe.isEmpty()) continue;
            ItemStack done = recipe.get().value().assemble(new SingleRecipeInput(raw));
            if (done.isEmpty()) continue;
            drop.setItem(done.copyWithCount(done.getCount() * raw.getCount()));
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.25, 0.25, 0.25, 0.02);
        }
        if (Relic.GARDENER_GLOVES.on(player)) replant(level, pos, state, event.getDrops());
    }

    private static void replant(ServerLevel level, BlockPos pos, BlockState state, List<ItemEntity> drops) {
        BlockState young = state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) ? crop.getStateForAge(0) : state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == 3 ? state.getBlock().defaultBlockState() : null;
        if (young == null) return;
        ItemStack seed = state.getBlock().asItem().getDefaultInstance();
        for (ItemEntity drop : drops)
            if (drop.getItem().is(seed.getItem())) {
                drop.getItem().shrink(1);
                Power.later(level, 2, () -> {
                    if (level.getBlockState(pos).isAir() && young.canSurvive(level, pos)) level.setBlockAndUpdate(pos, young);
                });
                return;
            }
    }

    /** The crops around grow a step from time to time. */
    static void garden(ServerLevel level, LivingEntity player) {
        List<BlockPos> crops = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-4, -1, -4), player.blockPosition().offset(4, 1, 4))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) crops.add(pos.immutable());
        }
        if (crops.isEmpty()) return;
        BlockPos pos = crops.get(level.getRandom().nextInt(crops.size()));
        BlockState state = level.getBlockState(pos);
        CropBlock crop = (CropBlock) state.getBlock();
        level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), 2);
        Power.fx(level, FxKind.GARDEN, DragonElement.PLANT, Vec3.atBottomCenterOf(pos), Vec3.atBottomCenterOf(pos), 0.6F, 20, null);
    }
}
