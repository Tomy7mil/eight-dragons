package olympus.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import olympus.Content;
import olympus.Olympus;
import olympus.Theme;
import olympus.Wrath;
import olympus.boss.Boss;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;

/** What shields, armour and the worn gifts do by themselves. */
@EventBusSubscriber(modid = Olympus.ID)
public final class Boons {
    private Boons() {
    }

    /** @return true once, and then not again until the ticks have passed */
    private static boolean ready(LivingEntity player, String what, int ticks) {
        long now = player.level().getGameTime(), last = player.getPersistentData().getLongOr("olympus_wrath." + what, -100000);
        if (now >= last && now - last < ticks) return false;
        player.getPersistentData().putLong("olympus_wrath." + what, now);
        return true;
    }

    // ---- the helm of Hades

    private static boolean veiled(Player player) {
        return player.isShiftKeyDown() && player.hasEffect(MobEffects.INVISIBILITY) && WornItem.has(player, Gift.HADES_HELM);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player p = event.getEntity();
        if (!(p.level() instanceof ServerLevel level) || p.tickCount % 10 != 0) return;
        if (WornItem.has(p, Gift.HADES_HELM)) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
            if (p.isShiftKeyDown() && level.getGameTime() - p.getPersistentData().getLongOr("olympus_wrath.seen", -1000) > 80) {
                if (!p.hasEffect(MobEffects.INVISIBILITY)) {
                    Payloads.fx(level, FxKind.IMPACT, Theme.SOUL, p.position().add(0, 1, 0), 1.1F, 12);
                    level.playSound(null, p.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
                }
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 24, 0, true, false, false));
            }
        }
        if (WornItem.has(p, Gift.GOLDEN_FLEECE)) {
            if (p.tickCount % 40 == 0 && p.getHealth() < p.getMaxHealth() && p.tickCount - p.getLastHurtByMobTimestamp() > 60) p.heal(1);
            if (p.getHealth() < p.getMaxHealth() * 0.3F && p.isAlive() && ready(p, "fleece", 2400)) for (LivingEntity friend : Powers.friends(level, p, 8)) {
                friend.heal(friend.getMaxHealth() * 0.5F);
                Payloads.fx(level, FxKind.HEAL, Theme.GOLD, friend.position(), Vec3.ZERO, 1.6F, 0, 20, friend.getId());
                level.playSound(null, friend.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
            }
        }
        if (p.tickCount % 200 == 0 && WornItem.has(p, Gift.DRAUPNIR)) drip(level, p);
        if (WornItem.has(p, Gift.TYPHON_HEART)) p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, true, false, false));
    }

    // ---- for those who go with a player and wear such a thing: what does not ask for the keys of one

    /** Whether it is one of the people at the side of a player, who wear what players wear. */
    private static boolean mate(LivingEntity who) {
        return !(who instanceof Player) && who instanceof net.minecraft.world.entity.OwnableEntity && top.theillusivec4.curios.api.CuriosApi.getCuriosInventoryOrNull(who) != null;
    }

    private static boolean beside(LivingEntity who, LivingEntity e) {
        return e == who || e instanceof Player || who.isAlliedTo(e);
    }

    @SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity who) || who.tickCount % 20 != 0 || !(who.level() instanceof ServerLevel level) || !who.isAlive() || !mate(who)) return;
        if (WornItem.has(who, Gift.TYPHON_HEART)) who.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, false));
        if (!WornItem.has(who, Gift.GOLDEN_FLEECE)) return;
        if (who.tickCount % 40 == 0 && who.getHealth() < who.getMaxHealth() && who.tickCount - who.getLastHurtByMobTimestamp() > 60) who.heal(1);
        if (who.getHealth() < who.getMaxHealth() * 0.3F && ready(who, "fleece", 2400)) for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, who.getBoundingBox().inflate(8), e -> e.isAlive() && beside(who, e))) {
            friend.heal(friend.getMaxHealth() * 0.5F);
            Payloads.fx(level, FxKind.HEAL, Theme.GOLD, friend.position(), Vec3.ZERO, 1.6F, 0, 20, friend.getId());
            level.playSound(null, friend.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
    }

    /** Every ninth night eight rings of the same weight drip from it. */
    private static void drip(ServerLevel level, Player p) {
        long day = level.getServer().overworld().getGameTime() / 24000, last = p.getPersistentData().getLongOr("olympus_wrath.draupnir", -1);
        if (last < 0 || last > day) {
            p.getPersistentData().putLong("olympus_wrath.draupnir", day);
            return;
        }
        if (day - last < 9) return;
        p.getPersistentData().putLong("olympus_wrath.draupnir", day);
        p.spawnAtLocation(level, new net.minecraft.world.item.ItemStack(Treasure.ARM_RING.get(), 8));
        level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 0.8F);
        if (p instanceof net.minecraft.server.level.ServerPlayer player) player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.olympus_wrath.draupnir"));
    }

    /** and one of every nine enemies leaves silver to whoever wears it */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!(dead.level() instanceof ServerLevel level) || !(event.getSource().getEntity() instanceof LivingEntity p) || !(dead instanceof net.minecraft.world.entity.monster.Enemy) || p.getRandom().nextInt(9) != 0 || !WornItem.has(p, Gift.DRAUPNIR)) return;
        var silver = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath("iceandfire", "silver_ingot"));
        silver.ifPresent(item -> dead.spawnAtLocation(level, new net.minecraft.world.item.ItemStack(item)));
    }

    // ---- the shoes of Loki

    /** Hurt badly, one is somewhere else, and what they strike is a reflection. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) || !p.isAlive() || p.getHealth() > p.getMaxHealth() * 0.4F || !(event.getSource().getEntity() instanceof LivingEntity) || !WornItem.has(p, Gift.LOKI_SHOES) || !ready(p, "reflection", 1200)) return;
        olympus.entity.Decoy.leave(p);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof Player player && !(event.getEntity() instanceof Boss) && veiled(player)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player p = event.getEntity();
        if (p.level().isClientSide() || !WornItem.has(p, Gift.HADES_HELM)) return;
        p.getPersistentData().putLong("olympus_wrath.seen", p.level().getGameTime());
        if (p.hasEffect(MobEffects.INVISIBILITY)) p.removeEffect(MobEffects.INVISIBILITY);
    }

    // ---- blows

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)) return;
        if (event.getSource().getEntity() instanceof Player attacker && attacker != target) {
            if (target instanceof Boss && ArmorItem.worn(attacker, true) >= 2) event.setAmount(event.getAmount() * 1.15F);
            if (event.getSource().isDirect() && attacker.getRandom().nextInt(6) == 0 && ArmorItem.worn(attacker, true) == 4 && ready(attacker, "smite", 30)) {
                Payloads.fx(level, FxKind.STRIKE, Theme.THUNDER, target.position(), 1.6F, 12);
                level.playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
                event.setAmount(event.getAmount() + 8);
            }
        }
        if (!(target instanceof Player p)) {
            if (mate(target)) shielded(level, target, event);
            return;
        }
        boolean shot = event.getSource().is(DamageTypeTags.IS_PROJECTILE);
        if (WornItem.has(p, Gift.NEMEAN_PELT)) event.setAmount(event.getAmount() * (shot ? 0.4F : event.getSource().isDirect() ? 0.9F : 1));
        int bronze = ArmorItem.worn(p, false);
        if (bronze >= 2 && shot) event.setAmount(event.getAmount() * 0.75F);
        if (bronze == 4 && event.getAmount() > 4 && ready(p, "ward", 200)) {
            event.setAmount(event.getAmount() * 0.3F);
            Payloads.fx(level, FxKind.IMPACT, Theme.GOLD, p.position().add(0, 1, 0), 1.6F, 14);
            level.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1, 0.6F);
        }
        if (WornItem.has(p, Gift.TYPHON_HEART) && event.getSource().getEntity() != null && p.getHealth() - event.getAmount() < p.getMaxHealth() * 0.4F && ready(p, "heart", 700)) {
            Payloads.fx(level, FxKind.ERUPT, Theme.FIRE, p.position(), 3.4F, 26);
            level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
            for (LivingEntity e : Wrath.near(p, level, p.position(), 6, 4)) if (Wrath.hit(Theme.FIRE, p, p, e, 18, 1.2, 0.6)) e.igniteForSeconds(6);
            Zone.place(p, Zone.Kind.FLAMES, Theme.FIRE, Wrath.floor(level, p.position()), 5, 120, 4);
        }
    }

    /** The pelt and the heart, for the people of a player: the fire only finds what is hostile. */
    private static void shielded(ServerLevel level, LivingEntity who, LivingIncomingDamageEvent event) {
        if (WornItem.has(who, Gift.NEMEAN_PELT)) event.setAmount(event.getAmount() * (event.getSource().is(DamageTypeTags.IS_PROJECTILE) ? 0.4F : event.getSource().isDirect() ? 0.9F : 1));
        if (event.getSource().getEntity() == null || who.getHealth() - event.getAmount() >= who.getMaxHealth() * 0.4F || !WornItem.has(who, Gift.TYPHON_HEART) || !ready(who, "heart", 700)) return;
        Payloads.fx(level, FxKind.ERUPT, Theme.FIRE, who.position(), 3.4F, 26);
        level.playSound(null, who.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2F, 0.6F);
        for (LivingEntity e : Wrath.near(who, level, who.position(), 6, 4)) if (e instanceof net.minecraft.world.entity.monster.Enemy && !beside(who, e) && Wrath.hit(Theme.FIRE, who, who, e, 18, 1.2, 0.6)) e.igniteForSeconds(6);
    }

    @SubscribeEvent
    public static void onBlock(LivingShieldBlockEvent event) {
        LivingEntity user = event.getEntity();
        if (!event.getBlocked() || !(user instanceof Player p) || !(p.level() instanceof ServerLevel level) || !(p.getUseItem().getItem() instanceof MirrorItem mirror)) return;
        if (!(event.getDamageSource().getEntity() instanceof LivingEntity attacker) || !Wrath.canHit(p, attacker)) return;
        Vec3 look = p.getLookAngle();
        if (mirror.gift == Gift.AEGIS && attacker.distanceTo(p) < 12 && ready(p, "aegis", 160)) {
            Payloads.fx(level, FxKind.GAZE, Theme.VENOM, p.getEyePosition(), look, 9, 30, 14, p.getId());
            for (LivingEntity e : Wrath.near(p, level, p.position(), 9, 5)) {
                if (e.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize().dot(look) < 0.7) continue;
                if (e instanceof Boss boss) boss.weaken(boss, MobEffects.SLOWNESS, 40, 1);
                else e.addEffect(new MobEffectInstance(Content.PETRIFIED, 60, 0, false, false, true));
                Payloads.fx(level, FxKind.PETRIFY, Theme.VENOM, e.position(), 1, 20);
            }
            return;
        }
        Payloads.fx(level, FxKind.BEAM, Theme.GOLD, p.getEyePosition().add(look.scale(0.6)).add(0, -0.4, 0), attacker.getBoundingBox().getCenter(), 0.08F, 0, 9, -1);
        Wrath.hit(Theme.GOLD, p, p, attacker, Math.min(20, event.getBlockedDamage() * (mirror.gift == Gift.AEGIS ? 0.6F : 0.4F)), 0.2, 0.1);
    }

    /** once in a while the gold of Olympus does not let its owner die */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player p) || !(p.level() instanceof ServerLevel level) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || ArmorItem.worn(p, true) < 4 || !ready(p, "rebirth", 6000)) return;
        event.setCanceled(true);
        p.setHealth(p.getMaxHealth() * 0.5F);
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2));
        p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 3));
        Payloads.fx(level, FxKind.PILLAR, Theme.GOLD, p.position(), 1.6F, 30);
        Payloads.fx(level, FxKind.SHOCKWAVE, Theme.GOLD, p.position(), 6, 12);
        level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1, 0.8F);
    }

    // ---- the sandals of Hermes

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if ((event.getEntity() instanceof Player || mate(event.getEntity())) && WornItem.has(event.getEntity(), Gift.HERMES_SANDALS)) event.setCanceled(true);
    }

    /** the second jump, that the client asks for */
    public static void leap(Player p) {
        if (!Powers.canLeap(p) || !WornItem.has(p, Gift.HERMES_SANDALS) || !(p.level() instanceof ServerLevel level)) return;
        p.resetFallDistance();
        Payloads.fx(level, FxKind.IMPACT, Theme.WIND, p.position(), 1.2F, 12);
        level.playSound(null, p.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.6F, 1.5F);
    }
}
