package dragonskills.effect;

import com.iafenvoy.iceandfire.element.DragonArmorSet;
import com.iafenvoy.iceandfire.element.DragonElement;
import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** The armourer, whose gear is whole and sharp, and the smelter, who is at home by the fire. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class SmithWay {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** What a child of the forge warms up at. */
    private static final TagKey<Block> FORGE_FIRES = TagKey.create(Registries.BLOCK, DragonSkills.id("forge_fires"));
    private static final int SHARP = 12000, REBORN = 24000;

    private SmithWay() {
    }

    private static boolean keen(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() < stack.getMaxDamage() * 0.25F;
    }

    static float given(ServerPlayer player, DamageSource source, Memory memory, long now) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty() || Combat.isSpell(source)) return 0;
        return (memory.on(Skill.WHETSTONE, now) ? Skill.WHETSTONE.percent(player) : 0) + (keen(weapon) ? Skill.KEEN_TOOLS.second(player) : 0);
    }

    static float spared(ServerPlayer player) {
        if (!Skill.DRAGON_SHELL.has(player)) return 0;
        int pieces = 0;
        for (EquipmentSlot slot : ARMOR) if (DragonArmorSet.of(player.getItemBySlot(slot)) != null) pieces++;
        return pieces * Skill.DRAGON_SHELL.percent(player);
    }

    static void hurt(ServerLevel level, ServerPlayer player, DamageSource source) {
        // what is itself a blow on the side sets off nothing: two who both have it would hurt each other without end
        if (Ways.aside || source.is(com.iafenvoy.iceandfire.registry.IafDamageTypes.BONUS) || source.is(net.minecraft.world.damagesource.DamageTypes.THORNS) || !Skill.SPIKED_PLATES.has(player) || !source.isDirect() || !(source.getEntity() instanceof LivingEntity foe) || foe == player) return;
        for (EquipmentSlot slot : ARMOR) if (player.getItemBySlot(slot).isDamageableItem()) {
            Ways.strike(level, player, foe, Skill.SPIKED_PLATES.value(player));
            return;
        }
    }

    static void afterHit(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source, Memory memory) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || !Skill.AWAKENED_STEEL.has(player) || !Combat.ofDragon(weapon) || !memory.every(Skill.AWAKENED_STEEL, Math.round(Skill.AWAKENED_STEEL.value(player)))) return;
        String name = BuiltInRegistries.ITEM.getKey(weapon.getItem()).getPath();
        ParticleOptions what = name.contains("ice") ? ParticleTypes.SNOWFLAKE : name.contains("lightning") ? ParticleTypes.ELECTRIC_SPARK : name.contains("water") ? ParticleTypes.SPLASH : name.contains("plant") ? ParticleTypes.HAPPY_VILLAGER
                : name.contains("earth") ? ParticleTypes.LARGE_SMOKE : name.contains("wind") ? ParticleTypes.CLOUD : name.contains("arcane") ? ParticleTypes.WITCH : ParticleTypes.FLAME;
        level.sendParticles(what, target.getX(), target.getY(0.5), target.getZ(), 60, 0.9, 0.6, 0.9, 0.12);
        level.playSound(null, target, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.35F, 1.7F);
        for (LivingEntity e : Ways.foes(player, target.position(), 3)) if (e != target) Ways.strike(level, player, e, Skill.AWAKENED_STEEL.second(player) * 100);
        Ways.strike(level, player, target, Skill.AWAKENED_STEEL.second(player) * 100);
    }

    static void tick(ServerLevel level, ServerPlayer player, Memory memory, long now) {
        boolean full = Skill.FULL_PLATE.has(player);
        if (full) for (EquipmentSlot slot : ARMOR) full &= player.getItemBySlot(slot).isDamageableItem();
        Ways.lend(player, Attributes.ARMOR_TOUGHNESS, Skill.FULL_PLATE, full ? Skill.FULL_PLATE.value(player) : 0, AttributeModifier.Operation.ADD_VALUE);
        Ways.lend(player, Attributes.KNOCKBACK_RESISTANCE, Skill.FULL_PLATE, full ? Skill.FULL_PLATE.second(player) : 0, AttributeModifier.Operation.ADD_VALUE);
        if (Skill.FORGE_CHILD.has(player) && player.getHealth() < player.getMaxHealth() && player.tickCount % 20 == 4 && memory.may(Skill.FORGE_CHILD, now, Math.round(20 * Skill.FORGE_CHILD.value(player)) - 5) && warm(level, player.blockPosition())) player.heal(1);
    }

    private static boolean warm(ServerLevel level, BlockPos at) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 3, 5))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(FORGE_FIRES) && state.getOptionalValue(BlockStateProperties.LIT).orElse(true)) return true;
        }
        return false;
    }

    // ---- at the anvil and the wheel

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || !Skill.WHETSTONE.has(player)) return;
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (state.is(BlockTags.ANVIL) || state.is(Blocks.GRINDSTONE) || state.is(Blocks.SMITHING_TABLE)) Memory.of(player).last(Skill.WHETSTONE, player.level().getGameTime() + SHARP);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAnvil(AnvilUpdateEvent event) {
        if (event.isCanceled() || event.getOutput().isEmpty() || !Skill.GOOD_PATCH.has(event.getPlayer()) && !Skill.NO_GRUDGE.has(event.getPlayer())) return;
        ItemStack output = event.getOutput().copy(), left = event.getLeft();
        if (Skill.GOOD_PATCH.has(event.getPlayer()) && left.isDamaged() && output.isDamaged() && left.isValidRepairItem(event.getRight()))
            output.setDamageValue(Math.max(0, output.getDamageValue() - Math.round(output.getMaxDamage() * Skill.GOOD_PATCH.percent(event.getPlayer()))));
        int before = Math.max(left.getOrDefault(DataComponents.REPAIR_COST, 0), event.getRight().getOrDefault(DataComponents.REPAIR_COST, 0)), after = output.getOrDefault(DataComponents.REPAIR_COST, 0);
        if (after > before) output.set(DataComponents.REPAIR_COST, before + Math.round((after - before) * (1 - Skill.NO_GRUDGE.percent(event.getPlayer()))));
        event.setOutput(output);
    }

    /** The wheel gives back half of what the enchantments were worth, and some luck; this is the same again, as often as the skill says. */
    @SubscribeEvent
    public static void onWheel(GrindstoneEvent.OnTakeItem event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !Skill.WISE_WHEEL.has(player)) return;
        int worth = 0;
        for (ItemStack stack : new ItemStack[]{event.getTopItem(), event.getBottomItem()})
            for (var e : net.minecraft.world.item.enchantment.EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()) if (!e.getKey().is(EnchantmentTags.CURSE)) worth += e.getKey().value().getMinCost(e.getIntValue());
        if (worth > 0) player.giveExperiencePoints(Math.round(Math.ceilDiv(worth, 2) * 1.5F * Skill.WISE_WHEEL.percent(player)));
    }

    static void crafted(ServerPlayer smith, ItemStack stack) {
        var repair = stack.get(DataComponents.REPAIRABLE);
        if (repair == null || repair.items().size() == 0 || !Skill.THRIFTY_SMITH.roll(smith)) return;
        // after the crafting itself, or the grid would not know of it
        Ways.after(smith.level(), () -> smith.getInventory().placeItemBackInInventory(new ItemStack(repair.items().get(0)), net.minecraft.util.Prediction.SERVER_ONLY));
    }

    static void smelted(ServerPlayer player, int ingots) {
        float more = ingots * Skill.FIRE_LESSONS.value(player) / 10;
        int whole = (int) more + (player.getRandom().nextFloat() < more % 1 ? 1 : 0);
        if (whole > 0) player.giveExperiencePoints(whole);
    }

    /** Faster with what is almost new; both sides ask this. */
    @SubscribeEvent
    public static void onSpeed(PlayerEvent.BreakSpeed event) {
        float more = Skill.KEEN_TOOLS.percent(event.getEntity());
        if (more > 0 && event.getEntity().getMainHandItem().has(DataComponents.TOOL) && keen(event.getEntity().getMainHandItem())) event.setNewSpeed(event.getNewSpeed() * (1 + more));
    }

    /** What comes out of a vein is already an ingot. After everything that makes it more. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrops(BlockDropsEvent event) {
        if (event.isCanceled() || !(event.getBreaker() instanceof ServerPlayer player) || !event.getState().is(Tags.BlockItems.ORES.block()) || !Skill.HOT_PICK.roll(player)) return;
        boolean hot = false;
        for (var drop : event.getDrops()) {
            ItemStack raw = drop.getItem();
            if (raw.is(event.getState().getBlock().asItem())) continue;
            SingleRecipeInput input = new SingleRecipeInput(raw);
            ItemStack ingot = event.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, input, event.getLevel()).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
            if (!ingot.is(Tags.Items.INGOTS)) continue;
            drop.setItem(ingot.copyWithCount(ingot.getCount() * raw.getCount()));
            hot = true;
        }
        if (hot) event.getLevel().sendParticles(ParticleTypes.FLAME, event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.02);
    }

    /** A piece that is about to break becomes half new. @return whether it did */
    static boolean reborn(ServerPlayer player, ItemStack stack, int lost) {
        if (!Skill.LIVING_STEEL.has(player) || stack.getDamageValue() + lost < stack.getMaxDamage() || !Memory.of(player).may(Skill.LIVING_STEEL, player.level().getGameTime(), REBORN)) return false;
        stack.setDamageValue(stack.getMaxDamage() / 2);
        Ways.sparks(player.level(), ParticleTypes.LAVA, player, 10);
        player.level().playSound(null, player, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, 1.4F);
        player.sendOverlayMessage(Component.translatable("message." + DragonSkills.ID + ".reborn", stack.getHoverName()).withColor(0xFFB640));
        return true;
    }
}
