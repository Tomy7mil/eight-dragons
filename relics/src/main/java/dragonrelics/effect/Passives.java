package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonrelics.Affix;
import dragonrelics.Aura;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.Guests;
import dragonrelics.Relic;
import dragonrelics.Worn;
import dragonrelics.network.FxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/** What relics do all the time by themselves. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Passives {
    /** ticks without moving until the necklace of stone holds */
    static final int STONE_STILL = 30;
    private static final int CHARGE = 50, AIM = 30, MARKED = 160;
    private static final AttributeModifier.Operation ADD = AttributeModifier.Operation.ADD_VALUE, BASE = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

    private Passives() {
    }

    /** The dragon that the player rides, or else the closest of theirs. */
    @Nullable
    static DragonBaseEntity dragon(ServerPlayer player, double range) {
        if (player.getVehicle() instanceof DragonBaseEntity ridden && Power.owner(ridden) == player) return ridden;
        return player.level().getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(range), d -> Power.owner(d) == player && d.isAlive() && !d.isModelDead())
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level) || !player.isAlive()) return;
        Worn worn = Worn.of(player);
        Memory memory = Memory.of(player);
        long now = level.getGameTime();
        Vec3 moved = player.position().subtract(memory.last);
        memory.last = player.position();
        memory.still = moved.lengthSqr() < 1.0E-4 ? memory.still + 1 : 0;
        if (player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger()) memory.airJumps = 0;
        if (player.onGround() && player.tickCount % 10 == 0 && level.getBlockState(player.blockPosition().below()).isCollisionShapeFullBlock(level, player.blockPosition().below())) {
            memory.safe = Vec3.atBottomCenterOf(player.blockPosition());
            memory.safeLevel = level.dimension();
        }
        modifiers(player, memory, now);
        aura(player, memory, now);
        if (worn.isEmpty()) return;

        movement(level, player, memory, moved);
        if (player.tickCount % 2 == 0 && Relic.MAGNET_RING.on(player) && !player.isCrouching()) magnet(level, player);
        if (Relic.CYCLOPS_EYE.on(player)) aim(level, player, memory);
        if (player.tickCount % 10 == 0) {
            if (Relic.HOURGLASS.on(player)) {
                memory.past.addLast(new Memory.Moment(player.position(), player.getYRot(), player.getXRot(), player.getHealth(), player.getFoodData().getFoodLevel(), level.dimension()));
                while (memory.past.size() > 14) memory.past.removeFirst();
            }
            sight(level, player);
        }
        if (player.tickCount % 20 == 0) eachSecond(level, player);
        spirits(level, player, worn, memory);
    }

    /** The same for those who are no players, without what only the head and the hands of a player can do. */
    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity who) || Guests.of(who) == null || !(who.level() instanceof ServerLevel level) || !who.isAlive()) return;
        Worn worn = Worn.of(who);
        Memory memory = Memory.of(who);
        if (worn.isEmpty() && !memory.dressed) return;
        memory.dressed = !worn.isEmpty();
        long now = level.getGameTime();
        Vec3 moved = who.position().subtract(memory.last);
        memory.last = who.position();
        boolean still = moved.lengthSqr() < 1.0E-4, runs = moved.horizontalDistance() > 0.2 && moved.horizontalDistance() < 2 && !who.isPassenger();
        memory.still = still ? memory.still + 1 : 0;
        if (memory.quickUntil < now) memory.quick = 0;
        memory.sprint = runs ? Math.min(200, memory.sprint + 1) : Math.max(0, memory.sprint - 4);
        Power.modify(who, Attributes.ATTACK_SPEED, "static", memory.quick * Relic.LIGHTNING_BRACELET.a(who), BASE);
        Power.modify(who, Attributes.ENTITY_INTERACTION_RANGE, "giant", who.getMainHandItem().is(Power.TWO_HANDED) ? Relic.GIANT_BELT.a(who) : 0, ADD);
        Power.modify(who, Attributes.KNOCKBACK_RESISTANCE, "stone", memory.still >= STONE_STILL && Relic.EARTH_NECKLACE.on(who) ? 1 : 0, ADD);
        Power.modify(who, Attributes.MOVEMENT_SPEED, "running", Mth.floor(Math.min(1, memory.sprint / 60F) * 5) / 5F * Relic.SEVEN_LEAGUE_BOOTS.a(who), BASE);
        aura(who, memory, now);
        if (worn.isEmpty()) return;
        if (runs && who.onGround() && who.tickCount % 6 == 0) trail(level, who, moved);
        if (Relic.CYCLOPS_EYE.on(who)) aim(level, who, memory);
        if (who.tickCount % 10 == 0) {
            if (Relic.HOURGLASS.on(who)) {
                memory.past.addLast(new Memory.Moment(who.position(), who.getYRot(), who.getXRot(), who.getHealth(), 0, level.dimension()));
                while (memory.past.size() > 14) memory.past.removeFirst();
            }
            if (Relic.WATER_NECKLACE.on(who) && who.isInWater()) who.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, false));
        }
        if (who.tickCount % 20 == 0) eachSecond(level, who);
        spirits(level, who, worn, memory);
    }

    // ---- bonuses that depend on what the player is doing

    private static void modifiers(ServerPlayer player, Memory memory, long now) {
        if (memory.quickUntil < now) memory.quick = 0;
        if (memory.digUntil < now) memory.digging = 0;
        Power.modify(player, Attributes.ATTACK_SPEED, "static", memory.quick * Relic.LIGHTNING_BRACELET.a(player), BASE);
        Power.modify(player, Attributes.BLOCK_BREAK_SPEED, "digging", memory.digging * Relic.TOOL_BELT.a(player), BASE);
        Power.modify(player, Attributes.ENTITY_INTERACTION_RANGE, "giant", player.getMainHandItem().is(Power.TWO_HANDED) ? Relic.GIANT_BELT.a(player) : 0, ADD);
        Power.modify(player, Attributes.KNOCKBACK_RESISTANCE, "stone", memory.still >= STONE_STILL && Relic.EARTH_NECKLACE.on(player) ? 1 : 0, ADD);
        memory.sprint = player.isSprinting() && !player.isPassenger() ? Math.min(200, memory.sprint + 1) : Math.max(0, memory.sprint - 8);
        // in steps, so that the attribute is not sent to everybody each tick
        float run = Mth.floor(Math.min(1, memory.sprint / 60F) * 5) / 5F * Relic.SEVEN_LEAGUE_BOOTS.a(player);
        if (Relic.WATER_STRIDERS.on(player) && level(player).getFluidState(player.blockPosition()).isSource() && !player.isInWater()) run += Relic.WATER_STRIDERS.a(player);
        Power.modify(player, Attributes.MOVEMENT_SPEED, "running", run, BASE);

        memory.crouch = player.isCrouching() && player.onGround() ? Math.min(30, memory.crouch + 1) : player.onGround() ? 0 : memory.crouch;
        // height grows with the square of the speed of a jump
        float leap = memory.crouch >= 6 ? Relic.GOAT_SANDALS.a(player) * Math.min(1, memory.crouch / 20F) : 0;
        Power.modify(player, Attributes.JUMP_STRENGTH, "leap", leap == 0 ? 0 : Math.round((Math.sqrt((1.25 + leap) / 1.25) - 1) * 20) / 20.0, BASE);
        float all = Worn.of(player).affix(Affix.Kind.ELEMENTS);
        for (DragonElement element : DragonElement.values()) Mana.power(player, element.id(), "bonus", all + (Worn.of(player).pieces(element) >= 4 ? 0.15F : 0));
    }

    private static ServerLevel level(ServerPlayer player) {
        return player.level();
    }

    private static void aura(LivingEntity player, Memory memory, long now) {
        if (memory.soulsUntil < now || !Relic.SOUL_LANTERN.on(player)) memory.souls = 0;
        if (memory.swordsUntil < now || !Relic.DREAD_CROWN.on(player)) memory.swords = 0;
        if (memory.shadowed && (memory.shadowUntil < now || !Relic.SHADOW_CAPE.on(player))) Actives.leaveShadow(player);
        boolean charged = Relic.LIGHTNING_NECKLACE.on(player) && (memory.charged || memory.sprint >= CHARGE);
        if (charged && !memory.charged) Power.sound((ServerLevel) player.level(), player.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.4F, 1.9F);
        memory.charged = charged;
        int flags = (Relic.WATER_BRACELET.on(player) && Cooldowns.ready(player, Relic.WATER_BRACELET) ? Aura.BUBBLE : 0) | (charged ? Aura.CHARGED : 0) | (memory.frenzyUntil > now ? Aura.FRENZY : 0)
                | (memory.still >= STONE_STILL && Relic.EARTH_NECKLACE.on(player) ? Aura.STONE : 0) | (memory.breathUntil > now ? Aura.BREATHING : 0) | (memory.shadowed ? Aura.SHADOW : 0);
        Aura.show(player, new Aura(memory.souls, memory.swords, flags));
    }

    // ---- boots

    private static void movement(ServerLevel level, ServerPlayer player, Memory memory, Vec3 moved) {
        boolean walking = player.onGround() && moved.horizontalDistanceSqr() > 0.004;
        if (Relic.FROST_BOOTS.on(player) && player.onGround() && !player.isCrouching()) freeze(level, player);
        if (walking && player.tickCount % 6 == 0 && player.isSprinting()) trail(level, player, moved);
    }

    /** Ice or embers where they have run. */
    private static void trail(ServerLevel level, LivingEntity player, Vec3 moved) {
        for (Relic boots : new Relic[]{Relic.FROST_BOOTS, Relic.EMBER_BOOTS}) {
            if (!boots.on(player)) continue;
            DragonElement element = boots == Relic.FROST_BOOTS ? DragonElement.ICE : DragonElement.FIRE;
            Vec3 at = player.position();
            Power.fx(level, FxKind.TRAIL, element, at.subtract(moved.scale(6)), at, 0.9F, 60, null);
            // it burns or freezes whoever steps on it for a while
            for (int i = 1; i <= 3; i++) Power.later(level, i * 18, () -> {
                for (LivingEntity near : Power.targets(player, at, 1.3)) {
                    if (element == DragonElement.ICE) Power.afflict(player, near, element, 2);
                    if (element == DragonElement.FIRE || near.tickCount % 2 == 0) Power.hurt(player, near, element, boots.a(player));
                    if (element == DragonElement.FIRE) near.igniteForSeconds(2);
                }
            });
        }
    }

    /** Water becomes ice that melts again, as the enchantment does. */
    private static void freeze(ServerLevel level, ServerPlayer player) {
        BlockState ice = Blocks.FROSTED_ICE.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-3, -1, -3), player.blockPosition().offset(3, -1, 3))) {
            if (!pos.closerToCenterThan(player.position(), 3.2) || !level.getBlockState(pos.above()).isAir()) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER) && state.getValue(LiquidBlock.LEVEL) == 0 && level.isUnobstructed(ice, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
                level.setBlockAndUpdate(pos.immutable(), ice);
                level.scheduleTick(pos.immutable(), Blocks.FROSTED_ICE, Mth.nextInt(level.getRandom(), 60, 120));
            }
        }
    }

    // ---- things around

    private static void magnet(ServerLevel level, ServerPlayer player) {
        Vec3 to = player.position().add(0, 0.6, 0);
        double range = Relic.MAGNET_RING.a(player);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(range), i -> !i.hasPickUpDelay() && i.isAlive())) {
            Vec3 way = to.subtract(item.position());
            if (way.lengthSqr() > range * range || way.lengthSqr() < 0.5) continue;
            item.setDeltaMovement(way.normalize().scale(0.45));
            item.syncVelocity = true;
        }
    }

    /** Looking at the same foe for a while shows where it hurts. */
    private static void aim(ServerLevel level, LivingEntity player, Memory memory) {
        if (player.tickCount % 3 != 0) return;
        LivingEntity target = Power.lookedAt(player, 40);
        if (target == null || target.getId() != memory.aimedAt) {
            memory.aimedAt = target == null ? -1 : target.getId();
            memory.aim = 0;
            return;
        }
        if ((memory.aim += 3) != AIM) return;
        Combat.mark(player, target, MARKED);
        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARKED, 0, false, false), player);
        Power.fx(level, FxKind.GAZE, 0xFF5A3A, 0xFFF0C0, null, player.getEyePosition(), Power.middle(target), 0.25F, 14, null);
        Power.sound(level, target.position(), SoundEvents.SPYGLASS_USE, 1.2F, 0.8F);
    }

    /** Seeing in the dark: under the ground, near dragons or below the water, for whoever wears what is needed. */
    private static void sight(ServerLevel level, LivingEntity player) {
        boolean deep = level.getBrightness(LightLayer.SKY, player.blockPosition().above()) == 0;
        if (deep && (Relic.MINER_LAMP.on(player) || Relic.DRAGON_EYE.on(player)) || Relic.SERPENT_BELT.on(player) && player.isUnderWater()
                || Relic.DRAGON_EYE.on(player) && !level.getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(Relic.DRAGON_EYE.b(player)), d -> !d.isModelDead()).isEmpty())
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 230, 0, true, false, false));
        if (Relic.WATER_NECKLACE.on(player) && player.isInWater()) player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, false));
    }

    private static void eachSecond(ServerLevel level, LivingEntity player) {
        int second = player.tickCount / 20;
        if (Relic.HYDRA_NECKLACE.on(player) && player.getHealth() < player.getMaxHealth() / 2) player.heal(Relic.HYDRA_NECKLACE.a(player));
        if (second % 3 == 0 && Relic.WATER_NECKLACE.on(player) && player.isInWaterOrRain()) player.heal(Relic.WATER_NECKLACE.a(player));
        if (second % 3 == 0 && Relic.PLANT_NECKLACE.on(player) && level.isBrightOutside() && (level.canSeeSky(player.blockPosition()) || level.getBlockState(player.blockPosition().below()).is(BlockTags.SUBSTRATE_OVERWORLD)))
            player.heal(Relic.PLANT_NECKLACE.a(player));
        if (second % 5 == 0 && Relic.DRAGON_HEART.on(player)) player.heal(Relic.DRAGON_HEART.b(player));
        if (second % 4 == 0 && Relic.SOUL_GEM.on(player) && player instanceof ServerPlayer rider && dragon(rider, 24) instanceof DragonBaseEntity dragon) dragon.heal(Relic.SOUL_GEM.b(player));
        if (Relic.DRAGON_CLAWS.on(player)) Combat.bleed(level, player);
        if (Relic.TROLL_CAPE.on(player) || Relic.FROST_BOOTS.on(player)) player.setTicksFrozen(0);
        if (Relic.ICE_NECKLACE.on(player)) for (LivingEntity near : Power.targets(player, player.position(), 5)) if (Power.isFoe(player, near)) Power.afflict(player, near, DragonElement.ICE, 2);
        if (Relic.SMITH_BRACELET.on(player) && second % Math.max(2, Math.round(Relic.SMITH_BRACELET.a(player))) == 0) repair(player);
        if (Relic.PIXIE_LAMP.on(player) && second % Math.max(2, Math.round(Relic.PIXIE_LAMP.b(player))) == 0 && player.getHealth() < player.getMaxHealth()) {
            player.heal(Relic.PIXIE_LAMP.a(player));
            Power.fx(level, FxKind.MEND, 0xFF7ACB, 0xFFF0FA, null, player.position(), player.position(), 1, 22, player);
            Power.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.7F);
        }
        if (Relic.GARDENER_GLOVES.on(player) && second % Math.max(1, Math.round(Relic.GARDENER_GLOVES.a(player))) == 0) Bounty.garden(level, player);
        int flags = player.getData(dragonrelics.ModContent.AURA).flags();
        if ((flags & Aura.FRENZY) != 0) level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY(0.6), player.getZ(), 12, 0.4, 0.6, 0.4, 0);
    }

    private static void repair(LivingEntity player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isDamaged() && !player.isUsingItem()) stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    // ---- those that fight at the side of the player

    private static void spirits(ServerLevel level, LivingEntity player, Worn worn, Memory memory) {
        if (player.tickCount % 60 == 0) for (DragonElement element : DragonElement.values())
            if (worn.pieces(element) >= 4) strike(level, player, 10, 4, element, Power.color(element), Power.core(element), 0.4F);
        if (memory.souls > 0 && player.tickCount % Math.max(8, 40 / memory.souls) == 0) strike(level, player, 9, Relic.SOUL_LANTERN.a(player), null, 0x38E0C8, 0xE8FFF8, 0.3F);
        if (memory.swords > 0 && player.tickCount % Math.max(6, 30 / memory.swords) == 0) strike(level, player, 9, Relic.DREAD_CROWN.b(player), DragonElement.ICE, 0x58C8FF, 0xF0FCFF, 0.55F);
    }

    private static void strike(ServerLevel level, LivingEntity player, double range, float damage, @Nullable DragonElement element, int color, int core, float size) {
        LivingEntity foe = Power.nearestFoe(player, player.position(), range);
        if (foe == null) return;
        int time = 3 + (int) (player.distanceTo(foe) / 2);
        Vec3 from = Power.middle(player).add(level.getRandom().nextGaussian() * 0.5, 0.8, level.getRandom().nextGaussian() * 0.5);
        Power.fx(level, FxKind.SHOT, color, core, element, from, Power.middle(foe), size, time, null);
        Power.sound(level, from, SoundEvents.ILLUSIONER_CAST_SPELL, 0.35F, 1.7F);
        Power.later(level, time, () -> {
            if (foe.isAlive()) Power.hurt(player, foe, element, damage);
        });
    }
}
