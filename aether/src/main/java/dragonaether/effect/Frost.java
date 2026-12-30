package dragonaether.effect;

import dragonaether.Content;
import dragonaether.DragonAether;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Burning, but with cold. Whoever was in white fire or in liquid aether goes on burning with frost when they are out of it, for as long as with fire and with lava, and it hurts as much and as often.
 * Water puts it out, rain, a real flame and whatever is warm. When it is over, nothing is left of it.
 */
@EventBusSubscriber(modid = DragonAether.ID)
public final class Frost {
    /** the seconds of the game: a fire, lava, a small ball of fire */
    public static final float FIRE = 8, LAVA = 15, SHOT = 5;
    private static final TagKey<Block> WARM = TagKey.create(Registries.BLOCK, DragonAether.id("warms"));
    /** a player may walk through a fire for a moment before it takes hold of them */
    private static final int GRACE = 20;

    private Frost() {
    }

    private static int left(LivingEntity who) {
        return who.hasData(Content.FROST) ? who.getData(Content.FROST) : 0;
    }

    private static void set(LivingEntity who, int ticks) {
        if (ticks == 0) who.removeData(Content.FROST);
        else who.setData(Content.FROST, ticks);
        boolean burns = ticks > 0;
        if (burns != who.hasData(Content.FROSTED)) {
            if (burns) who.setData(Content.FROSTED, true);
            else who.removeData(Content.FROSTED);
        }
    }

    /** On both sides: whether somebody burns with frost now. */
    public static boolean on(Entity who) {
        return who.hasData(Content.FROSTED);
    }

    /** How many ticks it goes on. */
    public static int ticks(LivingEntity who) {
        return Math.max(0, left(who));
    }

    /** As {@link Entity#igniteForSeconds}: it only gets longer. What shortens a fire shortens this too, and warm clothes do. */
    public static void ignite(LivingEntity who, float seconds) {
        if (who.level().isClientSide() || Colds.safe(who) || who instanceof Player p && p.getAbilities().invulnerable) return;
        int warm = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) if (slot.isArmor() && who.getItemBySlot(slot).is(ItemTags.FREEZE_IMMUNE_WEARABLES)) warm++;
        int ticks = Mth.ceil(seconds * 20 * who.getAttributeValue(Attributes.BURNING_TIME) * (1 - 0.15F * warm));
        if (left(who) < ticks) set(who, ticks);
        who.clearFire();
    }

    /** To stand in white fire: the game's own numbers for standing in a fire. */
    public static void stand(LivingEntity who) {
        if (Colds.safe(who)) return;
        int ticks = left(who);
        if (who instanceof Player && ticks <= 0) {
            ticks = (who.hasData(Content.FROST) ? ticks : -GRACE) + 1;
            if (ticks < 0) {
                who.setData(Content.FROST, ticks);
                return;
            }
        } else if (who instanceof Player) set(who, ticks + who.getRandom().nextInt(1, 3));
        ignite(who, FIRE);
    }

    public static void douse(LivingEntity who) {
        if (who.hasData(Content.FROST) || who.hasData(Content.FROSTED)) set(who, 0);
    }

    private static boolean warmed(LivingEntity who) {
        if (who.isInWaterOrRain() || who.getRemainingFireTicks() > 0 || who.isInLava()) return true;
        return who.tickCount % 5 == 0 && (warm(who.getInBlockState()) || warm(who.getBlockStateOn()));
    }

    private static boolean warm(BlockState state) {
        return state.is(WARM) && (!state.hasProperty(CampfireBlock.LIT) || state.getValue(CampfireBlock.LIT));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity who) || !who.hasData(Content.FROST) || !(who.level() instanceof ServerLevel level)) return;
        int ticks = left(who);
        if (ticks < 0) {
            // it has not taken hold yet, and whoever is out again has the whole moment once more
            if (!who.getInBlockState().is(dragonaether.block.Works.WHITE_FIRE.get())) set(who, 0);
            return;
        }
        if (Colds.safe(who)) {
            set(who, 0);
            return;
        }
        if (warmed(who)) {
            set(who, 0);
            level.playSound(null, who.getX(), who.getY(), who.getZ(), SoundEvents.GENERIC_EXTINGUISH_FIRE, who.getSoundSource(), 0.5F, 1.8F);
            level.sendParticles(ParticleTypes.CLOUD, who.getX(), who.getY(0.5), who.getZ(), 6, 0.25, 0.4, 0.25, 0.01);
            return;
        }
        if (ticks % 20 == 0 && !level.getFluidState(who.blockPosition()).is(dragonaether.block.LiquidAether.TAG)) who.hurtServer(level, Colds.source(level, Colds.FROSTBURN, null, null), 1);
        set(who, ticks - 1);
    }

    /** Protection against fire is protection against this one too: eight parts of a hundred for every level, as there. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(Colds.FROSTS) || event.getSource().is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) return;
        LivingEntity who = event.getEntity();
        var kind = who.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(Enchantments.FIRE_PROTECTION);
        if (kind.isEmpty()) return;
        int levels = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) if (slot.isArmor()) levels += EnchantmentHelper.getItemEnchantmentLevel(kind.get(), who.getItemBySlot(slot));
        if (levels > 0) event.setAmount(event.getAmount() * (1 - Math.min(0.8F, 0.08F * levels)));
    }
}
