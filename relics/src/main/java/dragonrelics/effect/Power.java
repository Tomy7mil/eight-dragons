package dragonrelics.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import dragonrelics.DragonRelics;
import dragonrelics.network.FxKind;
import dragonrelics.network.Payloads;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.sounds.BlockSoundCollection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Things all the abilities need: who can be hit, how it hurts, what each element does to its victims, and visual effects. */
@EventBusSubscriber(modid = DragonRelics.ID)
public final class Power {
    /** Damage that comes out of a relic: it never sets off other relics. */
    public static final TagKey<DamageType> RELIC = TagKey.create(Registries.DAMAGE_TYPE, DragonRelics.id("relic"));
    static final ResourceKey<DamageType> ARCANE = ResourceKey.create(Registries.DAMAGE_TYPE, DragonRelics.id("arcane")), BLEEDING = ResourceKey.create(Registries.DAMAGE_TYPE, DragonRelics.id("bleeding"));
    static final TagKey<Item> TWO_HANDED = TagKey.create(Registries.ITEM, DragonRelics.id("two_handed"));
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse("c:bosses"));
    /** what holds common creatures holds the strong ones this much of the time */
    private static final float STRONG_HOLD = 0.25F;

    /** Colour of the effects of each element and its hot core. */
    private static final int[] COLORS = {0xFF6212, 0x4CBCFF, 0x9A48FF, 0x1C78F0, 0x46B81C, 0xC8782A, 0x7CD4DC, 0xC060FF}, CORES = {0xFFD27A, 0xE0F8FF, 0xEBD8FF, 0x9CFFF0, 0xE4FF8C, 0xFFE0A0, 0xF4FFFF, 0xF6E0FF};

    private record Delayed(ServerLevel level, long time, Runnable action) {
    }

    private static final List<Delayed> DELAYED = new ArrayList<>();

    private Power() {
    }

    public static int color(DragonElement element) {
        return COLORS[element.ordinal()];
    }

    public static int core(DragonElement element) {
        return CORES[element.ordinal()];
    }

    // ---- who

    @Nullable
    static ServerPlayer owner(@Nullable Entity entity) {
        return entity instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer player && player != entity ? player : null;
    }

    static boolean canHit(LivingEntity user, @Nullable Entity entity) {
        if (!(entity instanceof LivingEntity target) || target == user || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand) return false;
        dragonrelics.Guests.Guest guest = dragonrelics.Guests.of(user);
        if (guest != null) return guest.foe().test(user, target);
        if (target == user.getVehicle() || user.isAlliedTo(target)) return false;
        if (target instanceof OwnableEntity pet && pet.getOwner() == user || target instanceof DragonBaseEntity dragon && dragon.isModelDead()) return false;
        return !(target instanceof Player other) || user instanceof Player player && player.canHarmPlayer(other);
    }

    /** Whoever a companion may attack by itself: only what is hostile already. */
    static boolean isFoe(LivingEntity user, LivingEntity target) {
        return canHit(user, target) && (dragonrelics.Guests.of(user) != null || target instanceof net.minecraft.world.entity.monster.Enemy || target instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() == user || user.getLastHurtMob() == target || target.getLastHurtMob() == user);
    }

    static List<LivingEntity> targets(LivingEntity user, Vec3 centre, double radius) {
        return user.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2, radius * 2, radius * 2), e -> canHit(user, e) && e.getBoundingBox().distanceToSqr(centre) <= radius * radius);
    }

    @Nullable
    static LivingEntity nearestFoe(LivingEntity user, Vec3 centre, double radius) {
        return targets(user, centre, radius).stream().filter(e -> isFoe(user, e) && user.hasLineOfSight(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(centre))).orElse(null);
    }

    /** The user, their creatures and whoever they cannot harm. */
    static List<LivingEntity> friends(LivingEntity user, Vec3 centre, double radius) {
        dragonrelics.Guests.Guest guest = dragonrelics.Guests.of(user);
        if (guest != null) return user.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2, radius * 2, radius * 2), e -> e.isAlive() && !e.isSpectator() && e.getBoundingBox().distanceToSqr(centre) <= radius * radius && (e == user || guest.friend().test(user, e)));
        return user.level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2, radius * 2, radius * 2), e -> e.isAlive() && e.getBoundingBox().distanceToSqr(centre) <= radius * radius
                && (e == user || user.isAlliedTo(e) || e instanceof OwnableEntity pet && pet.getOwner() == user || e instanceof Player && !canHit(user, e)));
    }

    /** Bosses and whatever is as tough: they are slowed instead of stopped, and for less time. */
    static boolean isStrong(LivingEntity target) {
        return target.getType().builtInRegistryHolder().is(BOSSES) || target.getMaxHealth() >= 150;
    }

    static int hold(LivingEntity target, float seconds) {
        return Math.round(seconds * 20 * (isStrong(target) ? STRONG_HOLD : 1));
    }

    @Nullable
    static LivingEntity lookedAt(LivingEntity user, double range) {
        Vec3 eye = user.getEyePosition(), end = eye.add(user.getLookAngle().scale(range));
        HitResult wall = user.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(user, eye, end, user.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.5), e -> canHit(user, e), range * range);
        return hit != null ? (LivingEntity) hit.getEntity() : null;
    }

    static Vec3 aim(LivingEntity user, double range) {
        LivingEntity target = lookedAt(user, range);
        if (target != null) return target.position();
        Vec3 eye = user.getEyePosition();
        return user.level().clip(new ClipContext(eye, eye.add(user.getLookAngle().scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getLocation();
    }

    static Vec3 middle(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    // ---- what is done to them

    static DamageSource source(ServerLevel level, LivingEntity user, @Nullable DragonElement element) {
        return level.damageSources().source(element == null ? ARCANE : ResourceKey.create(Registries.DAMAGE_TYPE, DragonRelics.id(element.id())), user);
    }

    /** Damage of an element, so that the wheel counts; null is plain magic. */
    static boolean hurt(LivingEntity user, LivingEntity target, @Nullable DragonElement element, float damage) {
        ServerLevel level = (ServerLevel) target.level();
        return target.hurtServer(level, source(level, user, element), damage);
    }

    @Nullable
    private static Holder<MobEffect> effect(String name) {
        return BuiltInRegistries.MOB_EFFECT.get(Identifier.fromNamespaceAndPath("dragon_elements", name)).orElse(null);
    }

    /** What an element leaves on its victims, the same as its weapons and spells do. */
    static void afflict(LivingEntity user, LivingEntity target, DragonElement element, float seconds) {
        int ticks = hold(target, seconds);
        switch (element) {
            case FIRE -> target.igniteForSeconds(seconds);
            case ICE -> {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 1, false, false), user);
                if (target.canFreeze()) target.setTicksFrozen(Math.max(target.getTicksFrozen(), Math.min(ticks * 2 + 20, target.getTicksRequiredToFreeze() - 1)));
            }
            case LIGHTNING -> target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 0, false, false), user);
            case WATER -> {
                target.clearFire();
                give(user, target, "soaked", MobEffects.SLOWNESS, ticks, 0);
            }
            case PLANT -> give(user, target, "rooted", MobEffects.SLOWNESS, ticks, 3);
            case EARTH -> give(user, target, "fractured", MobEffects.WEAKNESS, ticks, 0);
            case WIND -> give(user, target, "adrift", MobEffects.WEAKNESS, ticks, 0);
            case ARCANE -> give(user, target, "unwarded", MobEffects.WEAKNESS, ticks, 0);
        }
    }

    /** An effect of Dragon Elements, or a common one without that mod. */
    private static void give(LivingEntity user, LivingEntity target, String name, Holder<MobEffect> instead, int ticks, int strength) {
        Holder<MobEffect> effect = effect(name);
        target.addEffect(effect != null ? new MobEffectInstance(effect, ticks) : new MobEffectInstance(instead, ticks, strength, false, false), user);
    }

    static boolean isWet(LivingEntity target) {
        Holder<MobEffect> soaked = effect("soaked");
        return target.isInWaterOrRain() || soaked != null && target.hasEffect(soaked);
    }

    static boolean isChilled(LivingEntity target) {
        return target.getTicksFrozen() > 0 || target.hasEffect(MobEffects.SLOWNESS);
    }

    static void push(Entity target, Vec3 from, double speed, double up) {
        double heavy = target instanceof LivingEntity living ? 1 - Math.min(0.9, living.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE)) : 1;
        if (target.getBbWidth() > 3.5F) heavy *= 0.2;
        Vec3 away = target.position().subtract(from).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize().scale(speed * heavy);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.4).add(away.x, up * heavy, away.z));
        target.syncVelocity = true;
    }

    /** A bonus that comes and goes with what the player does; 0 takes it away. */
    static void modify(LivingEntity entity, Holder<Attribute> attribute, String name, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) return;
        Identifier id = DragonRelics.id(name);
        AttributeModifier now = instance.getModifier(id);
        if (amount == 0) {
            if (now != null) instance.removeModifier(id);
        } else if (now == null || now.amount() != amount) instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    // ---- how it looks

    public static void fx(ServerLevel level, FxKind kind, int color, int core, @Nullable DragonElement flavor, Vec3 a, Vec3 b, float scale, int life, @Nullable Entity entity) {
        PacketDistributor.sendToPlayersNear(level, null, a.x, a.y, a.z, 80, new Payloads.Effect(kind, color, core, flavor == null ? -1 : flavor.ordinal(), a, b, scale, life, entity == null ? -1 : entity.getId()));
    }

    static void fx(ServerLevel level, FxKind kind, DragonElement element, Vec3 a, Vec3 b, float scale, int life, @Nullable Entity entity) {
        fx(level, kind, color(element), core(element), element, a, b, scale, life, entity);
    }

    static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch * (0.95F + level.getRandom().nextFloat() * 0.1F));
    }

    static void sound(ServerLevel level, Vec3 at, Holder<SoundEvent> sound, float volume, float pitch) {
        sound(level, at, sound.value(), volume, pitch);
    }

    /** Sound of a kind of block that breaks. */
    public static SoundEvent breaking(BlockSoundCollection<Optional<Holder<SoundEvent>>> block) {
        return block.breakSound().map(Holder::value).orElse(SoundEvents.ITEM_BREAK.value());
    }

    static void later(ServerLevel level, int ticks, Runnable action) {
        DELAYED.add(new Delayed(level, level.getGameTime() + ticks, action));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || DELAYED.isEmpty()) return;
        List<Delayed> due = DELAYED.stream().filter(d -> d.level == level && d.time <= level.getGameTime()).toList();
        DELAYED.removeAll(due);
        due.forEach(d -> d.action.run());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DELAYED.clear();
    }
}
