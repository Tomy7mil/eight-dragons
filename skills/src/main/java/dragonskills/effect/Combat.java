package dragonskills.effect;

import com.iafenvoy.iceandfire.element.DragonArmorSet;
import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jspecify.annotations.Nullable;

/** Everything that changes a hit, given or taken, for every path. Factors multiply. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class Combat {
    public static final TagKey<Item> TWO_HANDED = tag("two_handed"), LIGHT = tag("light_weapons"), THROWN = tag("thrown_weapons");
    private static final int LAST_STAND_WAIT = 6000;
    /** of the damage always arrives, whatever has been learnt */
    private static final float LEAST = 0.3F;

    private Combat() {
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, DragonSkills.id(name));
    }

    /** Dragonbone and dragonsteel of any element and mod: they all say so in their name. */
    static boolean ofDragon(ItemStack weapon) {
        String name = BuiltInRegistries.ITEM.getKey(weapon.getItem()).getPath();
        return name.contains("dragonsteel") || name.contains("dragonbone") || name.contains("dragon_bone");
    }

    static boolean isSpell(DamageSource source) {
        return source.typeHolder().unwrapKey().filter(k -> k.identifier().getNamespace().equals("dragon_grimoires")).isPresent();
    }

    /** The owner of a tamed creature, if it is a player who is around. */
    @Nullable
    static ServerPlayer owner(@Nullable Entity entity) {
        return entity instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer player && player != entity ? player : null;
    }

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)) return;
        DamageSource source = event.getSource();
        // the elemental part of a hit already went through here with the rest of it
        if (source.is(IafDamageTypes.BONUS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        // the breath of a ridden dragon counts as an attack of the rider: here it is one of the dragon
        Entity attacker = source.getDirectEntity() instanceof DragonBaseEntity dragon ? dragon : source.getEntity();
        if (attacker == target) return;
        float factor = 1;
        ServerPlayer owner = owner(attacker);
        if (attacker instanceof ServerPlayer player) {
            factor *= soft(given(level, player, target, source) * Ways.given(level, player, target, source));
            float pierced = ArcherWay.pierces(player, source);
            if (pierced > 0) event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, less) -> less * (1 - pierced));
            Memory.of(player).foughtAt = level.getGameTime();
        } else if (owner != null) factor *= TamerSkills.given(owner, (LivingEntity) attacker, source) * ArcherSkills.marked(owner, target) * TamerWay.pet(owner, (LivingEntity) attacker);
        if (attacker instanceof LivingEntity ally) factor *= CharismaWay.focused(ally, target);
        factor *= Ways.guarded(target, source);

        if (target instanceof ServerPlayer player) {
            if (RogueWay.dashedBy(player, source, level.getGameTime()) || attacker instanceof LivingEntity && RogueSkills.evade(level, player)) {
                event.setCanceled(true);
                return;
            }
            factor *= Math.max(LEAST, taken(player, attacker, source) * Ways.taken(player, attacker));
            if (attacker != null) Memory.of(player).foughtAt = level.getGameTime();
        } else if (owner(target) instanceof ServerPlayer friend) factor *= 1 - Skill.THICK_SCALES.percent(friend);
        if (factor != 1) event.setAmount(event.getAmount() * factor);
    }

    /** With a full tree everything together would be too much: beyond twice the damage only half of the rest counts. */
    private static float soft(float factor) {
        return factor <= 2 ? factor : 2 + (factor - 2) / 2;
    }

    private static float given(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        float factor = ArcherSkills.marked(player, target) * SocialSkills.given(player);
        if (TamerSkills.soulmate(player) != null) factor *= 1 + Skill.DRAGON_SOUL.percent(player);
        if (target instanceof DragonBaseEntity) factor *= 1 + Skill.DRAGON_SLAYER.percent(player);
        if (target.getHealth() < target.getMaxHealth() * 0.3F) factor *= 1 + Skill.EXECUTION.percent(player);
        if (target.getHealth() >= target.getMaxHealth()) factor *= 1 + Skill.FIRST_BLOOD.percent(player);
        if (Skill.DEEP_STRENGTH.has(player) && MinerSkills.underground(player)) factor *= 1 + Skill.DEEP_STRENGTH.percent(player);
        if (player.getFoodData().getFoodLevel() >= 18) factor *= 1 + Skill.FULL_HEART.percent(player);
        if (isSpell(source)) return factor * (MageSkills.overflows(player) ? 1 + Skill.OVERFLOW.percent(player) : 1);
        Memory memory = Memory.of(player);
        if (memory.shieldUntil > level.getGameTime()) {
            factor *= 1 + Skill.SHIELD_WALL.second(player);
            memory.shieldUntil = 0;
        }
        if (memory.furyUntil > level.getGameTime()) factor *= 1 + memory.fury * Skill.FURY.percent(player);
        ItemStack weapon = source.getWeaponItem();
        if (weapon != null) {
            if (ofDragon(weapon)) factor *= 1 + Skill.DRAGON_EDGE.percent(player);
            if (weapon.has(DragonSkills.FORGED_BY)) factor *= 1 + SmithSkills.LEGEND_DAMAGE;
            if (weapon.is(TWO_HANDED)) factor *= 1 + Skill.GIANT_ARMS.percent(player);
            if (weapon.is(LIGHT) || weapon.is(THROWN)) factor *= 1 + Skill.THROWN_EDGE.percent(player);
        }
        if (source.is(DamageTypeTags.IS_PROJECTILE) && (weapon == null || !weapon.is(THROWN))) factor *= ArcherSkills.given(level, player, target, source);
        else if (source.isDirect()) factor *= RogueSkills.given(level, player, target);
        return factor;
    }

    private static float taken(ServerPlayer player, @Nullable Entity attacker, DamageSource source) {
        float factor = SocialSkills.taken(player);
        if (Skill.DEEP_STRENGTH.has(player) && MinerSkills.underground(player)) factor *= 1 - Skill.DEEP_STRENGTH.percent(player);
        if (attacker instanceof DragonBaseEntity) factor *= 1 - Skill.DRAGON_SLAYER.percent(player);
        if (attacker != null && DragonArmorSet.worn(player) != null && DragonElement.of(source) != null) factor *= 1 - Skill.SISTER_SCALES.percent(player);
        if (source.is(DamageTypeTags.IS_FIRE)) factor *= 1 - Skill.FORGE_SKIN.percent(player);
        if (attacker == null && (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CRAMMING)) || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypes.FALLING_BLOCK) || source.is(DamageTypes.FALLING_STALACTITE)) factor *= 1 - Skill.ROCK_BODY.percent(player);
        if (player.getVehicle() != null && owner(player.getVehicle()) == player) factor *= 1 - Skill.DRAGON_RIDER.percent(player);
        return factor;
    }

    /** After armour and everything else: what is about to be lost. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingDamageEvent.Pre event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        LivingEntity target = event.getEntity();
        if (event.getSource().getEntity() instanceof ServerPlayer killer && killer != target && RogueWay.assassinates(killer, target, event.getSource())) {
            event.setNewDamage(target.getHealth() + target.getAbsorptionAmount() + 1);
            Ways.sparks(level, ParticleTypes.DAMAGE_INDICATOR, target, 14);
        }
        if (target instanceof ServerPlayer player) {
            if (Skill.MANA_SHIELD.has(player)) event.setNewDamage(event.getNewDamage() - MageSkills.shield(player, event.getNewDamage() * Skill.MANA_SHIELD.percent(player)));
            Memory memory = Memory.of(player);
            long now = level.getGameTime();
            if (Skill.LAST_STAND.has(player) && event.getNewDamage() >= player.getHealth() + player.getAbsorptionAmount() && now - memory.lastStandAt >= LAST_STAND_WAIT) {
                memory.lastStandAt = now;
                event.setNewDamage(0);
                lastStand(level, player);
            }
        } else if (target instanceof DragonBaseEntity dragon && owner(target) instanceof ServerPlayer owner && event.getNewDamage() >= dragon.getHealth() && TamerSkills.save(level, owner, dragon))
            event.setNewDamage(0);
        if (event.getNewDamage() >= target.getHealth() + target.getAbsorptionAmount() && CharismaWay.saves(level, target)) event.setNewDamage(0);
    }

    private static void lastStand(ServerLevel level, ServerPlayer player) {
        player.setHealth(player.getMaxHealth() * Skill.LAST_STAND.percent(player));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 2));
        level.playSound(null, player, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1, 1.2F);
        level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(0.5), player.getZ(), 80, 0.6, 0.8, 0.6, 0.25);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6), e -> e != player && owner(e) != player && e.isAlive())) {
            Vec3 away = near.position().subtract(player.position()).normalize();
            near.push(away.x * 1.4, 0.45, away.z * 1.4);
            near.syncVelocity = true;
        }
    }

    @SubscribeEvent
    public static void afterHit(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(event.getEntity().level() instanceof ServerLevel level) || !(source.getEntity() instanceof ServerPlayer player) || event.getInflictedDamage() <= 0) return;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) ArcherSkills.afterHit(level, player, event.getEntity(), source);
        else if (source.isDirect()) RogueSkills.afterHit(player, event.getEntity(), source);
        if (source.isDirect() && !Ways.aside && Skill.LIFESTEAL.has(player)) player.heal(event.getInflictedDamage() * Skill.LIFESTEAL.percent(player));
        // what a skill does on the side sets off nothing more
        if (source.is(IafDamageTypes.BONUS) || event.getEntity() == player) return;
        LivingEntity target = event.getEntity();
        Memory memory = Memory.of(player);
        long now = level.getGameTime();
        memory.prey = target.getUUID();
        memory.preyAt = now;
        Ways.Blow blow = Ways.Blow.of(source);
        MageWay.afterHit(level, player, target, source, blow, memory, now);
        if (blow == Ways.Blow.SHOT) ArcherWay.afterHit(level, player, target, source, event.getInflictedDamage());
        if (blow != Ways.Blow.MELEE) return;
        WarriorWay.afterHit(level, player, target, source, event.getInflictedDamage(), memory, now);
        SmithWay.afterHit(level, player, target, source, memory);
    }

    /** What happens to somebody who has been hurt and goes on. */
    @SubscribeEvent
    public static void onWound(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        DamageSource source = event.getSource();
        if (!(hurt.level() instanceof ServerLevel level) || event.getInflictedDamage() <= 0 || !hurt.isAlive()) return;
        long now = level.getGameTime();
        if (hurt instanceof ServerPlayer player) {
            Memory memory = Memory.of(player);
            boolean foe = source.getEntity() != null && source.getEntity() != player;
            if (foe) {
                MageWay.hurt(player);
                SmithWay.hurt(level, player, source);
            }
            WarriorWay.hurt(level, player, foe, memory, now);
            RogueWay.escape(level, player, memory, now);
            TamerWay.call(level, player, source, memory, now);
        }
        CharismaWay.cover(level, hurt, now);
    }

    /** A shield that hits back. */
    @SubscribeEvent
    public static void onBlock(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getBlocked() || event.getBlockedDamage() <= 0 || !Skill.SHIELD_WALL.has(player) || event.getDamageSource().is(net.minecraft.world.damagesource.DamageTypes.THORNS)) return;
        if (event.getDamageSource().getEntity() instanceof LivingEntity foe && foe != player && event.getDamageSource().isDirect() && foe.distanceToSqr(player) < 36) {
            // it counts even right after a blow of the player
            foe.damageCooldownTime = Math.min(foe.damageCooldownTime, 10);
            foe.hurtServer(player.level(), player.damageSources().thorns(player), event.getBlockedDamage() * Skill.SHIELD_WALL.percent(player));
        }
        // after that, or what comes back would be the next blow
        Memory.of(player).shieldUntil = player.level().getGameTime() + 60;
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level && event.getSource().getEntity() instanceof LivingEntity pet && owner(pet) instanceof ServerPlayer owner && event.getEntity() != owner) TamerWay.hunted(level, owner, pet);
        if (!(event.getEntity().level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof ServerPlayer player) || event.getEntity() == player) return;
        if (Skill.FURY.has(player)) {
            Memory memory = Memory.of(player);
            memory.fury = memory.furyUntil > level.getGameTime() ? Math.min(5, memory.fury + 1) : 1;
            memory.furyUntil = level.getGameTime() + 160;
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY(0.6), player.getZ(), 6 * memory.fury, 0.35, 0.5, 0.35, 0);
        }
        SocialSkills.inspire(player);
        if (isSpell(event.getSource())) {
            Progress.gain(player, "spell_kill", 1 + Math.min(10, event.getEntity().getMaxHealth() * 0.05F));
            if (Skill.ARCHMAGE.has(player)) MageSkills.refill(player);
            MageWay.killed(level, player, event.getEntity());
        } else if (event.getSource().is(DamageTypeTags.IS_PROJECTILE)) {
            ArcherWay.killed(player, level.getGameTime());
            double far = event.getEntity().distanceTo(player);
            if (far >= 25) Progress.gain(player, "far_shot", 1 + (float) far / 20);
            if (!event.getEntity().onGround() && !event.getEntity().isInWater()) Progress.gain(player, "sky_shot", 1.5F);
        } else if (event.getSource().isDirect()) WarriorWay.killed(player);
    }
}
