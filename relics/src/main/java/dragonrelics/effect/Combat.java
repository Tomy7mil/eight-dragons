package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import dragonrelics.Affix;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.Guests;
import dragonrelics.Relic;
import dragonrelics.Worn;
import dragonrelics.network.FxKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/** What relics do to hits, given and taken. The bonuses of all of them add up, with a limit, so that no collection of relics turns a boss into a rabbit. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Combat {
    private static final float MOST_DAMAGE = 0.60F, MOST_ARMOR = 0.40F, MOST_LEECH = 0.12F, LEECH_PER_HIT = 4;
    private static final String EXTRA_ARROW = DragonRelics.ID + ":extra";

    /** Wounds of the dragon claws. */
    private static final class Wound {
        int stacks;
        long until;
        java.util.UUID by;
    }

    private record Mark(java.util.UUID hunter, long until, float bonus) {
    }

    private static final Map<LivingEntity, Wound> WOUNDS = new WeakHashMap<>();
    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();

    private Combat() {
    }

    static boolean isDual(LivingEntity entity) {
        return isWeapon(entity.getMainHandItem()) && isWeapon(entity.getOffhandItem());
    }

    private static boolean isWeapon(ItemStack stack) {
        return !stack.isEmpty() && stack.getAttributeModifiers().modifiers().stream().anyMatch(m -> m.attribute().equals(Attributes.ATTACK_DAMAGE)) && !stack.is(Power.TWO_HANDED);
    }

    private static boolean skips(DamageSource source) {
        return source.is(IafDamageTypes.BONUS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // ---- how strong a hit is

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (!(target.level() instanceof ServerLevel level)) return;
        if (target instanceof ServerPlayer player && source.is(DamageTypes.FELL_OUT_OF_WORLD) && Movement.saveFromVoid(level, player)) {
            event.setCanceled(true);
            return;
        }
        if (skips(source)) return;
        // the breath of a ridden dragon belongs to its rider: here it is one of the dragon
        Entity attacker = source.getDirectEntity() instanceof DragonBaseEntity dragon ? dragon : source.getEntity();
        if (attacker != target && !source.is(Power.RELIC)) {
            float bonus = attacker instanceof LivingEntity player && Guests.wears(player) ? given(level, player, target, source) + (Power.owner(player) instanceof ServerPlayer owner ? givenByPet(owner, player) : 0) : attacker instanceof LivingEntity pet && Power.owner(pet) instanceof ServerPlayer owner ? givenByPet(owner, pet) : 0;
            float extra = attacker instanceof LivingEntity player && Guests.wears(player) ? extra(level, player, target, source) : 0;
            if (bonus > 0 || extra > 0) event.setAmount(event.getAmount() * (1 + Math.min(MOST_DAMAGE, bonus)) + extra);
        }
        if (Guests.wears(target)) {
            LivingEntity player = target;
            if (attacker instanceof LivingEntity && Relic.WIND_BRACELET.on(player) && source.isDirect() && level.getRandom().nextFloat() < Relic.WIND_BRACELET.a(player)) {
                event.setCanceled(true);
                dodge(level, player);
                return;
            }
            event.setAmount(event.getAmount() * (1 - Math.min(MOST_ARMOR, spared(level, player, source))));
        } else if (target.getVehicle() == null && target.getControllingPassenger() instanceof ServerPlayer rider && Power.owner(target) == rider)
            event.setAmount(event.getAmount() * (1 - Relic.RIDER_RING.a(rider)));
    }

    private static float given(ServerLevel level, LivingEntity player, LivingEntity target, DamageSource source) {
        Worn worn = Worn.of(player);
        Memory memory = Memory.of(player);
        long now = level.getGameTime();
        float bonus = marked(player, target);
        for (DragonElement element : DragonElement.values())
            if (worn.pieces(element) >= 2 && DragonElement.of(target) instanceof DragonElement its && element.strengths().contains(its)) {
                bonus += 0.10F;
                break;
            }
        if (worn.isEmpty()) return bonus;
        if (target.isOnFire()) bonus += Relic.FIRE_BRACELET.a(player);
        if (Power.isChilled(target)) bonus += Relic.ICE_NECKLACE.a(player);
        if (Power.isWet(target)) bonus += Relic.WATER_RING.a(player);
        if (player.isInWater()) bonus += Relic.SERPENT_BELT.a(player);
        if (target instanceof DragonBaseEntity) bonus += Relic.DRAGON_EYE.a(player) + worn.affix(Affix.Kind.DRAGONBANE);
        bonus += Relic.BERSERK_BRACELET.a(player) * (1 - player.getHealth() / player.getMaxHealth());
        if (Relic.DRAGON_CROWN.on(player)) bonus += Relic.DRAGON_CROWN.b(player) * Math.min(4, Power.friends(player, player.position(), 24).stream().filter(e -> Power.owner(e) == player).count());
        if (memory.frenzyUntil > now) bonus += Relic.BLOOD_VIAL.a(player);
        if (source.is(DamageTypeTags.IS_PROJECTILE)) bonus += Relic.HAWK_RING.b(player) * Math.clamp((player.distanceTo(target) - 8) / 24, 0F, 1F);
        if (isMelee(source, player)) {
            if (player.getMainHandItem().is(Power.TWO_HANDED)) bonus += Relic.TITAN_SEAL.a(player);
            if (behind(player, target)) bonus += Relic.SHADOW_RING.b(player);
            if (Relic.EARTH_BRACELET.on(player) && Cooldowns.ready(player, Relic.EARTH_BRACELET)) {
                Cooldowns.start(player, Relic.EARTH_BRACELET);
                bonus += Relic.EARTH_BRACELET.a(player);
                Power.fx(level, FxKind.SPIKES, DragonElement.EARTH, target.position(), target.position(), 1.2F, 14, null);
                Power.sound(level, target.position(), Power.breaking(SoundEvents.AMETHYST_BLOCK), 1, 0.7F);
            }
        }
        if (memory.shadowed && (isMelee(source, player) || source.is(DamageTypeTags.IS_PROJECTILE))) {
            bonus += Relic.SHADOW_CAPE.b(player);
            Actives.leaveShadow(player);
        }
        return bonus;
    }

    /** Damage on top that does not grow with the weapon. */
    private static float extra(ServerLevel level, LivingEntity player, LivingEntity target, DamageSource source) {
        if (!isMelee(source, player)) return 0;
        Memory memory = Memory.of(player);
        float extra = player.getMainHandItem().isEmpty() ? Relic.STONE_FISTS.a(player) : 0;
        if (memory.charged && Relic.LIGHTNING_NECKLACE.on(player)) {
            memory.charged = false;
            memory.sprint = 0;
            extra += Relic.LIGHTNING_NECKLACE.a(player);
            Vec3 at = target.position();
            Power.fx(level, FxKind.BOLT, DragonElement.LIGHTNING, at.add(0, 9, 0), at, 0.5F, 9, null);
            Power.fx(level, FxKind.SHOCKWAVE, DragonElement.LIGHTNING, at, at, 2.5F, 10, null);
            Power.sound(level, at, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.8F, 1.5F);
        }
        return extra;
    }

    private static float givenByPet(ServerPlayer owner, LivingEntity pet) {
        float bonus = Relic.DRAGON_CROWN.a(owner);
        if (pet.getControllingPassenger() == owner) bonus += Relic.RIDER_RING.b(owner);
        return bonus;
    }

    private static float spared(ServerLevel level, LivingEntity player, DamageSource source) {
        Worn worn = Worn.of(player);
        if (worn.isEmpty()) return 0;
        float spared = 0;
        DragonElement element = DragonElement.of(source);
        if (element == null && source.is(DamageTypeTags.IS_FIRE)) element = DragonElement.FIRE;
        if (element == null && source.is(DamageTypeTags.IS_FREEZING)) element = DragonElement.ICE;
        if (element == null && source.is(DamageTypeTags.IS_LIGHTNING)) element = DragonElement.LIGHTNING;
        if (element != null) for (DragonElement own : DragonElement.values())
            if (worn.pieces(own) >= 3 && (own == element || own.strengths().contains(element))) {
                spared += 0.20F;
                break;
            }
        if (element != null || source.getEntity() instanceof DragonBaseEntity) spared += Relic.DRAGON_HEART.a(player);
        if (element != null && source.getDirectEntity() instanceof DragonBaseEntity) spared += Relic.DRAGON_MANTLE.b(player);
        if (source.is(DamageTypeTags.IS_PROJECTILE)) spared += Relic.TROLL_CAPE.a(player);
        if (source.is(DamageTypeTags.IS_FIRE)) spared += Relic.FORGE_GLOVES.a(player);
        if (Memory.of(player).still >= Passives.STONE_STILL && !source.is(DamageTypeTags.IS_FALL)) spared += Relic.EARTH_NECKLACE.a(player);
        return spared;
    }

    private static void dodge(ServerLevel level, LivingEntity player) {
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 1, false, false, true));
        Power.fx(level, FxKind.BURST, DragonElement.WIND, Power.middle(player), Power.middle(player), 1.6F, 10, player);
        Power.sound(level, player.position(), SoundEvents.BREEZE_DEFLECT, 0.7F, 1.4F);
    }

    static boolean isMelee(DamageSource source, LivingEntity player) {
        return source.getDirectEntity() == player && (source.is(DamageTypes.PLAYER_ATTACK) || source.is(DamageTypes.MACE_SMASH) || source.is(DamageTypes.MOB_ATTACK));
    }

    static boolean behind(LivingEntity player, LivingEntity target) {
        Vec3 facing = Vec3.directionFromRotation(0, target.getYRot()), to = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
        return facing.dot(to) > 0.45;
    }

    static void mark(LivingEntity player, LivingEntity target, int ticks) {
        MARKS.put(target, new Mark(player.getUUID(), target.level().getGameTime() + ticks, Relic.CYCLOPS_EYE.a(player)));
    }

    private static float marked(LivingEntity player, LivingEntity target) {
        Mark mark = MARKS.get(target);
        return mark != null && mark.until > target.level().getGameTime() && mark.hunter.equals(player.getUUID()) ? mark.bonus : 0;
    }

    @SubscribeEvent
    public static void onCritical(CriticalHitEvent event) {
        if (!event.isCriticalHit() || !(event.getEntity() instanceof ServerPlayer player)) return;
        float bonus = Relic.FANG_NECKLACE.a(player) + (isDual(player) ? Relic.DUELIST_GLOVES.a(player) : 0);
        if (bonus > 0) event.setDamageMultiplier(event.getDamageMultiplier() + bonus);
    }

    // ---- what is about to be lost, after armour and all the rest

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHurt(LivingDamageEvent.Pre event) {
        LivingEntity player = event.getEntity();
        if (!Guests.wears(player) || !(player.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || Worn.of(player).isEmpty()) return;
        float damage = event.getNewDamage();
        if (Relic.WATER_BRACELET.on(player) && damage >= 1 && Cooldowns.ready(player, Relic.WATER_BRACELET)) {
            Cooldowns.start(player, Relic.WATER_BRACELET);
            damage -= Relic.WATER_BRACELET.a(player);
            Power.fx(level, FxKind.BURST, DragonElement.WATER, Power.middle(player), Power.middle(player), 2, 12, player);
            Power.sound(level, player.position(), SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 2, 0.7F);
        }
        if (Relic.MANA_PENDANT.on(player) && damage > 0 && player instanceof ServerPlayer caster) {
            float taken = Mana.shield(caster, damage * Relic.MANA_PENDANT.a(player));
            damage -= taken;
            if (taken > 0) Power.fx(level, FxKind.SHIELD, 0x5A7BFF, 0xD8E4FF, null, Power.middle(player), Power.middle(player), 1, 10, player);
        }
        if (Relic.SOUL_GEM.on(player) && damage >= 1 && player instanceof ServerPlayer rider) {
            DragonBaseEntity dragon = Passives.dragon(rider, 24);
            if (dragon != null && dragon.getHealth() > dragon.getMaxHealth() * 0.2F) {
                float taken = damage * Relic.SOUL_GEM.a(player);
                damage -= taken;
                dragon.setHealth(dragon.getHealth() - taken);
                Power.fx(level, FxKind.CHAIN, 0xFF4E8A, 0xFFD8E8, null, Power.middle(player), Power.middle(dragon), 0.6F, 12, player);
            }
        }
        event.setNewDamage(Math.max(0, damage));
    }

    // ---- what follows a hit

    @SubscribeEvent
    public static void afterHit(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || skips(source) || source.is(Power.RELIC)) return;
        if (Guests.wears(target) && target.isAlive() && !Worn.of(target).isEmpty()) wasHit(level, target, source, event.getOriginalDamage());
        if (!(source.getEntity() instanceof LivingEntity player) || !Guests.wears(player) || player == target || event.getInflictedDamage() <= 0 || Worn.of(player).isEmpty()) return;
        boolean melee = isMelee(source, player), arrow = source.getDirectEntity() instanceof AbstractArrow;
        if (!melee && !arrow) return;
        Memory memory = Memory.of(player);
        leech(player, memory, event.getInflictedDamage(), level.getGameTime());
        // the sweep of a sword hits many at once, and that is one hit
        boolean first = memory.hitAt != level.getGameTime();
        memory.hitAt = level.getGameTime();
        if (first) memory.hits++;
        memory.targetHits = memory.target == target.getId() ? memory.targetHits + 1 : 1;
        if (first) memory.target = target.getId();

        if (Relic.FIRE_BRACELET.on(player)) target.igniteForSeconds(3);
        if (Relic.WATER_RING.on(player)) Power.afflict(player, target, DragonElement.WATER, 4);
        if (chance(level, Relic.PLANT_RING.a(player))) {
            Power.afflict(player, target, DragonElement.PLANT, 2);
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), player);
            Power.fx(level, FxKind.SPIKES, DragonElement.PLANT, target.position(), target.position(), 1, 24, null);
            Power.sound(level, target.position(), Power.breaking(SoundEvents.CAVE_VINES), 1.5F, 0.7F);
        }
        if (chance(level, Relic.WIND_RING.a(player))) {
            Power.afflict(player, target, DragonElement.WIND, 3);
            Power.push(target, player.position(), 0.2, Power.isStrong(target) ? 0.25 : 0.75);
            Power.fx(level, FxKind.BURST, DragonElement.WIND, target.position(), target.position(), 1.5F, 14, target);
            Power.sound(level, target.position(), SoundEvents.BREEZE_JUMP, 0.8F, 1.2F);
        }
        if (first && target.getId() == memory.target && memory.targetHits % 4 == 0 && Relic.ICE_BRACELET.on(player)) {
            Power.afflict(player, target, DragonElement.ICE, 1.5F);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Power.hold(target, 1.5F), 5, false, false), player);
            bonusHit(level, player, target, DragonElement.ICE, Relic.ICE_BRACELET.a(player));
            Power.fx(level, FxKind.SPIKES, DragonElement.ICE, target.position(), target.position(), 1.3F, 24, null);
            Power.sound(level, target.position(), Power.breaking(SoundEvents.GLASS), 0.9F, 1.3F);
        }
        if (Relic.DRAGON_CLAWS.on(player) && melee) wound(player, target);
        if (Relic.THIEF_GLOVES.on(player) && melee) Bounty.steal(level, player, target);
        if (first) streaks(level, player, memory, target, melee);
    }

    private static boolean chance(ServerLevel level, float chance) {
        return chance > 0 && level.getRandom().nextFloat() < chance;
    }

    private static void leech(LivingEntity player, Memory memory, float damage, long now) {
        float share = Relic.BLOOD_RING.a(player) + Worn.of(player).affix(Affix.Kind.LEECH) + (memory.frenzyUntil > now ? Relic.BLOOD_VIAL.b(player) : 0);
        if (share > 0) player.heal(Math.min(LEECH_PER_HIT, damage * Math.min(MOST_LEECH, share)));
    }

    /** Extra damage of a relic right after a hit: the time in which a creature cannot be hurt again does not count. */
    private static void bonusHit(ServerLevel level, LivingEntity player, LivingEntity target, @Nullable DragonElement element, float damage) {
        if (target.isAlive()) Power.hurt(player, target, element, damage);
    }

    /** What happens every few hits. */
    private static void streaks(ServerLevel level, LivingEntity player, Memory memory, LivingEntity target, boolean melee) {
        int hits = memory.hits;
        Vec3 at = target.position();
        if (Relic.LIGHTNING_BRACELET.on(player)) {
            memory.quick = Math.min(5, memory.quick + 1);
            memory.quickUntil = level.getGameTime() + 80;
        }
        if (hits % 5 == 0 && Relic.FIRE_RING.on(player)) {
            Power.fx(level, FxKind.BURST, DragonElement.FIRE, Power.middle(target), Power.middle(target), 3, 16, null);
            Power.sound(level, at, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.6F, 1.4F);
            for (LivingEntity near : Power.targets(player, Power.middle(target), 3)) {
                near.igniteForSeconds(3);
                bonusHit(level, player, near, DragonElement.FIRE, Relic.FIRE_RING.a(player));
            }
        }
        if (hits % 5 == 0 && Relic.LIGHTNING_RING.on(player)) chain(level, player, target, Relic.LIGHTNING_RING.a(player));
        if (hits % 4 == 0 && Relic.EARTH_RING.on(player)) {
            Power.afflict(player, target, DragonElement.EARTH, 5);
            Power.modify(player, Attributes.ARMOR, "earth_ring_shell", Relic.EARTH_RING.a(player), AttributeModifier.Operation.ADD_VALUE);
            Power.later(level, 100, () -> Power.modify(player, Attributes.ARMOR, "earth_ring_shell", 0, AttributeModifier.Operation.ADD_VALUE));
            Power.fx(level, FxKind.SPIKES, DragonElement.EARTH, at, at, 1.4F, 18, null);
            Power.sound(level, at, Power.breaking(SoundEvents.DEEPSLATE), 1.2F, 0.7F);
        }
        if (melee && hits % 4 == 0 && Relic.TITAN_SEAL.on(player) && player.getMainHandItem().is(Power.TWO_HANDED)) {
            Power.fx(level, FxKind.SHOCKWAVE, 0xE8B24C, 0xFFF3C8, null, at, at, 3.5F, 12, null);
            Power.sound(level, at, SoundEvents.MACE_SMASH_GROUND, 0.8F, 1.1F);
            for (LivingEntity near : Power.targets(player, at, 3.5)) if (near != target) bonusHit(level, player, near, null, Relic.TITAN_SEAL.b(player));
        }
        if (melee && hits % 3 == 0 && Relic.TWIN_SEAL.on(player) && isDual(player)) {
            float damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * Relic.TWIN_SEAL.a(player);
            Power.later(level, 4, () -> {
                if (!player.isAlive() || !target.isAlive()) return;
                if (player instanceof ServerPlayer) player.swing(InteractionHand.OFF_HAND, SwingAnimation.DEFAULT, true);
                Power.fx(level, FxKind.SLASH, 0xB8C8FF, 0xFFFFFF, null, player.getEyePosition().add(0, -0.4, 0), Power.middle(target), 1.3F, 7, null);
                Power.sound(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 1.4F);
                bonusHit(level, player, target, null, damage);
            });
        }
    }

    static void chain(ServerLevel level, LivingEntity player, LivingEntity first, float damage) {
        Set<Entity> struck = new HashSet<>();
        LivingEntity from = first;
        for (int i = 0; i < 4 && from != null; i++) {
            struck.add(from);
            Vec3 centre = Power.middle(from);
            LivingEntity next = Power.targets(player, centre, 6).stream().filter(e -> !struck.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(centre))).orElse(null);
            if (i == 0) bonusHit(level, player, first, DragonElement.LIGHTNING, damage);
            if (next != null) {
                Power.fx(level, FxKind.BOLT, DragonElement.LIGHTNING, centre, Power.middle(next), 0.3F, 8, null);
                bonusHit(level, player, next, DragonElement.LIGHTNING, damage);
            } else if (i == 0) Power.fx(level, FxKind.BOLT, DragonElement.LIGHTNING, centre.add(0, 5, 0), centre, 0.3F, 8, null);
            from = next;
        }
        Power.sound(level, first.position(), SoundEvents.TRIDENT_THUNDER, 0.25F, 1.8F);
    }

    private static void wound(LivingEntity by, LivingEntity target) {
        Wound wound = WOUNDS.computeIfAbsent(target, _ -> new Wound());
        if (wound.until < target.level().getGameTime()) wound.stacks = 0;
        wound.stacks = Math.min(5, wound.stacks + 1);
        wound.until = target.level().getGameTime() + 100;
        wound.by = by.getUUID();
    }

    /** Once a second, for the wounds of whoever wears the claws. */
    static void bleed(ServerLevel level, LivingEntity player) {
        for (Map.Entry<LivingEntity, Wound> entry : List.copyOf(WOUNDS.entrySet())) {
            LivingEntity target = entry.getKey();
            if (target.level() != level || !player.getUUID().equals(entry.getValue().by)) continue;
            if (!target.isAlive() || entry.getValue().until < level.getGameTime()) {
                WOUNDS.remove(target);
                continue;
            }
            level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xB01020, 1.2F), target.getX(), target.getY(0.6), target.getZ(), 5 * entry.getValue().stacks, target.getBbWidth() * 0.3, target.getBbHeight() * 0.2, target.getBbWidth() * 0.3, 0);
            target.hurtServer(level, level.damageSources().source(Power.BLEEDING, player), Relic.DRAGON_CLAWS.a(player) * entry.getValue().stacks);
        }
    }

    /** The relics of somebody who was hurt. */
    private static void wasHit(ServerLevel level, LivingEntity player, DamageSource source, float damage) {
        Vec3 middle = Power.middle(player);
        if (Relic.FIRE_NECKLACE.on(player) && player.getHealth() < player.getMaxHealth() * 0.35F && Cooldowns.ready(player, Relic.FIRE_NECKLACE)) {
            Cooldowns.start(player, Relic.FIRE_NECKLACE);
            player.heal(4);
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 160));
            Power.fx(level, FxKind.BURST, DragonElement.FIRE, middle, middle, 5, 22, player);
            Power.fx(level, FxKind.SHOCKWAVE, DragonElement.FIRE, player.position(), middle, 5, 16, null);
            Power.sound(level, player.position(), SoundEvents.ENDER_DRAGON_GROWL, 0.7F, 1.6F);
            for (LivingEntity near : Power.targets(player, middle, 5)) {
                near.igniteForSeconds(5);
                Power.hurt(player, near, DragonElement.FIRE, Relic.FIRE_NECKLACE.a(player));
                Power.push(near, player.position(), 0.9, 0.35);
            }
        }
        if (Relic.STYMPHALIAN_CAPE.on(player) && source.getEntity() != null && Cooldowns.ready(player, Relic.STYMPHALIAN_CAPE)) {
            List<LivingEntity> near = Power.targets(player, middle, 7).stream().filter(e -> Power.isFoe(player, e)).toList();
            if (!near.isEmpty()) {
                Cooldowns.start(player, Relic.STYMPHALIAN_CAPE);
                int feathers = Math.round(Relic.STYMPHALIAN_CAPE.a(player));
                Power.fx(level, FxKind.FEATHERS, 0xC88A3A, 0xFFE9B0, null, middle, middle, feathers * 2, 14, null);
                Power.sound(level, player.position(), SoundEvents.TRIDENT_THROW, 0.9F, 1.5F);
                // each one finds another victim while there are any
                for (int i = 0; i < Math.min(feathers, near.size() * 2); i++) {
                    LivingEntity foe = near.get(i % near.size());
                    float hurt = Relic.STYMPHALIAN_CAPE.b(player) * (i < near.size() ? 1 : 0.5F);
                    Power.later(level, 3 + i / 3, () -> Power.hurt(player, foe, null, hurt));
                }
            }
        }
        if (!(source.getEntity() instanceof LivingEntity attacker) || !source.isDirect() || !Power.canHit(player, attacker)) return;
        if (Relic.ICE_RING.on(player)) {
            Power.afflict(player, attacker, DragonElement.ICE, 3);
            Power.hurt(player, attacker, DragonElement.ICE, Relic.ICE_RING.a(player));
            Power.fx(level, FxKind.SPIKES, DragonElement.ICE, attacker.position(), attacker.position(), 0.9F, 18, null);
        }
        if (Relic.EARTH_BRACELET.on(player)) Power.hurt(player, attacker, DragonElement.EARTH, Relic.EARTH_BRACELET.b(player));
        if (Relic.THORN_BRACELET.on(player)) Power.hurt(player, attacker, null, Math.clamp(damage * Relic.THORN_BRACELET.a(player), 1, 6));
    }

    // ---- arrows

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity player) || !Guests.wears(player) || !(player.level() instanceof ServerLevel level)) return;
        Projectile projectile = event.getProjectile();
        if (projectile.getOwner() == player || Guests.of(player) != null && projectile.getOwner() instanceof LivingEntity thrower && !Power.canHit(player, thrower) || !chance(level, Relic.MIRROR_CHARM.a(player))) return;
        event.setCanceled(true);
        Entity shooter = projectile.getOwner();
        projectile.deflect(ProjectileDeflection.REVERSE, player, EntityReference.of(player), true, 2);
        if (shooter != null) {
            Vec3 back = Power.middle(shooter).subtract(projectile.position()).normalize().scale(1.6);
            projectile.setDeltaMovement(back);
            projectile.needsSync = true;
        }
        Power.fx(level, FxKind.SHIELD, 0xBFE8FF, 0xFFFFFF, null, Power.middle(player), Power.middle(player), 1, 12, player);
        Power.sound(level, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1.3F);
    }

    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getOwner() instanceof LivingEntity player) || !Guests.wears(player)
                || arrow.entityTags().contains(EXTRA_ARROW)) return;
        // thrown weapons are no arrows
        if (arrow.getPickupItemStackOrigin().isDamageableItem()) return;
        if (Relic.HAWK_RING.on(player)) arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1 + Relic.HAWK_RING.a(player)));
        if (player instanceof ServerPlayer shooter) GearCombat.onArrow(level, shooter, arrow);
        if (Relic.ARCHER_BRACELET.on(player) && ++Memory.of(player).shots % 4 == 0) {
            for (int side = -1; side <= 1; side += 2) extraArrow(level, player, arrow, side * 7, Relic.ARCHER_BRACELET.a(player), 1);
            Power.later(level, 1, () -> {
                Power.sound(level, player.position(), SoundEvents.CROSSBOW_SHOOT, 0.7F, 1.4F);
            });
        }
    }

    /** Another arrow beside one that was just shot; nobody can pick it up. */
    static void extraArrow(ServerLevel level, LivingEntity player, AbstractArrow arrow, float degrees, float share, int delay) {
        Vec3 speed = arrow.getDeltaMovement();
        double damage = ((dragonrelics.mixin.AbstractArrowAccessor) arrow).dragonrelics$getBaseDamage() * share;
        Power.later(level, delay, () -> {
            if (!(arrow.getType().create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED) instanceof AbstractArrow extra)) return;
            extra.addTag(EXTRA_ARROW);
            extra.setOwner(player);
            extra.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            extra.setBaseDamage(damage);
            extra.setGlowingTag(true);
            extra.setPos(player.getEyePosition().add(0, -0.1, 0));
            Vec3 aside = speed.yRot(degrees * Mth.DEG_TO_RAD);
            extra.shoot(aside.x, aside.y, aside.z, (float) speed.length(), 0);
            level.addFreshEntity(extra);
        });
    }

    // ---- the end of somebody

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        if (dead instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Relic.PHOENIX_AMULET.on(player) && Cooldowns.ready(player, Relic.PHOENIX_AMULET)) {
            event.setCanceled(true);
            rebirth(level, player);
            return;
        }
        if (event.getSource().getEntity() instanceof LivingEntity player && Guests.wears(player) && player != dead && !Worn.of(player).isEmpty()) killed(level, player, dead);
    }

    /** For those who fall instead of dying: the feather brings them back on their feet. @return whether it has */
    public static boolean rises(LivingEntity who) {
        if (!(who.level() instanceof ServerLevel level) || !Relic.PHOENIX_AMULET.on(who) || !Cooldowns.ready(who, Relic.PHOENIX_AMULET)) return false;
        rebirth(level, who);
        return true;
    }

    /** What a blow with all the weight is worth on top. */
    public static float critical(LivingEntity who) {
        return Relic.FANG_NECKLACE.a(who) + (isDual(who) ? Relic.DUELIST_GLOVES.a(who) : 0);
    }

    private static void rebirth(ServerLevel level, LivingEntity player) {
        Cooldowns.start(player, Relic.PHOENIX_AMULET);
        player.setHealth(player.getMaxHealth() * Relic.PHOENIX_AMULET.a(player));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 3));
        Power.fx(level, FxKind.REBIRTH, 0xFF7A1E, 0xFFF0A8, DragonElement.FIRE, player.position(), player.position(), 1, 50, player);
        Power.fx(level, FxKind.SHOCKWAVE, DragonElement.FIRE, player.position(), player.position(), 7, 20, null);
        Power.sound(level, player.position(), SoundEvents.TOTEM_USE, 1, 0.9F);
        for (LivingEntity near : Power.targets(player, player.position(), 6)) {
            near.igniteForSeconds(6);
            Power.push(near, player.position(), 1.2, 0.4);
        }
    }

    private static void killed(ServerLevel level, LivingEntity player, LivingEntity dead) {
        if (Relic.MANA_RING.on(player) && player instanceof ServerPlayer caster) Mana.gain(caster, Relic.MANA_RING.a(player));
        if (Relic.SHADOW_RING.on(player)) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Math.round(Relic.SHADOW_RING.a(player) * 20), 0, false, false, true));
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, player.getX(), player.getY(0.5), player.getZ(), 14, 0.3, 0.5, 0.3, 0.02);
        }
        if (Relic.PLANT_BRACELET.on(player)) {
            Power.fx(level, FxKind.GARDEN, DragonElement.PLANT, dead.position(), dead.position(), 3, 40, null);
            Power.friends(player, dead.position(), 5).forEach(e -> e.heal(Relic.PLANT_BRACELET.a(player)));
        }
        if (Relic.SOUL_LANTERN.on(player)) {
            Memory memory = Memory.of(player);
            memory.souls = Math.min((int) Relic.SOUL_LANTERN.b(player), memory.souls + 1);
            memory.soulsUntil = level.getGameTime() + 900;
            Power.fx(level, FxKind.SHOT, 0x38E0C8, 0xE8FFF8, null, Power.middle(dead), Power.middle(player), 0.35F, 14, player);
            Power.sound(level, dead.position(), SoundEvents.SOUL_ESCAPE, 1.5F, 1);
        }
        if (dead instanceof net.minecraft.world.entity.monster.Enemy && chance(level, Relic.LUCKY_DIE.a(player))) Bounty.boon(level, player);
    }
}
