package dragonpacks;

import com.google.common.collect.MapMaker;
import dragonpacks.network.Payloads;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.function.Predicate;

/** What packs do by themselves while they are worn: their upgrades and the traits of the special ones. */
@EventBusSubscriber(modid = DragonPacks.ID)
public final class PackEvents {
    private static final String EYE = "dragon_packs_eye";
    private static final int DRINK_PAUSE = 50, BITE_PAUSE = 30;
    /** the last solid ground under those who wear the pack of the void */
    private static final Map<Player, BlockPos> GROUND = new MapMaker().weakKeys().makeMap();

    private PackEvents() {
    }

    private static Store open(ItemStack pack) {
        return new Store(pack, ((PackItem) pack.getItem()).pack.slots());
    }

    /** Into the pack, or else to the inventory or the ground. */
    private static void put(ServerPlayer player, Store store, ItemStack stack) {
        if (stack.isEmpty()) return;
        store.insert(stack, false);
        if (!stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack, Prediction.SERVER_ONLY);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !player.isAlive()) return;
        int time = player.tickCount;
        if (time % 2 != 0) return;
        if (time == 60) once(player);
        ItemStack pack = Packs.worn(player);
        if (pack.isEmpty()) return;
        Pack kind = ((PackItem) pack.getItem()).pack;
        if (Packs.has(pack, Upgrade.MAGNET) && !player.isCrouching()) pull(player);
        if (time % 10 == 0) {
            if (Packs.has(pack, Upgrade.TORCH_KEEPER)) for (InteractionHand hand : InteractionHand.values()) refill(player, pack, player.getItemInHand(hand));
            if (kind == Pack.QUIVER && !player.hasInfiniteMaterials()) for (InteractionHand hand : InteractionHand.values()) arrows(player, pack, player.getItemInHand(hand));
        }
        if (time % 20 == 0 && Packs.has(pack, Upgrade.FEEDER)) feed(player, pack);
        if (kind == Pack.VOID) ground(player, time);
    }

    /** Until version 21 a click on the corner of the slot closed its eye, and no pack was seen from then on: it is opened once for everybody who already played. */
    private static void once(ServerPlayer player) {
        CompoundTag data = player.getPersistentData(), kept = data.getCompoundOrEmpty(Player.PERSISTED_NBT_TAG);
        if (kept.getBooleanOr(EYE, false)) return;
        kept.putBoolean(EYE, true);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        Packs.reveal(player);
    }

    // ---- upgrades

    private static void pull(ServerPlayer player) {
        double range = Config.MAGNET_RANGE.get();
        Vec3 to = player.position().add(0, player.getBbHeight() * 0.4, 0);
        for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(range), i -> !i.hasPickUpDelay() && i.isAlive() && (i.getTarget() == null || i.getTarget().equals(player.getUUID())))) {
            // other mods mark what lies on belts and in machines
            if (item.getPersistentData().contains("PreventRemoteMovement")) continue;
            Vec3 way = to.subtract(item.position());
            double far = way.length();
            if (far > range || far < 0.4) continue;
            item.setDeltaMovement(item.getDeltaMovement().scale(0.45).add(way.scale((0.18 + 0.28 * (1 - far / range)) / far)));
            item.needsSync = true;
        }
    }

    private static void refill(ServerPlayer player, ItemStack pack, ItemStack held) {
        if (!held.is(ModContent.TORCHES) || held.getCount() >= held.getMaxStackSize()) return;
        Store store = open(pack);
        int slot = store.find(s -> ItemStack.isSameItemSameComponents(s, held));
        if (slot >= 0) held.grow(store.removeItem(slot, held.getMaxStackSize() - held.getCount()).getCount());
    }

    /** Eats when nothing of the food is lost, the plainest first; nothing that harms. */
    private static void feed(ServerPlayer player, ItemStack pack) {
        int missing = 20 - player.getFoodData().getFoodLevel();
        if (missing <= 0 || player.hasInfiniteMaterials() || player.isUsingItem()) return;
        boolean urgent = player.getHealth() < player.getMaxHealth() * 0.6F || missing > 10;
        Store store = open(pack);
        int best = -1, least = Integer.MAX_VALUE;
        for (int i = 0; i < store.getContainerSize(); i++) {
            ItemStack stack = store.getItem(i);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null || food.nutrition() <= 0 || harms(stack) || food.nutrition() > missing && !urgent || food.nutrition() >= least) continue;
            best = i;
            least = food.nutrition();
        }
        if (best < 0) return;
        ItemStack bite = store.removeItem(best, 1);
        put(player, store, bite.finishUsingItem(player.level(), player));
    }

    /** Food with effects is left for the player to choose. */
    private static boolean harms(ItemStack stack) {
        var consumable = stack.get(DataComponents.CONSUMABLE);
        return consumable == null || !consumable.onConsumeEffects().isEmpty() || stack.has(DataComponents.SUSPICIOUS_STEW_EFFECTS);
    }

    /** The key of the potion belt: what helps most now, from the pack. */
    public static void drink(ServerPlayer player) {
        ItemStack pack = Packs.worn(player);
        if (pack.isEmpty() || !player.isAlive() || player.isSpectator()) return;
        if (!Packs.has(pack, Upgrade.POTION_BELT) && !Packs.wears(player, Pack.ALCHEMIST)) {
            player.sendOverlayMessage(Component.translatable("message." + DragonPacks.ID + ".no_belt").withStyle(ChatFormatting.GRAY));
            return;
        }
        ItemStack belt = new ItemStack(ModContent.item(Upgrade.POTION_BELT));
        if (player.getCooldowns().isOnCooldown(belt)) return;
        Store store = open(pack);
        int best = -1, most = 0;
        for (int i = 0; i < store.getContainerSize(); i++) {
            int need = need(player, store.getItem(i));
            if (need <= most) continue;
            most = need;
            best = i;
        }
        if (best < 0) {
            player.sendOverlayMessage(Component.translatable("message." + DragonPacks.ID + ".no_potion").withStyle(ChatFormatting.GRAY));
            return;
        }
        ItemStack potion = store.removeItem(best, 1);
        PotionContents contents = potion.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        player.sendOverlayMessage(Component.translatable("message." + DragonPacks.ID + ".drunk", potion.getHoverName()).withStyle(ChatFormatting.AQUA));
        player.level().playSound(null, player, SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.8F, 1);
        put(player, store, potion.finishUsingItem(player.level(), player));
        if (Packs.wears(player, Pack.ALCHEMIST)) prolong(player, contents);
        player.getCooldowns().addCooldown(belt, DRINK_PAUSE);
    }

    /** How much a potion would help now, 0 if not at all. */
    private static int need(ServerPlayer player, ItemStack stack) {
        if (!stack.is(Items.POTION)) return 0;
        int need = 0;
        float health = player.getHealth() / player.getMaxHealth();
        for (MobEffectInstance effect : stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) {
            if (!effect.getEffect().value().isBeneficial()) return 0;
            if (effect.is(MobEffects.INSTANT_HEALTH)) need = Math.max(need, health < 0.75F ? 100 + effect.getAmplifier() : 0);
            else if (player.hasEffect(effect.getEffect())) continue;
            else if (effect.is(MobEffects.REGENERATION)) need = Math.max(need, health < 0.75F ? 80 : 0);
            else if (effect.is(MobEffects.FIRE_RESISTANCE)) need = Math.max(need, player.isOnFire() || player.isInLava() ? 120 : 10);
            else if (effect.is(MobEffects.WATER_BREATHING)) need = Math.max(need, player.isUnderWater() ? 90 : 2);
            else if (effect.is(MobEffects.NIGHT_VISION)) need = Math.max(need, player.level().getMaxLocalRawBrightness(player.blockPosition()) < 5 ? 30 : 1);
            else if (effect.is(MobEffects.SLOW_FALLING)) need = Math.max(need, player.fallDistance > 4 ? 110 : 1);
            else need = Math.max(need, 20);
        }
        return need;
    }

    // ---- picking things up

    /** Before the game puts it into the inventory. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity entity = event.getItemEntity();
        if (!(event.getPlayer() instanceof ServerPlayer player) || event.canPickup() != TriState.DEFAULT || entity.hasPickUpDelay() || entity.getTarget() != null && !entity.getTarget().equals(player.getUUID())) return;
        ItemStack pack = Packs.worn(player), found = entity.getItem();
        if (pack.isEmpty() || found.isEmpty()) return;
        Pack kind = ((PackItem) pack.getItem()).pack;
        boolean own = kind == Pack.HERBALIST && found.is(ModContent.HERBS) || kind == Pack.QUIVER && found.is(ModContent.ARROWS);
        if (!own && !Packs.has(pack, Upgrade.COLLECTOR)) return;
        // with the hands full, whatever fits
        boolean full = player.getInventory().getFreeSlot() < 0 && player.getInventory().getSlotWithRemainingSpace(found) < 0;
        ItemStack left = found.copy();
        int moved = open(pack).insert(left, !own && !full);
        if (moved == 0) return;
        player.take(entity, moved);
        player.awardStat(Stats.ITEM_PICKED_UP.get(found.getItem()), moved);
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), found);
        entity.setItem(left);
        if (left.isEmpty()) {
            entity.discard();
            event.setCanPickup(TriState.FALSE);
        }
    }

    // ---- traits

    /** A new bundle of arrows when there are none left for what is in the hand. */
    private static void arrows(ServerPlayer player, ItemStack pack, ItemStack weapon) {
        if (!(weapon.getItem() instanceof ProjectileWeaponItem bow) || !player.getProjectile(weapon).isEmpty() || player.getInventory().getFreeSlot() < 0) return;
        Predicate<ItemStack> wanted = bow.getAllSupportedProjectiles(weapon);
        Store store = open(pack);
        int slot = store.find(wanted);
        if (slot < 0) return;
        player.getInventory().add(store.removeItem(slot, 64));
        player.level().playSound(null, player, SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.8F, 1.2F);
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.getDirectEntity() instanceof Projectile && source.getEntity() instanceof Player shooter && !source.is(DamageTypeTags.IS_EXPLOSION) && Packs.wears(shooter, Pack.QUIVER)) event.setAmount(event.getAmount() * 1.1F);
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) && event.getEntity() instanceof ServerPlayer player && rescue(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || attacker == player || event.getSource().is(DamageTypes.THORNS)) return;
        ItemStack pack = Packs.worn(player);
        if (!Packs.wears(player, Pack.MIMIC) || player.getCooldowns().isOnCooldown(pack)) return;
        player.getCooldowns().addCooldown(pack, BITE_PAUSE);
        ServerLevel level = player.level();
        attacker.hurtServer(level, level.damageSources().thorns(player), 5);
        level.playSound(null, player, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.9F, 1.3F);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new Payloads.Bite(player.getId()));
    }

    /** What is drunk lasts longer with the shelves of the alchemist. */
    @SubscribeEvent
    public static void onDrunk(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().is(Items.POTION) && Packs.wears(player, Pack.ALCHEMIST)) prolong(player, event.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY));
    }

    private static void prolong(ServerPlayer player, PotionContents contents) {
        for (MobEffectInstance effect : contents.getAllEffects())
            if (!effect.getEffect().value().isInstantaneous() && effect.getEffect().value().isBeneficial() && !effect.isInfiniteDuration())
                player.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration() * 3 / 2, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon()));
    }

    /** Ripe crops give a bit more and are planted again out of what they gave. */
    @SubscribeEvent
    public static void onHarvest(BlockDropsEvent event) {
        BlockState state = event.getState();
        if (!(event.getBreaker() instanceof ServerPlayer player) || !Packs.wears(player, Pack.HERBALIST)) return;
        BlockState young = state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) ? crop.getStateForAge(0) : state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == 3 ? state.getBlock().defaultBlockState() : null;
        if (young == null || event.getDrops().isEmpty()) return;
        event.getDrops().getFirst().getItem().grow(1);
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        ItemStack seed = state.getCloneItemStack(level, pos, false);
        for (ItemEntity drop : event.getDrops()) {
            if (!drop.getItem().is(seed.getItem()) || !level.getBlockState(pos).isAir() || !young.canSurvive(level, pos)) continue;
            drop.getItem().shrink(1);
            level.setBlockAndUpdate(pos, young);
            break;
        }
        event.getDrops().removeIf(d -> d.getItem().isEmpty());
    }

    // ---- the pack of the void

    private static void ground(ServerPlayer player, int time) {
        BlockPos below = player.getBlockPosBelowThatAffectsMyMovement();
        if (time % 10 == 0 && player.onGround() && player.level().getBlockState(below).isFaceSturdy(player.level(), below, net.minecraft.core.Direction.UP)) GROUND.put(player, below.above());
        if (player.getY() < player.level().getMinY() - 24) rescue(player);
    }

    /** Pulls somebody out of the void, back to where they stood last. */
    private static boolean rescue(ServerPlayer player) {
        ItemStack pack = Packs.worn(player);
        BlockPos to = GROUND.get(player);
        if (to == null || !Packs.wears(player, Pack.VOID) || player.getCooldowns().isOnCooldown(pack)) return false;
        ServerLevel level = player.level();
        if (!level.getBlockState(to.below()).isFaceSturdy(level, to.below(), net.minecraft.core.Direction.UP)) return false;
        player.stopRiding();
        player.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.getCooldowns().addCooldown(pack, Config.VOID_RESCUE.get() * 20);
        level.playSound(null, player, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1, 0.6F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getY() + 1, player.getZ(), 80, 0.4, 0.8, 0.4, 0.1);
        player.sendOverlayMessage(Component.translatable("message." + DragonPacks.ID + ".rescued").withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    /** The ground of another world is no help. */
    @SubscribeEvent
    public static void onTravel(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent event) {
        GROUND.remove(event.getEntity());
    }
}
