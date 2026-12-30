package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import dragonrelics.Cooldowns;
import dragonrelics.DragonRelics;
import dragonrelics.gear.Gear;
import dragonrelics.gear.House;
import dragonrelics.gear.Legend;
import dragonrelics.gear.Temper;
import dragonrelics.gear.Vein;
import dragonrelics.network.FxKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** What the properties of tempered gear do in a fight and at work. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class GearCombat {
    private static final float MOST = 0.9F;
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, Identifier.parse("c:ores"));

    /** Counted for each player while they play; times are ages of the player, so that no other world gets in the way. */
    private static final class Count {
        int hits, winter, arrows, still, hurt = -999, meteor = -999, vortex = -999, bramble = -999;
        long hitAt = -1;
        boolean digging;
        Vec3 last = Vec3.ZERO;
    }

    private static final Map<UUID, Count> COUNTS = new HashMap<>();

    private GearCombat() {
    }

    private static Count count(ServerPlayer player) {
        return COUNTS.computeIfAbsent(player.getUUID(), _ -> new Count());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        COUNTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        COUNTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        COUNTS.clear();
    }

    /** The weapon behind a blow or an arrow. */
    private static ItemStack weapon(ServerPlayer player, DamageSource source) {
        ItemStack stack = source.getWeaponItem();
        return stack != null && !stack.isEmpty() ? stack : source.isDirect() ? player.getMainHandItem() : ItemStack.EMPTY;
    }

    private static boolean counts(DamageSource source, ServerPlayer player) {
        return Combat.isMelee(source, player) || source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile && source.is(DamageTypeTags.IS_PROJECTILE);
    }

    private static boolean chance(LivingEntity who, float chance) {
        return chance > 0 && who.getRandom().nextFloat() < chance;
    }

    // ---- blows given and taken

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (!(target.level() instanceof ServerLevel level) || source.is(IafDamageTypes.BONUS) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (source.getEntity() instanceof ServerPlayer player && player != target && !source.is(Power.RELIC) && counts(source, player)) event.setAmount(event.getAmount() * (1 + given(level, player, target, source)));
        if (!(target instanceof ServerPlayer player)) return;
        if (source.isDirect() && source.getEntity() instanceof LivingEntity && chance(player, Gear.worn(player, Vein.Kind.DODGE))) {
            event.setCanceled(true);
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(0.4), player.getZ(), 8, 0.3, 0.3, 0.3, 0.03);
            Power.sound(level, player.position(), SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.8F, 1.7F);
            return;
        }
        float spared = 0;
        DragonElement element = DragonElement.of(source);
        if (element != null || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypeTags.IS_FREEZING)) spared += Gear.worn(player, Vein.Kind.ELEMENTS);
        if (House.COLOSSUS.worn(player) >= 4) spared += 0.12F;
        if (House.PHOENIX.worn(player) >= 2 && (element == DragonElement.FIRE || source.is(DamageTypeTags.IS_FIRE))) spared += 0.35F;
        if (spared > 0) event.setAmount(event.getAmount() * (1 - Math.min(0.5F, spared)));
    }

    private static float given(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        boolean melee = Combat.isMelee(source, player);
        float bonus = 0;
        if (melee && House.SHADOW.worn(player) >= 4 && Combat.behind(player, target)) bonus += 0.30F;
        if (House.WOLF.worn(player) >= 4 && Power.friends(player, player.position(), 16).size() > 1) bonus += 0.15F;
        Temper temper = Gear.of(weapon(player, source));
        if (temper == null) return Math.min(MOST, bonus);
        float share = target.getHealth() / target.getMaxHealth();
        if (share < 0.35F) bonus += temper.sum(Vein.Kind.HANGMAN);
        if (target.getMaxHealth() >= player.getMaxHealth() * 2) bonus += temper.sum(Vein.Kind.GIANTS);
        if (target instanceof DragonBaseEntity) bonus += temper.sum(Vein.Kind.DRAGONS);
        if (target.is(EntityTypeTags.UNDEAD)) bonus += temper.sum(Vein.Kind.GRAVES);
        if (!melee) bonus += temper.sum(Vein.Kind.TENSION);
        for (Vein vein : temper.veins()) if (vein.kind().element() instanceof DragonElement element)
            bonus += vein.amount(temper.strength()) * (DragonElement.of(target) instanceof DragonElement its ? element.strengths().contains(its) ? 2 : its == element ? 0.25F : 1 : 1);
        if (temper.legend().orElse(null) == Legend.JUDGE && share < 0.25F) bonus += 0.4F;
        bonus = Math.min(MOST, bonus);
        if (chance(player, temper.sum(Vein.Kind.CRUEL))) {
            bonus += (1 + bonus) * (0.5F + temper.sum(Vein.Kind.BRUTAL));
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 14, 0.3, 0.4, 0.3, 0.3);
            Power.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 0.7F, 0.8F);
        }
        return bonus;
    }

    @SubscribeEvent
    public static void afterHit(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level) || source.is(Power.RELIC) || source.is(IafDamageTypes.BONUS)) return;
        if (target instanceof ServerPlayer player && player.isAlive()) wasHit(level, player, source, event.getOriginalDamage());
        if (!(source.getEntity() instanceof ServerPlayer player) || player == target || event.getInflictedDamage() <= 0 || !counts(source, player)) return;
        ItemStack stack = weapon(player, source);
        Temper temper = Gear.of(stack);
        if (temper == null) return;
        float damage = event.getInflictedDamage();
        boolean melee = Combat.isMelee(source, player);
        Count count = count(player);
        boolean first = count.hitAt != level.getGameTime();
        count.hitAt = level.getGameTime();
        float leech = temper.sum(Vein.Kind.VAMPIRE);
        if (leech > 0) player.heal(Math.min(3, damage * leech));
        for (Vein vein : temper.veins()) if (vein.kind().element() instanceof DragonElement element && chance(player, 0.25F)) {
            Power.afflict(player, target, element, 2);
            level.sendParticles(new DustParticleOptions(Power.color(element), 1.2F), target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.4, 0.3, 0);
        }
        if (chance(player, temper.sum(Vein.Kind.BLEEDING))) for (int i = 1; i <= 3; i++) Power.later(level, i * 20, () -> {
            if (!target.isAlive() || !player.isAlive()) return;
            level.sendParticles(new DustParticleOptions(0xB01020, 1), target.getX(), target.getY(0.6), target.getZ(), 6, 0.2, 0.3, 0.2, 0);
            target.hurtServer(level, level.damageSources().source(Power.BLEEDING, player), Math.clamp(damage * 0.12F, 1, 5));
        });
        if (chance(player, temper.sum(Vein.Kind.STAGGER))) {
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Power.hold(target, 2), 2, false, false), player);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Power.hold(target, 3), 0, false, false), player);
        }
        if (first && temper.legend().isPresent()) legend(level, player, count, temper.legend().get(), target, damage, melee);
    }

    private static void legend(ServerLevel level, ServerPlayer player, Count count, Legend legend, LivingEntity target, float damage, boolean melee) {
        int hits = ++count.hits;
        Vec3 at = target.position(), middle = Power.middle(target);
        switch (legend) {
            case STORM -> {
                if (hits % 5 == 0) Combat.chain(level, player, target, Math.max(3, damage * 0.6F));
            }
            case ECHO -> Power.later(level, 7, () -> {
                if (!player.isAlive() || !target.isAlive()) return;
                Power.fx(level, FxKind.SLASH, 0xC8B8FF, 0xFFFFFF, null, player.getEyePosition().add(0, -0.4, 0), Power.middle(target), 1.3F, 7, null);
                Power.sound(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 0.6F, 1.5F);
                Power.hurt(player, target, null, Math.max(1, damage * 0.35F));
            });
            case METEOR -> {
                if (player.fallDistance > 0 && player.tickCount - count.meteor > 80) {
                    count.meteor = player.tickCount;
                    Power.fx(level, FxKind.SHOT, DragonElement.FIRE, middle.add(3, 9, 2), middle, 1.2F, 8, null);
                    Power.later(level, 8, () -> {
                        Power.fx(level, FxKind.BURST, DragonElement.FIRE, at.add(0, 0.5, 0), at, 3.5F, 18, null);
                        Power.sound(level, at, SoundEvents.DRAGON_FIREBALL_EXPLODE, 0.8F, 1.1F);
                        for (LivingEntity near : Power.targets(player, at, 3.5)) {
                            near.igniteForSeconds(3);
                            Power.hurt(player, near, DragonElement.FIRE, Math.max(4, damage * 0.8F));
                        }
                    });
                }
            }
            case VORTEX -> {
                if (player.tickCount - count.vortex > 160) {
                    count.vortex = player.tickCount;
                    Power.fx(level, FxKind.ROAR, 0x8A5CE8, 0xE8D8FF, null, middle, middle, 6, 16, null);
                    Power.sound(level, at, SoundEvents.BREEZE_WHIRL, 1, 0.7F);
                    for (LivingEntity near : Power.targets(player, middle, 7)) if (near != target) Power.push(near, near.position().add(near.position().subtract(at)), 0.9, 0.25);
                }
            }
            case JUDGE -> {
                if (target.isAlive() && !Power.isStrong(target) && target.getHealth() < target.getMaxHealth() * 0.12F) {
                    Power.fx(level, FxKind.ARROW, 0xFFD86A, 0xFFFFFF, null, at, at, 1, 12, null);
                    Power.hurt(player, target, null, target.getHealth() * 4 + 4);
                }
            }
            case WINTER -> {
                if (hits % 4 == 0) {
                    Power.afflict(player, target, DragonElement.ICE, 2);
                    target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Power.hold(target, 2), 6, false, false), player);
                    Power.fx(level, FxKind.SPIKES, DragonElement.ICE, at, at, 1.6F, 24, null);
                    Power.sound(level, at, Power.breaking(SoundEvents.GLASS), 0.9F, 1.2F);
                    for (LivingEntity near : Power.targets(player, at, 2.5)) Power.hurt(player, near, DragonElement.ICE, Math.max(3, damage * 0.4F));
                }
            }
            case CRESCENT -> {
                if (melee && hits % 3 == 0) {
                    Vec3 eye = player.getEyePosition().add(0, -0.4, 0), look = player.getLookAngle().multiply(1, 0, 1).normalize();
                    for (int i = 0; i < 3; i++) {
                        Vec3 from = eye.add(look.scale(1.5 + i * 2.5));
                        Power.later(level, 1 + i * 2, () -> Power.fx(level, FxKind.SLASH, 0xFFE08A, 0xFFFFFF, null, from, from.add(look.scale(2)), 2, 7, null));
                    }
                    Power.sound(level, player.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.7F);
                    for (LivingEntity near : Power.targets(player, player.position(), 9)) {
                        Vec3 to = Power.middle(near).subtract(eye);
                        double ahead = to.dot(look);
                        if (near != target && ahead > 0 && to.subtract(look.scale(ahead)).length() < 1.8) Power.hurt(player, near, null, Math.max(2, damage * 0.5F));
                    }
                }
            }
            case RAIN -> {
                if (!melee && ++count.arrows % 5 == 0) for (int i = 0; i < 4; i++) {
                    Vec3 spot = at.add((player.getRandom().nextDouble() - 0.5) * 3, 0, (player.getRandom().nextDouble() - 0.5) * 3);
                    Power.later(level, 4 + i * 3, () -> {
                        Power.fx(level, FxKind.ARROW, 0xBFE8FF, 0xFFFFFF, null, spot, spot, 1, 10, null);
                        Power.sound(level, spot, SoundEvents.ARROW_HIT, 0.8F, 1.2F);
                        for (LivingEntity near : Power.targets(player, spot, 2.2)) Power.hurt(player, near, null, Math.max(2, damage * 0.3F));
                    });
                }
            }
            case COMET -> {
                if (!melee && chance(player, 0.3F)) {
                    Power.fx(level, FxKind.BURST, 0x7CC8FF, 0xFFFFFF, null, middle, middle, 3, 16, null);
                    Power.sound(level, at, SoundEvents.GENERIC_EXPLODE, 0.5F, 1.6F);
                    for (LivingEntity near : Power.targets(player, middle, 3)) if (near != target) Power.hurt(player, near, null, Math.max(3, damage * 0.6F));
                }
            }
            default -> {
            }
        }
    }

    private static void wasHit(ServerLevel level, ServerPlayer player, DamageSource source, float damage) {
        Count count = count(player);
        count.hurt = player.tickCount;
        count.still = 0;
        float thorns = Gear.worn(player, Vein.Kind.THORNS);
        if (thorns > 0 && source.isDirect() && source.getEntity() instanceof LivingEntity attacker && Power.canHit(player, attacker)) Power.hurt(player, attacker, null, Math.clamp(damage * thorns, 0.5F, 6));
        if (source.getEntity() != null && player.tickCount - count.bramble > 120 && Gear.wears(player, Legend.BRAMBLE)) {
            count.bramble = player.tickCount;
            Power.fx(level, FxKind.SPIKES, DragonElement.PLANT, player.position(), player.position(), 3.5F, 22, null);
            Power.sound(level, player.position(), Power.breaking(SoundEvents.CAVE_VINES), 1.4F, 0.7F);
            for (LivingEntity near : Power.targets(player, player.position(), 3.5)) if (Power.isFoe(player, near)) {
                Power.hurt(player, near, DragonElement.PLANT, 6);
                Power.push(near, player.position(), 0.7, 0.3);
            }
        }
        if (player.getHealth() < player.getMaxHealth() * 0.35F && Gear.wears(player, Legend.SMOKE) && Cooldowns.left(player, "gear_smoke") == 0) {
            Cooldowns.start(player, "gear_smoke", 1200);
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, false, true));
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY(0.5), player.getZ(), 30, 0.6, 0.6, 0.6, 0.02);
            Power.sound(level, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1, 0.9F);
            for (LivingEntity near : Power.targets(player, player.position(), 16)) if (near instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == player && !Power.isStrong(mob)) mob.setTarget(null);
        }
        if (player.getHealth() < player.getMaxHealth() * 0.5F && House.PHOENIX.worn(player) >= 4 && source.getEntity() instanceof LivingEntity attacker && source.isDirect()) {
            attacker.igniteForSeconds(4);
            Power.hurt(player, attacker, DragonElement.FIRE, 4);
        }
    }

    // ---- the end

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level)) return;
        if (dead instanceof ServerPlayer player && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && Gear.wears(player, Legend.PHOENIX) && Cooldowns.left(player, "gear_phoenix") == 0) {
            event.setCanceled(true);
            Cooldowns.start(player, "gear_phoenix", 20 * 60 * 15);
            player.setHealth(player.getMaxHealth() * 0.4F);
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
            player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 50, 3));
            Power.fx(level, FxKind.REBIRTH, 0xFF7A1E, 0xFFF0A8, DragonElement.FIRE, player.position(), player.position(), 1, 50, player);
            Power.sound(level, player.position(), SoundEvents.TOTEM_USE, 0.8F, 1);
            for (LivingEntity near : Power.targets(player, player.position(), 5)) Power.push(near, player.position(), 1.1, 0.4);
            return;
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == dead) return;
        if (Gear.of(player.getMainHandItem()) instanceof Temper t && t.legend().orElse(null) == Legend.REAPER) {
            player.heal(player.getMaxHealth() * 0.12F);
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, false, true));
            Power.fx(level, FxKind.SHOT, 0xB01838, 0xFFD0D8, null, Power.middle(dead), Power.middle(player), 0.4F, 10, player);
        }
        if (Gear.of(player.getMainHandItem()) instanceof Temper t && t.legend().orElse(null) == Legend.WELL) Mana.gain(player, 12);
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (!(event.getAttackingPlayer() instanceof ServerPlayer player)) return;
        float more = (Gear.of(player.getMainHandItem()) instanceof Temper t ? t.sum(Vein.Kind.SOULS) : 0) + (House.HARVEST.worn(player) >= 4 ? 0.5F : 0);
        if (more > 0) event.setDroppedExperience(Math.round(event.getDroppedExperience() * (1 + more)));
    }

    // ---- time

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0 || player.isSpectator()) return;
        Count count = count(player);
        boolean moved = player.position().distanceToSqr(count.last) > 0.01;
        count.last = player.position();
        count.still = moved ? 0 : count.still + 10;
        if (count.still >= 60 && Gear.wears(player, Legend.BULWARK) && player.getAbsorptionAmount() < 1) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1, false, false, true));
            Power.fx(player.level(), FxKind.SHIELD, 0xFFD27A, 0xFFFFFF, null, Power.middle(player), Power.middle(player), 1, 12, player);
        }
        if (player.tickCount % 200 == 0) {
            float mend = Gear.worn(player, Vein.Kind.MENDING);
            if (mend > 0 && player.tickCount - count.hurt > 100 && player.getHealth() < player.getMaxHealth()) player.heal(mend);
        }
        // the houses that change what a body can do
        Power.modify(player, Attributes.MOVEMENT_SPEED, "house_wolf", House.WOLF.worn(player) >= 2 ? 0.05 : 0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        Power.modify(player, Attributes.MAX_HEALTH, "house_colossus", House.COLOSSUS.worn(player) >= 2 ? 4 : 0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
        Power.modify(player, Attributes.SNEAKING_SPEED, "house_shadow", House.SHADOW.worn(player) >= 2 ? 0.25 : 0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
        Power.modify(player, Attributes.LUCK, "house_harvest", House.HARVEST.worn(player) >= 2 ? 1 : 0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
        net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.get(Identifier.parse("dragon_grimoires:max_mana"))
                .ifPresent(mana -> Power.modify(player, mana, "house_arcane", House.ARCANE.worn(player) >= 2 ? 25 : 0, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
    }

    // ---- arrows, spells and tools

    /** A second arrow, now and then. */
    static void onArrow(ServerLevel level, ServerPlayer player, AbstractArrow arrow) {
        ItemStack bow = arrow.getWeaponItem();
        if (bow != null && Gear.of(bow) instanceof Temper t && chance(player, t.sum(Vein.Kind.TWIN))) Combat.extraArrow(level, player, arrow, 4, 0.7F, 1);
    }

    static float spellPower(ServerPlayer player) {
        return Gear.focus(player, Vein.Kind.ARCANA) + (House.ARCANE.worn(player) >= 4 ? 0.15F : 0);
    }

    static float spellHaste(ServerPlayer player) {
        return Gear.focus(player, Vein.Kind.HASTE);
    }

    @SubscribeEvent
    public static void onBlock(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || event.getBlockEntity() != null || !(Gear.of(event.getTool()) instanceof Temper temper)) return;
        BlockState state = event.getState();
        boolean ore = state.is(ORES), crop = state.getBlock() instanceof CropBlock c && c.isMaxAge(state);
        ServerLevel level = event.getLevel();
        Vec3 at = Vec3.atCenterOf(event.getPos());
        // what drops itself would be a way to have it twice again and again
        boolean itself = event.getDrops().stream().anyMatch(d -> d.getItem().getItem() instanceof BlockItem b && b.getBlock() == state.getBlock());
        if ((ore || crop) && !itself && chance(player, temper.sum(Vein.Kind.BOUNTY))) {
            for (ItemEntity drop : java.util.List.copyOf(event.getDrops())) event.getDrops().add(new ItemEntity(level, at.x, at.y, at.z, drop.getItem().copy()));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 8, 0.4, 0.4, 0.4, 0);
        }
        Legend legend = temper.legend().orElse(null);
        if (legend == Legend.MIDAS && !itself && ore && chance(player, 0.12F)) event.getDrops().add(new ItemEntity(level, at.x, at.y, at.z, new ItemStack(player.getRandom().nextFloat() < 0.15F ? Items.EMERALD : Items.RAW_GOLD)));
        else if (legend == Legend.MIDAS && state.is(BlockTags.BASE_STONE_OVERWORLD) && chance(player, 0.012F)) event.getDrops().add(new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.GOLD_NUGGET, 1 + player.getRandom().nextInt(4))));
        if (legend == Legend.LODE && ore && !player.isShiftKeyDown()) lode(level, player, event.getPos(), state);
    }

    /** The rest of the vein comes along, up to eight blocks. */
    private static void lode(ServerLevel level, ServerPlayer player, BlockPos from, BlockState state) {
        Count count = count(player);
        if (count.digging) return;
        java.util.List<BlockPos> found = new java.util.ArrayList<>(), open = new java.util.ArrayList<>(java.util.List.of(from));
        while (!open.isEmpty() && found.size() < 8) {
            BlockPos at = open.removeFirst();
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) if (found.size() < 8 && !p.equals(from) && !found.contains(p) && level.getBlockState(p).is(state.getBlock())) {
                found.add(p.immutable());
                open.add(p.immutable());
            }
        }
        Power.later(level, 2, () -> {
            count.digging = true;
            try {
                for (BlockPos p : found) if (player.isAlive() && Gear.of(player.getMainHandItem()) != null) player.gameMode.destroyBlock(p);
            } finally {
                count.digging = false;
            }
        });
    }
}
