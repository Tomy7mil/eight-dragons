package dragonskills.effect;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.registry.IafItems;
import com.iafenvoy.uranus.object.item.FoodUtils;
import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import org.jspecify.annotations.Nullable;

import java.util.Comparator;

/** The shepherd, with all kinds of beasts, and the rider, who has a dragon. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class TamerWay {
    private static final double NEAR = 32, CLOSE = 24;
    private static final int CALL_WAIT = 3600;

    private TamerWay() {
    }

    /** A creature of a player: people who walk with them are owned in the same way, but they are nobody's beasts. */
    private static boolean beast(ServerPlayer owner, @Nullable Entity e) {
        return owner != null && e instanceof LivingEntity body && Combat.owner(e) == owner && !SocialSkills.companion.test(owner, body);
    }

    private static boolean riding(ServerPlayer player) {
        return player.getVehicle() instanceof LivingEntity mount && Combat.owner(mount) == player;
    }

    static float given(ServerPlayer player, Ways.Blow blow) {
        float sum = 0;
        if (Skill.SKY_ACE.has(player) && riding(player) && !player.getVehicle().onGround()) sum += Skill.SKY_ACE.percent(player);
        if (blow == Ways.Blow.SHOT && player.getVehicle() instanceof LivingEntity) sum += Skill.HORSE_ARCHER.percent(player);
        return sum;
    }

    /** What a creature does more, for the ways of its owner. */
    static float pet(ServerPlayer owner, LivingEntity pet) {
        return Skill.SKY_ACE.has(owner) && pet.hasPassenger(owner) && !pet.onGround() ? 1 + Skill.SKY_ACE.percent(owner) : 1;
    }

    static float guarded(LivingEntity target, DamageSource source) {
        ServerPlayer owner = Combat.owner(target);
        if (!beast(owner, target)) return 1;
        float factor = 1;
        if (source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_DROWNING) || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.IN_WALL) || source.is(DamageTypes.CACTUS))
            factor *= 1 - Skill.HARDY_BEASTS.percent(owner);
        if (target.hasPassenger(owner) && (source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.WITCH_RESISTANT_TO) || DragonElement.of(source) != null)) factor *= 1 - Skill.SCALE_SHIELD.percent(owner);
        return factor;
    }

    static void tick(ServerLevel level, ServerPlayer player) {
        if (player.tickCount % 20 != 4) return;
        if (player.getVehicle() instanceof LivingEntity mount && riding(player)) lend(mount, Attributes.JUMP_STRENGTH, Skill.SURE_HOOVES, Skill.SURE_HOOVES.second(player));
        for (LivingEntity pet : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(NEAR), e -> e.isAlive() && beast(player, e))) {
            if (!(pet instanceof DragonBaseEntity dragon)) {
                lend(pet, Attributes.MAX_HEALTH, Skill.STRONG_BLOOD, Skill.STRONG_BLOOD.percent(player));
                continue;
            }
            if (dragon.isModelDead()) continue;
            lend(dragon, Attributes.MAX_HEALTH, Skill.LINEAGE_GIFT, Skill.LINEAGE_GIFT.percent(player));
            if (Skill.LINEAGE_GIFT.has(player) && dragon.distanceToSqr(player) <= CLOSE * CLOSE) gift(player, DragonElement.of(dragon.getDragonColor().getType()));
        }
    }

    /** What the blood of a dragon gives to the one it follows. */
    private static void gift(ServerPlayer player, DragonElement element) {
        if (element == null) return;
        Holder<MobEffect> gift = switch (element) {
            case FIRE -> MobEffects.FIRE_RESISTANCE;
            case LIGHTNING -> MobEffects.SPEED;
            case WATER -> MobEffects.WATER_BREATHING;
            case EARTH -> MobEffects.HASTE;
            case WIND -> MobEffects.JUMP_BOOST;
            // clear as ice, and the eyes of the stars
            default -> MobEffects.NIGHT_VISION;
        };
        if (element == DragonElement.PLANT) {
            player.removeEffect(MobEffects.POISON);
            if (player.tickCount % 100 == 4) player.heal(1);
        } else player.addEffect(new MobEffectInstance(gift, gift == MobEffects.NIGHT_VISION ? 260 : 50, 0, true, false, true));
        if (element == DragonElement.ICE) player.setTicksFrozen(0);
    }

    private static void lend(LivingEntity e, Holder<Attribute> what, Skill skill, double more) {
        AttributeInstance attribute = e.getAttribute(what);
        if (attribute == null) return;
        AttributeModifier old = attribute.getModifier(DragonSkills.id(skill.id));
        if (more <= 0) {
            if (old == null) return;
            attribute.removeModifier(old.id());
        } else if (old == null || old.amount() != more) attribute.addOrUpdateTransientModifier(new AttributeModifier(DragonSkills.id(skill.id), more, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        else return;
        if (e.getHealth() > e.getMaxHealth()) e.setHealth(e.getMaxHealth());
    }

    // ---- the herd

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBaby(BabyEntitySpawnEvent event) {
        if (event.isCanceled() || !(event.getCausedByPlayer() instanceof ServerPlayer player) || !(event.getParentA() instanceof AgeableMob mother) || !(event.getParentB() instanceof AgeableMob father) || event.getChild() == null || !Skill.BIG_LITTER.roll(player)) return;
        ServerLevel level = player.level();
        AgeableMob twin = mother.getBreedOffspring(level, father);
        if (twin == null) return;
        twin.setBaby(true);
        twin.snapTo(mother.getX(), mother.getY(), mother.getZ(), mother.getYRot(), 0);
        level.addFreshEntity(twin);
        Ways.sparks(level, ParticleTypes.HEART, twin, 5);
    }

    static void shorn(ServerPlayer player, Vec3 at) {
        player.level().getEntitiesOfClass(Sheep.class, new AABB(at, at).inflate(1), Sheep::isSheared).stream().min(Comparator.comparingDouble(s -> s.distanceToSqr(at))).ifPresent(sheep -> {
            if (Skill.GRATEFUL_FLOCK.roll(player)) sheep.spawnAtLocation(player.level(), new ItemStack(wool(sheep), 2));
        });
    }

    private static net.minecraft.world.item.Item wool(Sheep sheep) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(sheep.getColor().getName() + "_wool"));
    }

    /** What is eaten out of the hand of its owner does more than fill. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity pet) || !beast(player, pet) || !Skill.TREATS.has(player) && !Skill.ROYAL_FODDER.has(player)) return;
        InteractionHand hand = event.getHand();
        ItemStack before = player.getItemInHand(hand).copy();
        boolean fodder = before.has(net.minecraft.core.component.DataComponents.FOOD) || pet instanceof net.minecraft.world.entity.animal.Animal animal && animal.isFood(before)
                || pet instanceof DragonBaseEntity dragon && (before.is(IafItems.DRAGON_MEAL.get()) || FoodUtils.getFoodPoints(before, true, dragon.dragonType.piscivore()) > 0);
        if (before.isEmpty() || !fodder) return;
        // only if it was eaten: that is seen once the click has done its work
        Ways.after(player.level(), () -> {
            ItemStack now = player.getItemInHand(hand);
            if (!pet.isAlive() || !player.isCreative() && now.getCount() >= before.getCount() && ItemStack.isSameItem(now, before)) return;
            if (Skill.TREATS.has(player)) {
                int ticks = 20 * Math.round(Skill.TREATS.value(player));
                pet.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks, 0));
                pet.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 0));
            }
            if (pet instanceof DragonBaseEntity dragon) dragon.heal(dragon.getMaxHealth() * Skill.ROYAL_FODDER.percent(player));
            Ways.sparks(player.level(), ParticleTypes.HEART, pet, 5);
        });
    }

    // ---- in the saddle

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity().getControllingPassenger() instanceof ServerPlayer rider && Skill.SURE_HOOVES.has(rider)) event.setDamageMultiplier(event.getDamageMultiplier() * (1 - Math.min(1, Skill.SURE_HOOVES.percent(rider))));
    }

    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (!event.isDismounting() || !(event.getEntityMounting() instanceof ServerPlayer player) || !(event.getEntityBeingMounted() instanceof LivingEntity mount)) return;
        lend(mount, Attributes.JUMP_STRENGTH, Skill.SURE_HOOVES, 0);
        if (Skill.RIDER_LEAP.has(player) && !mount.onGround() && player.level().noCollision(player.getBoundingBox().expandTowards(0, -3, 0))) player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 160, 0, false, false, true));
    }

    /** A wild dragon looks the other way until somebody is really close, unless it has been hurt. */
    @SubscribeEvent
    public static void onNotice(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof DragonBaseEntity dragon) || !(event.getNewAboutToBeSetTarget() instanceof ServerPlayer player) || dragon.getOwner() != null || !Skill.DRAGON_TONGUE.has(player) || dragon.getLastHurtByMob() == player) return;
        if (dragon.distanceTo(player) > dragon.getAttributeValue(Attributes.FOLLOW_RANGE) * (1 - Skill.DRAGON_TONGUE.percent(player))) event.setCanceled(true);
    }

    // ---- all of them

    /** Something fell to the creature of a player. */
    static void hunted(ServerLevel level, ServerPlayer owner, LivingEntity pet) {
        if (!Skill.ALPHA.has(owner) || !beast(owner, pet)) return;
        pet.heal(pet.getMaxHealth() * Skill.ALPHA.percent(owner));
        owner.heal(owner.getMaxHealth() * Skill.ALPHA.percent(owner));
        Ways.sparks(level, ParticleTypes.HEART, pet, 3);
    }

    /** In danger, everybody comes. */
    static void call(ServerLevel level, ServerPlayer player, DamageSource source, Memory memory, long now) {
        if (!Ways.inDanger(player) || !Skill.HEED_CALL.has(player)) return;
        var pets = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48), e -> e.isAlive() && beast(player, e) && !(e instanceof DragonBaseEntity dragon && dragon.isModelDead()));
        if (pets.isEmpty() || !memory.may(Skill.HEED_CALL, now, CALL_WAIT)) return;
        for (Mob pet : pets) {
            pet.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 1));
            pet.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1));
            pet.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0));
            if (source.getEntity() instanceof LivingEntity foe && foe != pet && Ways.foe(player, foe)) pet.setTarget(foe);
        }
        level.playSound(null, player, SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 3, 1.4F);
    }
}
