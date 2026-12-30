package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.Relic;
import dragonrelics.network.FxKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

import java.util.Set;

/** Jumping, falling, climbing and walking where nobody else can. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Movement {
    private static final boolean SKILLS = ModList.get().isLoaded("dragon_skills");

    private Movement() {
    }

    // ---- asked by the mixins, on both sides

    public static boolean standsOn(Player player, FluidState fluid) {
        if (player.isCrouching() || player.isInWater() || player.isInLava()) return false;
        return fluid.is(FluidTags.WATER) && Relic.WATER_STRIDERS.on(player) || fluid.is(FluidTags.LAVA) && Relic.EMBER_BOOTS.on(player);
    }

    public static boolean climbs(Player player) {
        return player.horizontalCollision && !player.onGround() && !player.isInWater() && !player.isFallFlying() && Relic.SPIDER_CAPE.on(player);
    }

    /** Jumps in the air that the cape gives, besides the one of the skill tree. */
    public static int airJumps(Player player) {
        return (int) Relic.AMPHITHERE_CAPE.a(player);
    }

    /** Whether the first jump in the air belongs to Path of the Dragon. */
    public static boolean skillJump(Player player) {
        return SKILLS && Skills.doubleJump(player);
    }

    /** What is left of the wait of a relic for whoever has learnt to talk to them, in Path of the Dragon. */
    public static float relicTongue(LivingEntity who) {
        return SKILLS && who instanceof Player player ? 1 - Skills.relicTongue(player) : 1;
    }

    /** Apart, so that it is only loaded with that mod. */
    private static final class Skills {
        static float relicTongue(Player player) {
            return dragonskills.Skill.RELIC_TONGUE.percent(player);
        }

        static boolean doubleJump(Player player) {
            return dragonskills.Skill.DOUBLE_JUMP.has(player);
        }
    }

    /** The client jumped by itself; the server only makes it count. */
    public static void airJump(ServerPlayer player) {
        Memory memory = Memory.of(player);
        if (memory.airJumps >= airJumps(player) || player.onGround() || player.isPassenger() || player.isFallFlying()) return;
        memory.airJumps++;
        player.resetFallDistance();
        Power.fx(player.level(), FxKind.SHOCKWAVE, 0x5EDCC0, 0xFFF3B0, DragonElement.WIND, player.position(), player.position(), 1.6F, 12, null);
        Power.sound(player.level(), player.position(), SoundEvents.ENDER_DRAGON_FLAP, 0.5F, 1.7F);
    }

    // ---- falling

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity player = event.getEntity();
        if (!dragonrelics.Guests.wears(player) || !(player.level() instanceof ServerLevel level)) return;
        float less = Relic.HIPPOGRYPH_CAPE.a(player) + Relic.WIND_NECKLACE.a(player) + (Relic.QUAKE_BOOTS.on(player) ? 0.5F : 0);
        if (less > 0) event.setDamageMultiplier(event.getDamageMultiplier() * Math.max(0, 1 - less));
        if (Relic.QUAKE_BOOTS.on(player) && event.getDistance() >= 3) {
            float strength = (float) Math.min(2, 0.7 + event.getDistance() / 15), radius = 2.5F + strength * 1.5F;
            Power.fx(level, FxKind.SHOCKWAVE, DragonElement.EARTH, player.position(), player.position(), radius, 14, null);
            Power.fx(level, FxKind.SPIKES, DragonElement.EARTH, player.position(), player.position(), radius * 0.6F, 16, null);
            Power.sound(level, player.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.8F);
            for (LivingEntity near : Power.targets(player, player.position(), radius)) {
                Power.hurt(player, near, DragonElement.EARTH, Relic.QUAKE_BOOTS.a(player) * strength);
                Power.push(near, player.position(), 0.5, 0.35);
            }
        }
    }

    /** The ring brings whoever falls out of the world back to where they stood. */
    static boolean saveFromVoid(ServerLevel level, ServerPlayer player) {
        Memory memory = Memory.of(player);
        if (!Relic.VOID_RING.on(player) || !Cooldowns.ready(player, Relic.VOID_RING) || memory.safe == null || memory.safeLevel != level.dimension()) return false;
        Cooldowns.start(player, Relic.VOID_RING);
        Vec3 from = player.position(), to = memory.safe;
        player.teleportTo(level, to.x, to.y, to.z, Set.of(), player.getYRot(), player.getXRot(), true);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60));
        Power.fx(level, FxKind.BLINK, 0x7A2BD6, 0xE9C8FF, null, from, to, 1.5F, 20, player);
        Power.sound(level, to, SoundEvents.PLAYER_TELEPORT, 1, 0.6F);
        return true;
    }

    // ---- being noticed

    @SubscribeEvent
    public static void onVibration(VanillaGameEvent event) {
        if (event.getCause() instanceof Player player && Relic.SILENT_BOOTS.on(player) && (event.getVanillaEvent().is(GameEvent.STEP) || event.getVanillaEvent().is(GameEvent.HIT_GROUND) || event.getVanillaEvent().is(GameEvent.SWIM)))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onSight(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity player = event.getEntity();
        if (!dragonrelics.Guests.wears(player)) return;
        if (Relic.SILENT_BOOTS.on(player)) event.modifyVisibility(1 - Relic.SILENT_BOOTS.a(player));
        if (Memory.of(player).shadowed) event.modifyVisibility(0.05);
    }

    @SubscribeEvent
    public static void onTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof LivingEntity player && dragonrelics.Guests.wears(player) && Memory.of(player).shadowed && event.getEntity().distanceTo(player) > 2) event.setCanceled(true);
    }
}
