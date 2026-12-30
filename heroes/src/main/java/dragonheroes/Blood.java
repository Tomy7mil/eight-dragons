package dragonheroes;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.util.List;

/** What lineages, trades and stats do besides attributes: hits given and taken, healing, hunger, who attacks whom. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Blood {
    static final float HUMAN_LEARNS = 0.15F, HUMAN_RUNES = 0.1F;
    private static final List<Boost> NIGHT = List.of(Boost.total("attack_damage", 0.2), Boost.base("movement_speed", 0.1), Boost.base("jump_strength", 0.1)), DAY = List.of(Boost.total("attack_damage", -0.05)),
            DRY = List.of(Boost.base("movement_speed", -0.08));

    private Blood() {
    }

    private static boolean night(ServerLevel level) {
        return level.dimensionType().hasSkyLight() && level.isDarkOutside();
    }

    /** What changes with the hour and the place; called twice a second. */
    static void hours(ServerPlayer player, Race race) {
        ServerLevel level = player.level();
        boolean lycan = race == Race.LYCAN, night = lycan && night(level);
        Growth.give(player, "hour/night", NIGHT, night ? 1 : 0);
        Growth.give(player, "hour/day", DAY, lycan && !night ? 1 : 0);
        Growth.give(player, "hour/dry", DRY, race == Race.TRITON && dry(player) ? 1 : 0);
        if (race == Race.REVENANT && player.hasEffect(MobEffects.POISON)) player.removeEffect(MobEffects.POISON);
    }

    private static boolean dry(ServerPlayer player) {
        return !player.isInWater() && player.level().getBiome(player.blockPosition()).value().getBaseTemperature() >= 1.5F;
    }

    static boolean isMagic(DamageSource source) {
        return source.is(DamageTypeTags.WITCH_RESISTANT_TO) || DragonElement.of(source) != null || source.typeHolder().unwrapKey().filter(k -> k.identifier().getNamespace().equals("dragon_grimoires")).isPresent();
    }

    @SubscribeEvent
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (!(target.level() instanceof ServerLevel level) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(IafDamageTypes.BONUS)) return;
        float factor = 1;
        Entity attacker = source.getEntity();
        if (attacker instanceof ServerPlayer player && player != target) factor *= given(level, player, target, source);
        else if (attacker instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner && Traits.vocation(owner) == Vocation.TAMER) factor *= 1.1F;
        if (target instanceof ServerPlayer player) factor *= taken(player, source) * Talents.taken(player, source) * Crafts.taken(player) * Bestiary.taken(player, attacker instanceof LivingEntity foe ? foe : null);
        else if (target instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner && Traits.vocation(owner) == Vocation.TAMER) factor *= 0.9F;
        if (factor != 1) event.setAmount(event.getAmount() * factor);
    }

    private static float given(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source) {
        Hero hero = Hero.of(player);
        if (!hero.born()) return 1;
        float factor = 1;
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            factor *= 1 + Stat.DEXTERITY.worth(hero) * Stat.ARROWS;
            if (hero.look().race() == Race.ELF) factor *= 1.12F;
            if (Traits.vocation(player) == Vocation.ARCHER) factor *= 1.08F;
        }
        if (target.is(EntityTypeTags.UNDEAD)) factor *= 1 + Math.max(0, Stat.FAITH.worth(hero)) * Stat.HOLY;
        factor *= Talents.given(level, player, target, source) * Crafts.given(player, target, source) * Bestiary.given(player, target) * Mastery.given(player, source);
        float lucky = Stat.ARCANE.worth(hero) * Stat.CRITICAL;
        if (lucky > 0 && level.getRandom().nextFloat() < lucky) {
            factor *= 1.5F;
            Fx.critical(level, target);
        }
        return factor;
    }

    private static float taken(ServerPlayer player, DamageSource source) {
        Hero hero = Hero.of(player);
        if (!hero.born()) return 1;
        float factor = 1;
        if (isMagic(source)) factor *= 1 - Stat.FAITH.worth(hero) * Stat.WARD;
        boolean fire = source.is(DamageTypeTags.IS_FIRE), cold = source.is(DamageTypeTags.IS_FREEZING) || DragonElement.of(source) == DragonElement.ICE;
        switch (hero.look().race()) {
            case DRAGONBORN -> factor *= cold ? 1.2F : DragonElement.of(source) != null || fire ? 0.6F : 1;
            case TIEFLING -> factor *= fire ? 0.3F : DragonElement.of(source) == DragonElement.WATER ? 1.25F : 1;
            case TRITON -> factor *= fire ? 1.25F : DragonElement.of(source) == DragonElement.WATER ? 0.5F : 1;
            case FAE -> factor *= iron(source) ? 1.2F : 1;
            case LYCAN -> factor *= silver(source) ? 1.35F : 1;
            case REVENANT -> factor *= fire ? 1.2F : cold ? 0.7F : 1;
            default -> {
            }
        }
        if (Traits.vocation(player) == Vocation.SMITH && fire) factor *= 0.8F;
        return factor;
    }

    private static boolean silver(DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        return weapon != null && BuiltInRegistries.ITEM.getKey(weapon.getItem()).getPath().contains("silver");
    }

    /** cold iron burns the small folk */
    private static boolean iron(DamageSource source) {
        ItemStack weapon = source.getWeaponItem();
        return weapon != null && BuiltInRegistries.ITEM.getKey(weapon.getItem()).getPath().contains("iron");
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Hero hero = Hero.of(player);
        if (!hero.born()) return;
        float factor = 1 + Stat.FAITH.worth(hero) * Stat.MENDING + Talents.heals(player);
        if (hero.look().race() == Race.TIEFLING) factor *= 0.85F;
        if (hero.look().race() == Race.REVENANT) factor *= 0.8F;
        if (hero.look().race() == Race.TRITON && player.isInWater()) factor *= 1.25F;
        event.setAmount(event.getAmount() * Math.max(0.1F, factor));
    }

    /** @return how much of what tires tires this player */
    public static float hunger(Player player) {
        Hero hero = Hero.of(player);
        if (!hero.born()) return 1;
        float factor = (1 - Stat.ENDURANCE.worth(hero) * Stat.STAMINA) * Talents.hunger(player);
        return factor * switch (hero.look().race()) {
            case REVENANT -> 0.5F;
            case DRAGONBORN, ORC -> 1.2F;
            default -> 1;
        };
    }

    @SubscribeEvent
    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getItem().has(DataComponents.FOOD)) return;
        if (Traits.vocation(player) == Vocation.COOK) player.heal(2);
        if (Traits.race(player) == Race.LYCAN && event.getItem().is(ItemTags.MEAT)) player.heal(2);
    }

    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        if (event.getEntity() instanceof Player player && Traits.race(player) == Race.TRITON) event.setCanBreathe(true);
    }

    /** The dead leave their own alone, until they are hit. Bosses do not care. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && Traits.race(player) == Race.REVENANT && event.getEntity() instanceof Mob mob && mob.is(EntityTypeTags.UNDEAD)
                && mob.getMaxHealth() < 100 && !mob.entityTags().contains("dragon_dungeons.mob") && mob.getLastHurtByMob() != player) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Applicable event) {
        if (event.getEntity() instanceof ServerPlayer player && Traits.race(player) == Race.REVENANT && event.getEffectInstance().is(MobEffects.POISON)) event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
    }

    /** Creepers are afraid of cats, also of tall ones. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Creeper creeper && !event.getLevel().isClientSide())
            creeper.goalSelector.addGoal(3, new AvoidEntityGoal<>(creeper, Player.class, p -> p instanceof Player player && Traits.race(player) == Race.FELINE, 6, 1, 1.2, _ -> true));
    }
}
