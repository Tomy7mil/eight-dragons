package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The ranger, at home in the woods, and the marksman, who needs one arrow. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class ArcherWay {
    static final String ONE = DragonSkills.ID + ":one_arrow", STORM = DragonSkills.ID + ":storm";
    private static final int ROW = 5, PAUSE = 80;

    private ArcherWay() {
    }

    static float given(ServerPlayer player, LivingEntity target, DamageSource source, Ways.Blow blow, Memory memory, long now) {
        if (blow != Ways.Blow.SHOT) return 0;
        float sum = target.getBbHeight() > 2.5F ? Skill.GIANT_HUNTER.percent(player) : 0;
        if (source.getDirectEntity() != null && source.getDirectEntity().getY() >= target.getY() + target.getBbHeight() * 0.75) sum += Skill.HEAD_SHOT.percent(player);
        if (source.getWeaponItem() != null && source.getWeaponItem().getItem() instanceof CrossbowItem) sum += Skill.CROSSBOWMAN.percent(player);
        if (now - memory.hurtAt >= PAUSE) sum += Skill.COLD_BLOOD.percent(player);
        if (target instanceof Mob mob && mob.getTarget() != player) sum += Skill.SHADOW_SHOT.percent(player);
        return sum;
    }

    static float burst(DamageSource source, ServerPlayer player) {
        return source.getDirectEntity() instanceof AbstractArrow arrow && arrow.entityTags().contains(ONE) ? 1 + Skill.ONE_ARROW.percent(player) : 1;
    }

    /** Share of the armour that arrows do not notice. */
    static float pierces(ServerPlayer player, DamageSource source) {
        return Ways.Blow.of(source) == Ways.Blow.SHOT ? Skill.PIERCING_TIP.percent(player) : 0;
    }

    /** An arrow leaves the string. @param more whether it is one that a skill sent after it */
    static void shot(ServerPlayer player, AbstractArrow arrow, boolean more) {
        Memory memory = Memory.of(player);
        long now = player.level().getGameTime();
        if (more) {
            arrow.removeTag(ONE);
            return;
        }
        if (Skill.ONE_ARROW.has(player) && now - memory.shotAt >= PAUSE) arrow.addTag(ONE);
        memory.shotAt = now;
        if (memory.on(Skill.WILD_HUNT, now) && arrow.pickup == AbstractArrow.Pickup.ALLOWED && !player.isCreative()) {
            ItemStack back = arrow.getPickupItemStackOrigin().copyWithCount(1);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            Ways.after(player.level(), () -> player.getInventory().placeItemBackInInventory(back, Prediction.SERVER_ONLY));
        }
        if (Skill.ARROW_STORM.has(player) && memory.found >= ROW) {
            memory.found = 0;
            arrow.addTag(STORM);
            for (int yaw : new int[]{-10, -5, 5, 10}) ArcherSkills.follow(player, arrow, yaw, 1);
            player.level().playSound(null, player, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
        }
    }

    static void afterHit(ServerLevel level, ServerPlayer player, LivingEntity target, DamageSource source, float damage) {
        if (source.getDirectEntity() instanceof AbstractArrow arrow && !arrow.entityTags().contains(STORM)) Memory.of(player).found++;
        if (target.isAlive() && Skill.PINNING_SHOT.roll(player)) target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), player);
        if (!Skill.RICOCHET.roll(player)) return;
        Ways.foes(player, target.position(), 8).stream().filter(e -> e != target && target.hasLineOfSight(e)).findFirst().ifPresent(next -> {
            Vec3 from = target.position().add(0, target.getBbHeight() * 0.6, 0), way = next.position().add(0, next.getBbHeight() * 0.6, 0).subtract(from);
            for (double d = 0; d < 1; d += 0.06) level.sendParticles(ParticleTypes.CRIT, from.x + way.x * d, from.y + way.y * d, from.z + way.z * d, 1, 0, 0, 0, 0);
            level.playSound(null, target, SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 0.8F, 1.6F);
            Ways.strike(level, player, next, damage / 2);
        });
    }

    /** An arrow that finds nobody ends the row. */
    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (event.getRayTraceResult().getType() == HitResult.Type.BLOCK && event.getProjectile() instanceof AbstractArrow arrow && arrow.getOwner() instanceof ServerPlayer player && arrow.pickup != AbstractArrow.Pickup.DISALLOWED) Memory.of(player).found = 0;
    }

    static void killed(ServerPlayer player, long now) {
        if (!Skill.WILD_HUNT.has(player)) return;
        int ticks = 20 * Math.round(Skill.WILD_HUNT.value(player));
        Memory.of(player).last(Skill.WILD_HUNT, now + ticks);
        // the bow of the client has to know as well: it looks at this
        player.addEffect(new MobEffectInstance(DragonSkills.WILD_HUNT, ticks, 0, false, false, true));
    }

    static float draws(Player player) {
        return player.hasEffect(DragonSkills.WILD_HUNT) ? 0.25F : 0;
    }

    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getCrafting().is(ItemTags.ARROWS) || !Skill.FLETCHER.has(player)) return;
        // so many more for every four of them
        int more = Math.round(event.getCrafting().getCount() / 4F * Skill.FLETCHER.value(player));
        if (more > 0) player.getInventory().placeItemBackInInventory(event.getCrafting().copyWithCount(Math.min(64, more)), Prediction.SERVER_ONLY);
    }

    // ---- in the woods

    private static boolean covered(Player player) {
        BlockState feet = player.level().getBlockState(player.blockPosition()), head = player.level().getBlockState(player.blockPosition().above());
        for (BlockState state : new BlockState[]{feet, head}) if (state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.is(BlockTags.REPLACEABLE_BY_TREES) || state.is(BlockTags.CROPS)) return true;
        var biome = player.level().getBiome(player.blockPosition());
        return biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_JUNGLE) || biome.is(BiomeTags.IS_TAIGA);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onSight(LivingEvent.LivingVisibilityEvent event) {
        if (event.getEntity() instanceof Player player && player.isCrouching() && Skill.CAMOUFLAGE.has(player) && covered(player)) event.modifyVisibility(1 - Skill.CAMOUFLAGE.percent(player));
    }

    static void tick(ServerLevel level, ServerPlayer player) {
        // in the middle of a jump one is still on the way
        if (!player.onGround() && Skill.FOREST_FEET.has(player) && !player.isInWater()) return;
        BlockState below = level.getBlockState(player.getOnPos());
        boolean wild = Skill.FOREST_FEET.has(player) && player.onGround() && level.canSeeSky(player.blockPosition()) && (below.is(BlockTags.DIRT) || below.is(BlockTags.GRASS_BLOCKS) || below.is(BlockTags.SAND) || below.is(BlockTags.SNOW) || below.is(BlockTags.LEAVES));
        Ways.lend(player, Attributes.MOVEMENT_SPEED, Skill.FOREST_FEET, wild ? Skill.FOREST_FEET.percent(player) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
}
