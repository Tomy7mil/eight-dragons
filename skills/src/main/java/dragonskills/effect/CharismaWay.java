package dragonskills.effect;

import dragonskills.DragonSkills;
import dragonskills.Skill;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The merchant, whom everybody owes something, and the captain, whom everybody follows. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class CharismaWay {
    private static final TagKey<Block> ROADS = TagKey.create(Registries.BLOCK, DragonSkills.id("roads"));
    private static final int FOCUS = 160, LEGEND_WAIT = 6000, PROTECT_WAIT = 1200;
    /** when somebody was covered for the last time */
    private static final Map<LivingEntity, Long> COVERED = new WeakHashMap<>();

    private CharismaWay() {
    }

    // ---- at the counter, also of the shops of other mods

    /** Something was bought. @return whether it does not count for what is left on the shelf */
    public static boolean bought(ServerPlayer player, ItemStack what, int emeralds) {
        if (Skill.FREE_GIFT.roll(player)) player.getInventory().placeItemBackInInventory(what.copyWithCount(1), Prediction.SERVER_ONLY);
        if (Skill.MERCHANT_PRINCE.has(player) && Memory.of(player).every(Skill.MERCHANT_PRINCE, Math.round(Skill.MERCHANT_PRINCE.value(player)))) {
            for (int left = emeralds; left > 0; left -= 64) player.getInventory().placeItemBackInInventory(new ItemStack(Items.EMERALD, Math.min(64, left)), Prediction.SERVER_ONLY);
            player.sendOverlayMessage(Component.translatable("message." + DragonSkills.ID + ".on_the_house", emeralds).withColor(0xF6D28C));
        }
        return Skill.ENDLESS_STOCK.roll(player);
    }

    /** Any deal at all. */
    public static void dealt(ServerPlayer player) {
        if (Skill.WISE_TRADER.has(player)) player.giveExperiencePoints(Math.round(Skill.WISE_TRADER.value(player)));
    }

    // ---- the band

    /** What the allies of a player do more to the one that the player hit last. */
    static float focused(LivingEntity attacker, LivingEntity target) {
        float best = 0;
        for (Player other : target.level().players()) {
            if (!(other instanceof ServerPlayer captain) || captain == attacker || !Skill.FOCUS_FIRE.has(captain)) continue;
            Memory memory = Memory.of(captain);
            if (target.getUUID().equals(memory.prey) && target.level().getGameTime() - memory.preyAt <= FOCUS && SocialSkills.ally(captain, attacker)) best = Math.max(best, Skill.FOCUS_FIRE.percent(captain));
        }
        return 1 + best;
    }

    /** Somebody has been hurt and lives: whoever leads them covers them. */
    static void cover(ServerLevel level, LivingEntity hurt, long now) {
        if (!Ways.inDanger(hurt) || now - COVERED.getOrDefault(hurt, Long.MIN_VALUE / 2) < PROTECT_WAIT) return;
        for (Player other : level.players()) {
            if (!(other instanceof ServerPlayer captain) || !Skill.PROTECTOR.has(captain) || captain.distanceToSqr(hurt) > 256 || !SocialSkills.ally(captain, hurt)) continue;
            int ticks = 20 * Math.round(Skill.PROTECTOR.value(captain));
            COVERED.put(hurt, now);
            hurt.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 1));
            hurt.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 1));
            Ways.sparks(level, ParticleTypes.HEART, hurt, 5);
            return;
        }
    }

    /** Nobody dies at the side of a legend. @return whether this one does not */
    static boolean saves(ServerLevel level, LivingEntity dying) {
        long now = level.getGameTime();
        for (Player other : level.players()) {
            if (!(other instanceof ServerPlayer legend) || legend == dying || !Skill.LIVING_LEGEND.has(legend) || !legend.isAlive() || legend.distanceToSqr(dying) > 256 || !SocialSkills.ally(legend, dying) || !Memory.of(legend).may(Skill.LIVING_LEGEND, now, LEGEND_WAIT)) continue;
            dying.setHealth(dying.getMaxHealth() * 0.25F);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, dying.getX(), dying.getY(0.5), dying.getZ(), 50, 0.5, 0.7, 0.5, 0.3);
            level.playSound(null, dying, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 1.2F);
            legend.sendOverlayMessage(Component.translatable("message." + DragonSkills.ID + ".legend", dying.getDisplayName()).withColor(0xF6D28C));
            return true;
        }
        return false;
    }

    static void tick(ServerLevel level, ServerPlayer player, Memory memory, long now) {
        if (player.onGround() || !Skill.ROAD_WALKER.has(player)) {
            boolean road = Skill.ROAD_WALKER.has(player) && (level.getBlockState(player.getOnPos()).is(ROADS) || level.getBlockState(player.blockPosition()).is(ROADS));
            Ways.lend(player, Attributes.MOVEMENT_SPEED, Skill.ROAD_WALKER, road ? Skill.ROAD_WALKER.percent(player) : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
        if (player.tickCount % 20 != 4) return;
        List<LivingEntity> allies = Skill.BAND_HEART.has(player) || Skill.FIELD_MEDIC.has(player) ? Ways.allies(player, 16) : List.of();
        Ways.lend(player, Attributes.MAX_HEALTH, Skill.BAND_HEART, Math.min(4, allies.size()) * Skill.BAND_HEART.value(player), AttributeModifier.Operation.ADD_VALUE);
        if (Skill.FIELD_MEDIC.has(player) && player.tickCount % 80 == 4) for (LivingEntity friend : allies) if (friend.distanceToSqr(player) <= 64 && friend.getHealth() < friend.getMaxHealth()) friend.heal(Skill.FIELD_MEDIC.value(player));
        if (Skill.AMONG_PEOPLE.has(player) && player.getHealth() < player.getMaxHealth() && now - memory.foughtAt >= 100 && memory.may(Skill.AMONG_PEOPLE, now, 20 * Math.round(Skill.AMONG_PEOPLE.value(player)) - 5)
                && level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16), CharismaWay::person).size() >= 4) player.heal(1);
    }

    private static boolean person(LivingEntity e) {
        return e.isAlive() && (e instanceof AbstractVillager || !(e instanceof Enemy) && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("dragon_realms"));
    }

    /** The small ones think twice: each of them has made up its mind for good. */
    @SubscribeEvent
    public static void onDare(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && event.getEntity() instanceof Mob mob && mob instanceof Enemy && mob.getMaxHealth() <= 24 && mob.getLastHurtByMob() != player && Skill.PRESENCE.has(player)
                && Math.floorMod(mob.getUUID().hashCode(), 100) < Skill.PRESENCE.value(player)) event.setCanceled(true);
    }
}
