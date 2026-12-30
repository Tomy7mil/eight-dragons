package olympus.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import olympus.Content;
import olympus.Sign;
import olympus.Sounds;
import olympus.Tasks;
import olympus.Theme;
import olympus.Wrath;
import olympus.boss.Boss;
import olympus.boss.BossKind;
import olympus.entity.Apparition;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What the gifts of the gods do. Damage follows the strength of who holds them. */
public final class Powers {
    private Powers() {
    }

    private static float power(Player player, double share) {
        return (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static Vec3 flat(Player player) {
        return Vec3.directionFromRotation(0, player.getYRot());
    }

    /** What the player looks at: a creature, or the point where the sight ends. */
    private static HitResult look(Player player, double reach) {
        Vec3 eye = player.getEyePosition(), to = eye.add(player.getLookAngle().scale(reach));
        BlockHitResult block = player.level().clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(player, eye, to, new AABB(eye, to).inflate(1.2), e -> Wrath.canHit(player, e), eye.distanceToSqr(to));
        return entity == null ? block : entity;
    }

    @Nullable
    private static LivingEntity prey(Player player, double reach) {
        return look(player, reach) instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity living ? living : null;
    }

    /** Bosses shake off what stops others for long. */
    private static void bind(LivingEntity target, Holder<MobEffect> effect, int ticks) {
        if (target instanceof Boss boss) boss.weaken(boss, MobEffects.SLOWNESS, ticks / 2, 1);
        else target.addEffect(new MobEffectInstance(effect, ticks, 0, false, false, true));
    }

    /** @return the ticks it has to rest, or 0 if nothing happened */
    static int use(Gift gift, ServerLevel level, Player p, ItemStack stack) {
        Vec3 at = p.position(), ahead = flat(p), eye = p.getEyePosition(), look = p.getLookAngle();
        boolean other = p.isShiftKeyDown();
        switch (gift) {
            // the blow that opened the labyrinth: a line of three shocks
            case ASTERION_LABRYS -> {
                Payloads.fx(level, FxKind.SLASH, Theme.EARTH, eye, ahead, 3.6F, 2, 9, p.getId());
                for (int i = 0; i < 3; i++) {
                    Vec3 spot = Wrath.floor(level, at.add(ahead.scale(2.2 + i * 2.8)));
                    float size = 3 + i * 0.7F;
                    Tasks.later(level, 3 + i * 5, () -> {
                        Payloads.fx(level, FxKind.SHOCKWAVE, Theme.EARTH, spot, size, 9);
                        sound(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 0.8F, 1.1F);
                        for (LivingEntity e : Wrath.near(p, level, spot, size, 3)) Wrath.hit(Theme.EARTH, p, p, e, power(p, 1), 0.4, 0.55);
                    });
                }
            }
            case MEDUSA_HEAD -> {
                Payloads.fx(level, FxKind.GAZE, Theme.VENOM, eye, look, 14, 24, 22, p.getId());
                sound(level, at, Sounds.HISS, 1.4F, 0.6F);
                for (LivingEntity e : Wrath.near(p, level, at, 14, 8)) {
                    Vec3 to = e.getBoundingBox().getCenter().subtract(eye).normalize();
                    if (to.dot(look) < 0.88 || !p.hasLineOfSight(e)) continue;
                    bind(e, Content.PETRIFIED, 110);
                    Payloads.fx(level, FxKind.PETRIFY, Theme.VENOM, e.position(), 1, 20);
                    if (e instanceof Boss) Wrath.hit(Theme.VENOM, p, p, e, 24, 0, 0);
                }
            }
            // a thread that pulls the prey to the spider, or the spider to the wall
            case ARACHNE_SPINDLE -> {
                HitResult hit = look(p, 26);
                if (hit.getType() == HitResult.Type.MISS) return 0;
                Vec3 to = hit.getLocation();
                Payloads.fx(level, FxKind.BEAM, Theme.WEB, eye.add(0, -0.3, 0).add(ahead.scale(0.4)), to, 0.05F, 0, 9, -1);
                sound(level, at, SoundEvents.FISHING_BOBBER_THROW, 1.2F, 0.6F);
                if (hit instanceof EntityHitResult e && e.getEntity() instanceof LivingEntity prey) {
                    Wrath.hit(Theme.WEB, p, p, prey, power(p, 0.5), 0, 0);
                    if (!(prey instanceof Boss)) {
                        Vec3 pull = at.subtract(prey.position());
                        prey.setDeltaMovement(pull.scale(0.16).add(0, 0.28, 0));
                        prey.syncVelocity = true;
                    }
                    Zone.place(p, Zone.Kind.WEB, Theme.WEB, Wrath.floor(level, prey.position()), 1.8F, 60, 1);
                } else {
                    Vec3 pull = to.subtract(at);
                    p.setDeltaMovement(pull.normalize().scale(Math.min(2.1, 0.45 + pull.length() * 0.105)).add(0, 0.25, 0));
                    p.syncVelocity = true;
                    p.resetFallDistance();
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, false, false, false));
                }
            }
            case HEPHAESTUS_HAMMER -> {
                Payloads.fx(level, FxKind.SLASH, Theme.FIRE, eye, ahead, 3.8F, 2, 9, p.getId());
                Vec3 spot = Wrath.floor(level, at.add(ahead.scale(2.6)));
                Tasks.later(level, 4, () -> {
                    Payloads.fx(level, FxKind.ERUPT, Theme.FIRE, spot, 2.6F, 24);
                    sound(level, spot, SoundEvents.ANVIL_LAND, 1, 0.5F);
                    sound(level, spot, SoundEvents.GENERIC_EXPLODE.value(), 1, 0.8F);
                    for (LivingEntity e : Wrath.near(p, level, spot, 4.4, 4)) if (Wrath.hit(Theme.FIRE, p, p, e, power(p, 1.3), 0.8, 0.6)) e.igniteForSeconds(5);
                    Zone.place(p, Zone.Kind.FLAMES, Theme.FIRE, spot, 3, 100, power(p, 0.25));
                });
            }
            // the hound of the underworld comes and bites with its three mouths
            case CERBERUS_COLLAR -> {
                Vec3 spot = Wrath.floor(level, at.add(ahead.scale(1.5)));
                Apparition.call(level, BossKind.CERBERUS, "bites", spot, p.getYRot(), 0.62F);
                Payloads.fx(level, FxKind.SUMMON, Theme.SOUL, spot, 3, 26);
                sound(level, at, Sounds.HOWL, 2, 0.5F);
                for (int t : new int[]{10, 16, 22}) Tasks.later(level, t, () -> {
                    Vec3 mouth = spot.add(ahead.scale(2.4));
                    Payloads.fx(level, FxKind.IMPACT, Theme.SOUL, mouth.add(0, 1, 0), 2, 14);
                    sound(level, mouth, SoundEvents.EVOKER_FANGS_ATTACK, 1, 0.7F);
                    for (LivingEntity e : Wrath.near(p, level, mouth, 3.6, 4)) {
                        e.damageCooldownTime = 0;
                        if (Wrath.hit(Theme.SOUL, p, p, e, 13, 0.2, 0.15)) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1), p);
                    }
                });
            }
            case ACHILLES_SPEAR -> {
                Missile.shoot(p, Missile.Kind.SPEAR, Theme.GOLD, eye.add(0, -0.2, 0), look.scale(1.9), power(p, 1.25)).returning(16).push(0.3);
                sound(level, at, SoundEvents.TRIDENT_THROW.value(), 1, 0.9F);
            }
            // spends its fury: the more, the more turns
            case ARES_SWORD -> {
                int fury = stack.getOrDefault(Treasure.FURY, 0);
                if (fury < 3) return 0;
                stack.set(Treasure.FURY, 0);
                for (int i = 0; i < 1 + fury / 3; i++) Tasks.later(level, i * 5, () -> {
                    Payloads.fx(level, FxKind.SLASH, Theme.BLOOD, p.position().add(0, 1, 0), flat(p), 4.4F, 0, 8, p.getId());
                    Payloads.fx(level, FxKind.SLASH, Theme.BLOOD, p.position().add(0, 1.1, 0), flat(p).scale(-1), 4.4F, 0, 8, p.getId());
                    sound(level, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.7F);
                    for (LivingEntity e : Wrath.near(p, level, p.position(), 4.6, 3)) {
                        e.damageCooldownTime = 0;
                        if (Wrath.hit(Theme.BLOOD, p, p, e, power(p, 0.7), 0, 0)) p.heal(1);
                    }
                });
            }
            case POSEIDON_TRIDENT -> {
                if (other) {
                    LivingEntity prey = prey(p, 24);
                    Vec3 spot = Wrath.floor(level, prey != null ? prey.position() : look(p, 24).getLocation());
                    Zone.place(p, Zone.Kind.WHIRLPOOL, Theme.WATER, spot, 3.6F, 120, power(p, 0.35)).follow(prey, 0.12);
                    sound(level, spot, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.4F, 0.6F);
                    return 240;
                }
                wave(level, p, Theme.WATER, 3.2, 0.75, 26, power(p, 1.1));
                sound(level, at, SoundEvents.GENERIC_SPLASH, 2, 0.5F);
            }
            case HADES_BIDENT -> {
                if (other) {
                    LivingEntity prey = prey(p, 28);
                    for (int i = -1; i <= 1; i++) Missile.shoot(p, Missile.Kind.SKULL, Theme.SOUL, eye.add(0, 0.2, 0), look.yRot(i * 0.5F).scale(0.7), power(p, 0.7)).seek(prey, 0.12);
                    sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 2, 0.7F);
                    return 100;
                }
                LivingEntity prey = prey(p, 20);
                Vec3 spot = Wrath.floor(level, prey != null ? prey.position() : look(p, 14).getLocation());
                Payloads.fx(level, FxKind.HANDS, Theme.SOUL, spot, 4, 60);
                sound(level, spot, SoundEvents.SOUL_ESCAPE.value(), 3, 0.5F);
                for (int t = 6; t < 56; t += 10) Tasks.later(level, t, () -> {
                    for (LivingEntity e : Wrath.near(p, level, spot, 4, 3)) {
                        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 14, 5), p);
                        if (!Wrath.hit(Theme.SOUL, p, p, e, power(p, 0.35), 0, 0)) continue;
                        p.heal(1);
                        Payloads.fx(level, FxKind.TETHER, Theme.SOUL, e.getBoundingBox().getCenter(), Vec3.ZERO, 1, 0, 12, p.getId());
                    }
                });
            }
            case ZEUS_BOLT -> {
                if (other) {
                    LivingEntity prey = prey(p, 32);
                    Zone.place(p, Zone.Kind.STORM, Theme.THUNDER, Wrath.floor(level, prey != null ? prey.position() : look(p, 24).getLocation()), 7, 200, 9).follow(prey, 0.1);
                    sound(level, at, SoundEvents.LIGHTNING_BOLT_THUNDER, 3, 0.7F);
                    return 500;
                }
                Missile.shoot(p, Missile.Kind.BOLT, Theme.THUNDER, eye.add(0, -0.1, 0), look.scale(2.6), power(p, 1)).blast(3, power(p, 0.8)).onLand(spot -> {
                    Payloads.fx(level, FxKind.STRIKE, Theme.THUNDER, spot, 3, 16);
                    chain(level, p, spot, power(p, 0.6));
                });
                sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 1, 1.4F);
            }
            // goes, and comes back to the hand; or it is lifted over those one loves, as he hallowed his goats
            case MJOLNIR -> {
                if (other) {
                    Payloads.fx(level, FxKind.STRIKE, Theme.STORM, at, 2, 18);
                    sound(level, at, Sounds.HAMMER, 1.6F, 1.2F);
                    for (LivingEntity friend : friends(level, p, 10)) {
                        friend.heal(friend.getMaxHealth() * 0.25F);
                        for (var bane : List.of(MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.SLOWNESS)) friend.removeEffect(bane);
                        friend.clearFire();
                        friend.setTicksFrozen(0);
                        friend.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 1), p);
                        Payloads.fx(level, FxKind.HEAL, Theme.STORM, friend.position(), Vec3.ZERO, 1.6F, 0, 20, friend.getId());
                    }
                    return 900;
                }
                Missile.shoot(p, Missile.Kind.HAMMER, Theme.STORM, eye.add(0, -0.2, 0).add(look.scale(0.6)), look.scale(1.75), power(p, 1.15)).returning(15).push(0.4).scale(0.62F)
                        .onHit(e -> Payloads.fx(level, FxKind.STRIKE, Theme.STORM, e.position(), 1.4F, 12)).onLand(spot -> chain(level, p, spot, power(p, 0.4)));
                sound(level, at, Sounds.HAMMER_THROW, 1, 1.2F);
            }
            // needs somebody to be meant, and then it does not miss
            case GUNGNIR -> {
                if (other) {
                    // cast over a whole host, as he did in the first war of the world: they are his now, and they know it
                    Payloads.fx(level, FxKind.TELL_LANE, Theme.WISDOM, Wrath.floor(level, at), ahead, 26, 5, 10, -1);
                    sound(level, at, Sounds.HORN, 1.4F, 1.2F);
                    int n = 0;
                    for (LivingEntity e : Wrath.near(p, level, at.add(ahead.scale(13)), 14, 9)) {
                        Vec3 to = e.position().subtract(at);
                        if (Math.abs(to.x * ahead.z - to.z * ahead.x) > 5 || to.dot(ahead) < 0 || to.dot(ahead) > 26 || n++ > 11) continue;
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200), p);
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1), p);
                        Payloads.fx(level, FxKind.SIGN, Theme.WISDOM, e.position().add(0, e.getBbHeight() + 0.8, 0), Vec3.ZERO, 1, Sign.SPEAR.ordinal(), 30, -1);
                    }
                    return n == 0 ? 0 : 500;
                }
                LivingEntity prey = prey(p, 48);
                if (prey == null) return 0;
                Missile.shoot(p, Missile.Kind.GUNGNIR, Theme.WISDOM, eye.add(0, -0.2, 0).add(look.scale(0.6)), look.scale(1.9), power(p, 1.45)).seek(prey, 0.6).push(0.3).scale(0.62F);
                sound(level, at, Sounds.SPEAR_THROW, 1, 1.2F);
            }
            // whoever it holds goes no further than it lets them
            case GLEIPNIR -> {
                LivingEntity prey = prey(p, 16);
                if (prey == null) return 0;
                Vec3 peg = Wrath.floor(level, prey.position());
                Payloads.fx(level, FxKind.CHAIN, Theme.FROST, eye.add(0, -0.4, 0), prey.getBoundingBox().getCenter(), 0.2F, 0, 9, -1);
                sound(level, at, Sounds.CHAIN, 1.4F, 1);
                Wrath.hit(Theme.FROST, p, p, prey, power(p, 0.8), 0, 0);
                if (prey instanceof Boss boss) {
                    boss.weaken(boss, MobEffects.SLOWNESS, 60, 1);
                    break;
                }
                for (int t = 0; t < 160; t += 2) {
                    int now = t;
                    Tasks.later(level, t, () -> {
                        if (!prey.isAlive() || prey.level() != level) return;
                        if (now % 8 == 0) Payloads.fx(level, FxKind.CHAIN, Theme.FROST, peg.add(0, 0.1, 0), Vec3.ZERO, 0.3F, 0, 9, prey.getId());
                        Vec3 out = prey.position().subtract(peg);
                        if (out.length() < 2.4) return;
                        Vec3 pull = out.normalize().scale(-0.22 * Math.min(4, out.length() - 1.6));
                        prey.setDeltaMovement(prey.getDeltaMovement().scale(0.3).add(pull.x, Math.min(0, pull.y), pull.z));
                        prey.syncVelocity = true;
                    });
                }
            }
            case KRONOS_HARPE -> {
                Payloads.fx(level, FxKind.TIME_STOP, Theme.TIME, Wrath.floor(level, at), 10, 90);
                sound(level, at, Sounds.BELL, 3, 0.5F);
                for (int t = 0; t < 80; t += 10) {
                    int left = 90 - t;
                    Tasks.later(level, t, () -> {
                        for (LivingEntity e : Wrath.near(p, level, at, 10, 8)) if (e instanceof Boss || !e.hasEffect(Content.TIMELESS)) bind(e, Content.TIMELESS, left);
                    });
                }
            }
            default -> {
                return 0;
            }
        }
        return gift.rest;
    }

    /** Runs over the floor and takes with it whoever it finds, once. */
    static void wave(ServerLevel level, Player p, Theme theme, double half, double speed, int life, float damage) {
        Vec3 ahead = flat(p), from = Wrath.floor(level, p.position()).add(ahead.scale(1.2));
        Payloads.fx(level, FxKind.WAVE, theme, from, ahead, (float) half, (float) speed, life, -1);
        Set<LivingEntity> done = new HashSet<>();
        for (int t = 2; t < life; t += 2) {
            Vec3 now = from.add(ahead.scale(speed * t));
            Tasks.later(level, t, () -> {
                for (LivingEntity e : Wrath.near(p, level, now, half + 1, 3)) {
                    Vec3 to = e.position().subtract(now);
                    if (Math.abs(to.dot(ahead)) > 1.7 || Math.abs(to.x * ahead.z - to.z * ahead.x) > half + 0.4 || !done.add(e)) continue;
                    if (Wrath.hit(theme, p, p, e, damage, 0, 0)) Wrath.push(e, ahead, 1.3, 0.45);
                }
            });
        }
    }

    private static void chain(ServerLevel level, Player p, Vec3 from, float damage) {
        Set<LivingEntity> done = new HashSet<>();
        for (int i = 0; i < 5; i++) {
            Vec3 at = from;
            LivingEntity next = Wrath.near(p, level, at, 9, 6).stream().filter(e -> !done.contains(e)).min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
            if (next == null) return;
            done.add(next);
            Vec3 to = next.getBoundingBox().getCenter();
            Payloads.fx(level, FxKind.BOLT, Theme.THUNDER, at.add(0, 0.5, 0), to, 0.07F, 0, 10, -1);
            next.damageCooldownTime = 0;
            Wrath.hit(Theme.THUNDER, p, p, next, damage, 0.1, 0.1);
            from = to;
        }
    }

    /** The three mouths of the chimera: fire all the time, and now and then the venom of the snake. */
    static void breathe(ServerLevel level, Player p, int t) {
        Vec3 look = p.getLookAngle(), mouth = p.getEyePosition().add(look.scale(0.8)).add(0, -0.25, 0);
        if (t % 2 == 0) Payloads.fx(level, FxKind.BREATH, Theme.FIRE, mouth, look, 8, 0, 12, p.getId());
        if (t % 6 == 0) sound(level, mouth, SoundEvents.BLAZE_SHOOT.value(), 0.6F, 0.7F);
        if (t % 5 == 0) for (LivingEntity e : Wrath.near(p, level, p.position(), 8, 6)) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(mouth).normalize();
            if (to.dot(look) < 0.82 || !p.hasLineOfSight(e)) continue;
            e.damageCooldownTime = 0;
            if (Wrath.hit(Theme.FIRE, p, p, e, power(p, 0.45), 0.05, 0.02)) e.igniteForSeconds(4);
        }
        if (t % 16 == 15) Missile.shoot(p, Missile.Kind.GLOB, Theme.VENOM, mouth, look.scale(1.1).add(0, 0.12, 0), power(p, 0.7)).blast(2, power(p, 0.5))
                .onLand(at -> Zone.place(p, Zone.Kind.VENOM, Theme.VENOM, Wrath.floor(level, at), 2, 60, 2));
    }

    /** What a plain blow with the weapon adds. */
    static void strike(Gift gift, ServerLevel level, Player p, LivingEntity target, ItemStack stack) {
        boolean full = !(target instanceof Boss boss && boss.stunned());
        switch (gift) {
            case ARES_SWORD -> stack.set(Treasure.FURY, Math.min(12, stack.getOrDefault(Treasure.FURY, 0) + 1));
            case GLEIPNIR -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1), p);
            case MJOLNIR -> {
                if (p.getRandom().nextInt(5) == 0) Payloads.fx(level, FxKind.STRIKE, Theme.STORM, target.position(), 1.2F, 10);
            }
            case ARACHNE_SPINDLE -> target.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), p);
            case HEPHAESTUS_HAMMER -> target.igniteForSeconds(4);
            case HADES_BIDENT -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0), p);
            case KRONOS_HARPE -> target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2), p);
            case ACHILLES_SPEAR -> {
                // the first blow finds the heel
                if (!full || target.getHealth() + 0.1F < target.getMaxHealth() * 0.9F) return;
                target.damageCooldownTime = 0;
                Wrath.hit(Theme.GOLD, p, p, target, power(p, 0.6), 0, 0);
                Payloads.fx(level, FxKind.IMPACT, Theme.GOLD, target.position().add(0, 0.3, 0), 1.2F, 12);
            }
            case ZEUS_BOLT -> {
                if (p.getRandom().nextInt(4) == 0) chain(level, p, target.getBoundingBox().getCenter(), power(p, 0.35));
            }
            default -> {
            }
        }
    }

    /** The bows. Heracles: three arrows wet with the blood of the hydra. Artemis: one ray of the moon that goes through everybody, and arrows from the sky where it ends. */
    static void loose(Gift gift, ServerLevel level, Player p, float draw) {
        Vec3 eye = p.getEyePosition().add(0, -0.15, 0), look = p.getLookAngle();
        if (gift == Gift.HERACLES_BOW) {
            for (int i = -1; i <= 1; i++) if (i == 0 || draw >= 1)
                Missile.shoot(p, Missile.Kind.ARROW, Theme.VENOM, eye, look.yRot(i * 0.09F).scale(1.2 + draw * 1.9), 4 + draw * 8).push(0.3).onHit(e -> e.addEffect(new MobEffectInstance(MobEffects.POISON, 160, 2), p));
            return;
        }
        LivingEntity prey = prey(p, 48);
        Missile.shoot(p, Missile.Kind.ARROW, Theme.WIND, eye, look.scale(1.6 + draw * 2.2), 5 + draw * 11).push(0.2).seek(prey, draw >= 1 ? 0.18 : 0).onLand(at -> {
            if (draw < 1) return;
            Vec3 floor = Wrath.floor(level, at);
            Payloads.fx(level, FxKind.PILLAR, Theme.WIND, floor, 0.7F, 16);
            for (int i = 0; i < 6; i++) {
                double a = i * 1.047 + p.getRandom().nextDouble();
                Vec3 spot = floor.add(Math.cos(a) * 2.2, 11, Math.sin(a) * 2.2);
                Tasks.later(level, 6 + i * 2, () -> Missile.shoot(p, Missile.Kind.ARROW, Theme.WIND, spot, new Vec3(0, -1.6, 0), 6).push(0));
            }
        });
    }

    /** @return whether the player is on the floor or can still rest on the air */
    public static boolean canLeap(Player player) {
        return !player.onGround() && !player.isInWater() && !player.getAbilities().flying && !player.isFallFlying() && !player.isPassenger();
    }

    public static List<LivingEntity> friends(ServerLevel level, Player player, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius), e -> e == player || e instanceof Player other && !player.canHarmPlayer(other) || e instanceof net.minecraft.world.entity.OwnableEntity pet && pet.getOwner() == player);
    }
}
