package dragonskills.effect;

import com.iafenvoy.iceandfire.config.IafCommonConfig;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.DragonEggEntity;
import com.iafenvoy.iceandfire.item.block.entity.EggInIceBlockEntity;
import com.iafenvoy.iceandfire.registry.IafDamageTypes;
import dragonskills.DragonSkills;
import dragonskills.Progress;
import dragonskills.Skill;
import net.minecraft.ChatFormatting;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Own creatures, above all the dragons. */
@EventBusSubscriber(modid = DragonSkills.ID)
public final class TamerSkills {
    private static final int DAY = 24000, SAVE_WAIT = 12000;
    private static final Map<UUID, Long> SAVED = new HashMap<>();

    private TamerSkills() {
    }

    static void forget() {
        SAVED.clear();
    }

    private static final net.minecraft.resources.Identifier SADDLE = DragonSkills.id("swift_saddle");

    /** Whatever one rides feels who is on top, and forgets it when they are gone. */
    @SubscribeEvent
    public static void onMount(net.neoforged.neoforge.event.entity.EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityMounting() instanceof ServerPlayer && event.getEntityBeingMounted() instanceof LivingEntity mount) spur(mount, 0);
    }

    private static void spur(LivingEntity mount, float more) {
        for (var kind : List.of(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, net.minecraft.world.entity.ai.attributes.Attributes.FLYING_SPEED)) {
            var speed = mount.getAttribute(kind);
            if (speed == null) continue;
            if (more <= 0) speed.removeModifier(SADDLE);
            else if (speed.getModifier(SADDLE) == null || speed.getModifier(SADDLE).amount() != more)
                speed.addOrUpdateTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(SADDLE, more, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    static float given(ServerPlayer owner, LivingEntity pet, DamageSource source) {
        float factor = 1 + Skill.BOND.percent(owner);
        if (source.is(IafDamageTypes.DRAGON_BREATH)) factor *= 1 + Skill.FIERCE_BREATH.percent(owner) * (pet.hasPassenger(owner) ? 2 : 1);
        if (Skill.DRAGON_SOUL.has(owner) && pet instanceof DragonBaseEntity && pet.distanceTo(owner) < 24) factor *= 1 + Skill.DRAGON_SOUL.percent(owner);
        return factor;
    }

    /** The dragon that makes its owner stronger by being near. */
    @Nullable
    static DragonBaseEntity soulmate(ServerPlayer player) {
        return Skill.DRAGON_SOUL.has(player) ? player.level().getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(24),
                d -> d.isAlive() && !d.isModelDead() && d.isOwnedBy(player)).stream().findFirst().orElse(null) : null;
    }

    static boolean save(ServerLevel level, ServerPlayer owner, DragonBaseEntity dragon) {
        long now = level.getGameTime();
        if (!Skill.DRAGON_SOUL.has(owner) || dragon.isModelDead() || now - SAVED.getOrDefault(dragon.getUUID(), Long.MIN_VALUE / 2) < SAVE_WAIT) return false;
        SAVED.put(dragon.getUUID(), now);
        dragon.setHealth(dragon.getMaxHealth() * 0.25F);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, dragon.getX(), dragon.getY(0.5), dragon.getZ(), 80, dragon.getBbWidth() / 2, dragon.getBbHeight() / 2, dragon.getBbWidth() / 2, 0.3);
        level.playSound(null, dragon, SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 1, 0.8F);
        owner.sendOverlayMessage(Component.translatable("message." + DragonSkills.ID + ".dragon_saved", dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || player.isSpectator()) return;
        ServerLevel level = player.level();
        if (player.getVehicle() instanceof LivingEntity mount && Skill.SWIFT_SADDLE.has(player) && mount.getControllingPassenger() == player) spur(mount, Skill.SWIFT_SADDLE.percent(player));
        float growth = Skill.NURSERY.percent(player), belly = Skill.FULL_BELLY.percent(player), heal = Skill.LIFE_TIE.percent(player), eggs = Skill.INCUBATOR.percent(player);
        int extra = Math.round(20 * growth);
        if (eggs > 0) for (DragonEggEntity egg : level.getEntitiesOfClass(DragonEggEntity.class, player.getBoundingBox().inflate(24), DragonEggEntity::isLocationValid))
            egg.setDragonAge(egg.getDragonAge() + Math.round(20 * eggs));
        if (eggs > 0) warmIce(level, player, Math.round(20 * eggs));
        if (player.tickCount % 1200 == 0 && Skill.DRAGON_GIFTS.has(player)) gift(level, player);
        if (growth <= 0 && belly <= 0 && heal <= 0) return;
        for (LivingEntity pet : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32), e -> e != player && e.isAlive())) {
            if (pet instanceof AgeableMob baby && !(pet instanceof DragonBaseEntity) && baby.getAge() < 0 && extra > 0) baby.setAge(Math.min(0, baby.getAge() + extra));
            if (Combat.owner(pet) != player) continue;
            if (heal > 0 && player.tickCount % 60 == 0 && pet.getHealth() < pet.getMaxHealth()) pet.heal(pet.getMaxHealth() * heal);
            if (!(pet instanceof DragonBaseEntity dragon) || dragon.isModelDead()) continue;
            if (extra > 0 && !dragon.isAgingDisabled()) grow(dragon, extra);
            int rate = IafCommonConfig.INSTANCE.dragon.hungerTickRate.getValue();
            if (belly > 0 && rate > 0 && dragon.getHunger() > 0 && dragon.getHunger() < 100 && player.getRandom().nextFloat() < 20F / rate * belly) dragon.setHunger(dragon.getHunger() + 1);
        }
    }

    /** The eggs of ice wait inside of a block, not as something that lies there. */
    private static void warmIce(ServerLevel level, ServerPlayer player, int ticks) {
        for (int x = SectionPos.blockToSectionCoord(player.getBlockX() - 24); x <= SectionPos.blockToSectionCoord(player.getBlockX() + 24); x++)
            for (int z = SectionPos.blockToSectionCoord(player.getBlockZ() - 24); z <= SectionPos.blockToSectionCoord(player.getBlockZ() + 24); z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity block : chunk.getBlockEntities().values())
                    if (block instanceof EggInIceBlockEntity egg && block.getBlockPos().closerToCenterThan(player.position(), 24)) egg.age += ticks;
            }
    }

    private static void grow(DragonBaseEntity dragon, int ticks) {
        int before = dragon.getAgeInTicks(), after = before + ticks;
        dragon.setAgeInTicks(after);
        // the dragon only looks at its size when a day is over, and this may jump over that tick
        if (before / DAY != after / DAY && after % DAY != 0) dragon.growDragon(0);
    }

    /** Once a minute: a scale from a dragon that is awake, grown and fed. */
    private static void gift(ServerLevel level, ServerPlayer player) {
        for (DragonBaseEntity dragon : level.getEntitiesOfClass(DragonBaseEntity.class, player.getBoundingBox().inflate(24),
                d -> d.isAlive() && !d.isModelDead() && !d.isSleeping() && d.isOwnedBy(player) && d.getDragonStage() >= 2 && d.getHunger() >= 50)) {
            if (!Skill.DRAGON_GIFTS.roll(player)) continue;
            dragon.spawnAtLocation(level, new ItemStack(dragon.getDragonColor().getScaleItem()));
            level.playSound(null, dragon, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.NEUTRAL, 1, 1.3F);
            player.sendOverlayMessage(Component.translatable("message." + DragonSkills.ID + ".gift", dragon.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ---- experience

    @SubscribeEvent
    public static void onTame(AnimalTameEvent event) {
        Progress.gain(event.getTamer(), "tame", 25);
    }

    @SubscribeEvent
    public static void onBaby(BabyEntitySpawnEvent event) {
        Progress.gain(event.getCausedByPlayer(), "breed", 8);
    }

    /** A dragon out of its egg. */
    @SubscribeEvent
    public static void onHatch(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && event.getLevel() instanceof ServerLevel && event.getEntity() instanceof DragonBaseEntity dragon && dragon.getAgeInTicks() < 20 && dragon.tickCount == 0)
            event.getLevel().getServer().execute(() -> {
                if (Combat.owner(dragon) instanceof ServerPlayer owner) Progress.gain(owner, "hatch", 120);
            });
    }
}
