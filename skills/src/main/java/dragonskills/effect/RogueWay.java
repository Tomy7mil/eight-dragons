package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** The acrobat, who is seldom on the ground, and the assassin, who is seldom seen. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class RogueWay {
    private static final int SWOOP_WAIT = 100, SMOKE = 100, SMOKE_WAIT = 3600;

    private RogueWay() {
    }

    static float given(ServerPlayer player, LivingEntity target, Ways.Blow blow) {
        float sum = target.hasEffect(MobEffects.POISON) || target.hasEffect(MobEffects.WITHER) ? Skill.VENOM_LORE.second(player) : 0;
        if (blow != Ways.Blow.MELEE) return sum;
        if (player.getMainHandItem().is(Combat.LIGHT) && player.getOffhandItem().is(Combat.LIGHT)) sum += Skill.TWO_BLADES.percent(player);
        if (player.isSprinting()) sum += Skill.MOMENTUM.percent(player);
        return sum;
    }

    /** Down on somebody out of a jump in the air. */
    static float burst(ServerLevel level, ServerPlayer player, Ways.Blow blow, Memory memory, long now) {
        if (blow != Ways.Blow.MELEE || !Skill.SWOOP.has(player) || player.onGround() || memory.jumped + memory.walls == 0 || player.getKnownMovement().y >= 0 || !memory.may(Skill.SWOOP, now, SWOOP_WAIT)) return 1;
        player.resetFallDistance();
        Ways.sparks(level, ParticleTypes.CLOUD, player, 12);
        level.playSound(null, player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1, 1.3F);
        return 1 + Skill.SWOOP.percent(player);
    }

    static void evaded(ServerPlayer player) {
        if (!Skill.SLIPPERY.has(player)) return;
        player.removeEffect(MobEffects.SLOWNESS);
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20 * Math.round(Skill.SLIPPERY.value(player)), 1, false, false, true));
    }

    static int venom(ServerPlayer player, int ticks) {
        return Math.round(ticks * (1 + Skill.VENOM_LORE.percent(player)));
    }

    /** One clean blow. @return whether it is the last one */
    static boolean assassinates(ServerPlayer player, LivingEntity target, DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        return Skill.ASSASSIN.has(player) && Ways.Blow.of(source) == Ways.Blow.MELEE && weapon != null && weapon.is(Combat.LIGHT) && target instanceof Mob mob && mob.getTarget() != player && target.getMaxHealth() < 100
                && target.getHealth() < target.getMaxHealth() * Skill.ASSASSIN.percent(player) && RogueSkills.behind(player, target);
    }

    /** Gone, when it gets serious. */
    static void escape(ServerLevel level, ServerPlayer player, Memory memory, long now) {
        if (!Ways.inDanger(player) || !Skill.SMOKE_ESCAPE.has(player) || !memory.may(Skill.SMOKE_ESCAPE, now, SMOKE_WAIT)) return;
        memory.last(Skill.SMOKE_ESCAPE, now + SMOKE);
        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, SMOKE, 0, true, false, true));
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, SMOKE, 1, true, false, true));
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY(0.5), player.getZ(), 40, 0.8, 0.8, 0.8, 0.02);
        level.playSound(null, player, SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.8F, 0.9F);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32), m -> m.getTarget() == player)) mob.setTarget(null);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && Memory.of(player).on(Skill.SMOKE_ESCAPE, player.level().getGameTime()) && event.getEntity().distanceTo(player) > 3) event.setCanceled(true);
    }

    static void tick(ServerLevel level, ServerPlayer player, Memory memory, long now) {
        if (player.onGround() || player.isInWater() || player.onClimbable()) memory.walls = 0;
        BlockPos pos = player.blockPosition();
        boolean night = Skill.NIGHT_WALKER.has(player) && (level.isDarkOutside() && level.canSeeSky(pos) || level.getMaxLocalRawBrightness(pos) <= 5);
        Ways.lend(player, Attributes.MOVEMENT_SPEED, Skill.NIGHT_WALKER, night ? Skill.NIGHT_WALKER.percent(player) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    // ---- the dash

    /** how many ticks it lasts, and for how many blows and arrows miss: one that has been seen coming, and no more */
    public static final int DASH = 5, DASH_SAFE = 8;

    /** Whether somebody has the ground, or at least the air, for it. The client asks before it moves, and the server before it counts. */
    public static boolean dashes(net.minecraft.world.entity.player.Player player) {
        return Skill.DASH.has(player) && player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isFallFlying() && !player.isSleeping() && !player.isInWater() && !player.isInLava() && !player.onClimbable();
    }

    public static int dashWait(net.minecraft.world.entity.player.Player player) {
        return Math.round(Skill.DASH.second(player) * 100 * 20);
    }

    /** The client is on its way already; this is what the others see of it, and why a blow goes past. */
    public static void dash(ServerPlayer player, float yaw) {
        ServerLevel level = player.level();
        Memory memory = Memory.of(player);
        long now = level.getGameTime();
        // a message may be some ticks early or late
        if (!Float.isFinite(yaw) || !dashes(player) || !memory.may(Skill.DASH, now, dashWait(player) - 5)) return;
        memory.last(Skill.DASH, now + DASH_SAFE);
        player.causeFoodExhaustion(0.5F);
        Vec3 way = Vec3.directionFromRotation(0, yaw);
        for (int i = 0; i < 9; i++) level.sendParticles(ParticleTypes.CLOUD, player.getX() - way.x * i * 0.08, player.getY() + 0.15 + i % 3 * 0.55, player.getZ() - way.z * i * 0.08, 0, -way.x, 0.02, -way.z, 0.16);
        level.playSound(null, player, SoundEvents.BREEZE_SLIDE, SoundSource.PLAYERS, 0.7F, 1.7F);
    }

    /** What strikes or flies at somebody in the middle of it misses. What burns, bursts or falls does not. */
    static boolean dashedBy(ServerPlayer player, DamageSource source, long now) {
        if (!Memory.of(player).on(Skill.DASH, now) || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION) || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (!(source.getDirectEntity() instanceof LivingEntity) && !source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) return false;
        evaded(player);
        return true;
    }

    /** Off a wall: the client has jumped already, this makes it count for falling and for the others. */
    public static void wallJump(ServerPlayer player) {
        Memory memory = Memory.of(player);
        if (memory.walls >= Math.round(Skill.WALL_JUMP.value(player)) || player.onGround() || player.isPassenger() || player.isFallFlying() || player.level().noCollision(player, player.getBoundingBox().inflate(0.4, 0, 0.4))) return;
        memory.walls++;
        player.resetFallDistance();
        player.level().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.3), player.getZ(), 8, 0.25, 0.1, 0.25, 0.03);
        player.level().playSound(null, player, SoundEvents.BREEZE_SLIDE, SoundSource.PLAYERS, 0.8F, 1.3F);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Memory.of(player).walls = 0;
    }

    /** Steps that nobody hears, not even what lives in the deep. */
    @SubscribeEvent
    public static void onStep(VanillaGameEvent event) {
        if (event.getCause() instanceof ServerPlayer player && !player.isSprinting() && event.getVanillaEvent().is(GameEvent.STEP.unwrapKey().orElseThrow()) && Skill.CAT_PAWS.has(player)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !(dead instanceof Enemy)) return;
        boolean purse = dead.is(EntityTypeTags.ILLAGER) || dead.is(EntityTypeTags.RAIDERS) || dead instanceof AbstractPiglin || BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()).getNamespace().equals("dragon_realms");
        if (purse && Skill.CUTPURSE.roll(player)) event.getDrops().add(new ItemEntity(dead.level(), dead.getX(), dead.getY(), dead.getZ(), new ItemStack(Items.EMERALD, 1 + player.getRandom().nextInt(3))));
    }
}
