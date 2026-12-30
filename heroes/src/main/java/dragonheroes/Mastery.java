package dragonheroes;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Weapons that are used teach their use: a little more damage with each level, blows that strike true, and a final blow after three good ones. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Mastery {
    /** blows in a row for the final one, and ticks that may pass between them */
    private static final int ROW = 4, APART = 60;

    private static final class Streak {
        Weapon weapon;
        int blows, at;
    }

    private static final Map<UUID, Streak> STREAKS = new HashMap<>();
    /** the blows of a final blow are no blows */
    private static boolean busy;

    private Mastery() {
    }

    static float given(ServerPlayer player, DamageSource source) {
        Weapon weapon = busy ? null : Weapon.of(source, player);
        if (weapon == null) return 1;
        int level = weapon.level(player);
        float factor = 1 + level * Weapon.EACH;
        if (level >= Weapon.TRUE && player.getRandom().nextFloat() < 0.06F) factor *= 1.5F;
        return factor;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (busy || !(target.level() instanceof ServerLevel level) || !(source.getEntity() instanceof ServerPlayer player) || target == player || event.getInflictedDamage() <= 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Weapon weapon = Weapon.of(source, player);
        if (weapon == null) return;
        Streak streak = STREAKS.computeIfAbsent(player.getUUID(), _ -> new Streak());
        // everybody that one blow hits is one blow
        if (streak.weapon == weapon && streak.at == player.tickCount) return;
        learn(player, weapon, Math.min(12, event.getInflictedDamage()));
        if (weapon.level(player) < Weapon.FINAL) return;
        // a wave of the hand is no blow
        if (weapon != Weapon.STAFF && weapon != Weapon.BOW && event.getInflictedDamage() < player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.25) return;
        boolean row = streak.weapon == weapon && player.tickCount >= streak.at && player.tickCount - streak.at <= APART;
        streak.weapon = weapon;
        streak.at = player.tickCount;
        streak.blows = row ? streak.blows + 1 : 1;
        if (streak.blows < ROW) return;
        streak.blows = 0;
        busy = true;
        try {
            finish(level, player, weapon, target, event.getInflictedDamage() * (weapon.level(player) >= Weapon.BETTER ? 1.5F : 1));
        } finally {
            busy = false;
        }
    }

    private static void learn(ServerPlayer player, Weapon weapon, float amount) {
        if (player.isCreative() || player.isSpectator()) return;
        Map<String, Integer> all = new HashMap<>(player.getData(Content.MASTERY));
        int before = all.getOrDefault(weapon.id(), 0), now = before + Math.max(1, Math.round(amount)), level = Weapon.level(now);
        if (Weapon.level(before) >= Weapon.MOST) return;
        all.put(weapon.id(), now);
        player.setData(Content.MASTERY, Map.copyOf(all));
        if (level == Weapon.level(before)) return;
        String what = level == Weapon.FINAL ? "final" : level == Weapon.TRUE ? "true" : level == Weapon.BETTER ? "better" : level == Weapon.MOST ? "most" : null;
        Component text = what == null ? Component.translatable("gui." + DragonHeroes.ID + ".news.mastery", weapon.title(), level) : Component.translatable("gui." + DragonHeroes.ID + ".news.mastery." + what, weapon.title(), weapon.blow());
        // the small steps only in a line over the bar, the great ones with a bell
        if (what == null) player.sendOverlayMessage(text.copy().withColor(weapon.color));
        else Payloads.news(player, "mastery", text, icon(weapon), Chimes.MASTER);
        if (level == Weapon.MOST) Title.look(player, false);
    }

    private static String icon(Weapon weapon) {
        return switch (weapon) {
            case SWORD -> "minecraft:diamond_sword";
            case AXE -> "minecraft:diamond_axe";
            case SPEAR -> "spartan_weaponry_unofficial:diamond_spear|minecraft:trident";
            case HAMMER -> "minecraft:mace";
            case DAGGER -> "spartan_weaponry_unofficial:diamond_dagger|minecraft:iron_sword";
            case BOW -> "minecraft:bow";
            case STAFF -> "dragon_grimoires:apprentice_wand|minecraft:blaze_rod";
            case FIST -> "minecraft:leather_chestplate";
        };
    }

    private static void hurt(ServerLevel level, ServerPlayer player, LivingEntity e, float amount) {
        e.damageCooldownTime = 0;
        e.hurtServer(level, com.iafenvoy.iceandfire.registry.IafDamageTypes.bonusDamage(player), amount);
    }

    /** @param power what the blow before it did */
    private static void finish(ServerLevel level, ServerPlayer player, Weapon weapon, LivingEntity target, float power) {
        Vec3 at = target.position().add(0, target.getBbHeight() * 0.6, 0), look = player.getLookAngle();
        List<LivingEntity> near = Gifts.foes(level, player, target.position(), 3.5, e -> e != target);
        Gestas.did(player, "final_blow", 1);
        switch (weapon) {
            case SWORD -> {
                if (target.isAlive()) hurt(level, player, target, power * 0.4F);
                for (LivingEntity e : near) hurt(level, player, e, power * 0.6F);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 3, 0.8, 0.2, 0.8, 0);
                Gifts.sound(level, player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8F);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "SLASH", "GOLD", at, look, 3.4F, 0, 10, -1);
            }
            case AXE -> {
                Gifts.sound(level, player, SoundEvents.PLAYER_ATTACK_STRONG, 1, 0.7F);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "SLASH", "BLOOD", at, look, 3, 2, 10, -1);
                Gifts.go(player, 81, (p, age) -> {
                    if (age % 20 != 10 || !target.isAlive() || target.level() != p.level()) return;
                    busy = true;
                    try {
                        hurt(p.level(), p, target, power * 0.2F);
                    } finally {
                        busy = false;
                    }
                    p.level().sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY(0.6), target.getZ(), 4, 0.2, 0.3, 0.2, 0.1);
                });
            }
            case SPEAR -> {
                Vec3 eye = player.getEyePosition();
                for (LivingEntity e : Gifts.foes(level, player, player.position().add(look.scale(3.5)), 5, e -> {
                    Vec3 to = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(eye);
                    return to.length() < 7.5 && to.normalize().dot(look) > 0.9;
                })) hurt(level, player, e, power * 0.7F);
                Gifts.sound(level, player, SoundEvents.TRIDENT_THROW.value(), 0.8F, 1.2F);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "BEAM", "WIND", eye.add(look.scale(1)).add(0, -0.3, 0), look, 6.5F, 0, 10, -1);
                else for (int i = 1; i < 7; i++) level.sendParticles(ParticleTypes.CRIT, eye.x + look.x * i, eye.y + look.y * i, eye.z + look.z * i, 4, 0.1, 0.1, 0.1, 0.1);
            }
            case HAMMER -> {
                Gifts.effect(target, MobEffects.SLOWNESS, 40, 5);
                Gifts.effect(target, MobEffects.WEAKNESS, 60, 1);
                for (LivingEntity e : near) {
                    hurt(level, player, e, power * 0.45F);
                    e.push(0, 0.5, 0);
                    e.syncVelocity = true;
                }
                Gifts.sound(level, player, SoundEvents.MACE_SMASH_GROUND, 0.9F, 0.9F);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "SHOCKWAVE", "EARTH", target.position(), 3.5F, 14);
                else Fx.wave(level, target.position(), ParticleTypes.CLOUD, 20, 0.3);
            }
            case DAGGER -> {
                if (target.isAlive()) hurt(level, player, target, power * 0.8F);
                Fx.critical(level, target);
                if (Fx.OLYMPUS) OlympusLink.fx(level, "SLASH", "VENOM", at, look, 2, 1, 8, -1);
            }
            case BOW -> {
                if (target.isAlive()) hurt(level, player, target, power * 0.4F);
                Gifts.effect(target, MobEffects.SLOWNESS, 50, 6);
                level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 20, 0.2, 0.4, 0.2, 0.4);
                level.playSound(null, target.blockPosition(), SoundEvents.CROSSBOW_HIT, net.minecraft.sounds.SoundSource.PLAYERS, 1, 0.8F);
            }
            case STAFF -> {
                if (target.isAlive()) hurt(level, player, target, power * 0.35F);
                near.stream().limit(3).forEach(e -> {
                    hurt(level, player, e, power * 0.5F);
                    if (Fx.OLYMPUS) OlympusLink.fx(level, "TETHER", "VOID", e.position().add(0, e.getBbHeight() * 0.6, 0), at, 1, 0, 10, -1);
                });
                level.sendParticles(ParticleTypes.WITCH, at.x, at.y, at.z, 16, 0.3, 0.4, 0.3, 0);
                level.playSound(null, target.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, net.minecraft.sounds.SoundSource.PLAYERS, 1, 0.8F);
            }
            case FIST -> {
                if (target.isAlive()) hurt(level, player, target, power + 3);
                target.push(look.x * 1.3, 0.45, look.z * 1.3);
                target.syncVelocity = true;
                Gifts.sound(level, player, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1, 0.8F);
            }
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        STREAKS.clear();
    }
}
