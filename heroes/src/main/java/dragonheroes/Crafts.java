package dragonheroes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** What every trade can do with a key, and how it changes the one who has it. */
@EventBusSubscriber(modid = DragonHeroes.ID)
public final class Crafts {
    /** the level at which one of two ways can be chosen, and what changing one's mind costs in runes */
    public static final int BRANCH = 20, CHANGE = 300;
    private static final String FLEETING = "dragon_heroes.fleeting";

    /** @param ready game time when it can be used again; length: how long it took; way: 0 none, 1 or 2 the chosen one */
    public record Craft(long ready, int length, int way) {
        static final Craft NEW = new Craft(0, 1, 0);
        static final MapCodec<Craft> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.LONG.fieldOf("ready").forGetter(Craft::ready), Codec.INT.fieldOf("length").forGetter(Craft::length),
                Codec.INT.optionalFieldOf("way", 0).forGetter(Craft::way)).apply(i, Craft::new));
        static final StreamCodec<ByteBuf, Craft> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Craft::ready, ByteBufCodecs.VAR_INT, Craft::length, ByteBufCodecs.VAR_INT, Craft::way, Craft::new);
    }

    /** What goes on for a while, in ticks that are left. Nothing of it is worth keeping. */
    private static final class Now {
        int hot, second, casts;
        /** the tick in which the last spell came out, and whether that one was free: its price is asked before and after */
        int castAt = -1;
        boolean castFree;
        final Map<UUID, Integer> marked = new HashMap<>();
    }

    private static final Map<UUID, Now> NOW = new HashMap<>();

    private Crafts() {
    }

    private static Now now(Player player) {
        return NOW.computeIfAbsent(player.getUUID(), _ -> new Now());
    }

    // ---- numbers, for both sides

    /** From 1 to 6: with the level of the hero. */
    public static int rank(Hero hero) {
        int level = Stat.level(hero);
        return level >= 70 ? 6 : level >= 50 ? 5 : level >= 35 ? 4 : level >= 20 ? 3 : level >= 10 ? 2 : 1;
    }

    /** the level of the hero for the next rank, or 0 */
    public static int next(Hero hero) {
        int level = Stat.level(hero);
        for (int at : new int[]{10, 20, 35, 50, 70}) if (level < at) return at;
        return 0;
    }

    /** Seconds until it is ready again. */
    public static int wait(Vocation vocation, Hero hero) {
        int base = switch (vocation) {
            case ROGUE -> 14;
            case WARRIOR, MAGE -> 18;
            case ARCHER -> 22;
            case MINER -> 24;
            case WANDERER -> 40;
            case SMITH, COOK, TAMER -> 45;
        };
        return Math.round(base * (1 - 0.05F * (rank(hero) - 1)));
    }

    /** The way that counts: none below its level. */
    public static int way(Player player) {
        return Stat.level(Hero.of(player)) >= BRANCH ? player.getData(Content.CRAFT).way() : 0;
    }

    public static boolean ready(Player player) {
        return player.level().getGameTime() >= player.getData(Content.CRAFT).ready();
    }

    static void choose(ServerPlayer player, int way) {
        Craft craft = player.getData(Content.CRAFT);
        Hero hero = Hero.of(player);
        if (way < 1 || way > 2 || way == craft.way() || !hero.born() || Stat.level(hero) < BRANCH) return;
        if (craft.way() != 0 && !player.isCreative()) {
            if (hero.runes() < CHANGE) return;
            Growth.set(player, hero.withRunes(hero.runes() - CHANGE));
        }
        player.setData(Content.CRAFT, new Craft(craft.ready(), craft.length(), way));
        Chimes.tell(player, Chimes.MASTER);
        Fx.level(player);
    }

    static void use(ServerPlayer player) {
        Vocation vocation = Traits.vocation(player);
        if (vocation == null || !player.isAlive() || player.isSpectator() || player.isPassenger()) return;
        Now now = now(player);
        boolean second = vocation == Vocation.ROGUE && now.second > 0;
        if (!ready(player) && !second) return;
        if (!act(player.level(), player, vocation, Hero.of(player), way(player), now)) return;
        Gestas.did(player, "craft_use", 1);
        if (second) {
            now.second = 0;
            return;
        }
        if (vocation == Vocation.ROGUE && way(player) == 2) now.second = 100;
        int ticks = player.isCreative() ? 20 : Math.round(wait(vocation, Hero.of(player)) * 20 * Talents.haste(player));
        player.setData(Content.CRAFT, new Craft(player.level().getGameTime() + ticks, ticks, player.getData(Content.CRAFT).way()));
    }

    // ---- the nine

    private static void blow(ServerPlayer player, LivingEntity e, float amount) {
        e.damageCooldownTime = 0;
        e.hurtServer(player.level(), player.damageSources().playerAttack(player), amount);
    }

    private static void fx(ServerLevel level, String kind, String theme, Vec3 at, float scale, int life) {
        if (Fx.OLYMPUS) OlympusLink.fx(level, kind, theme, at, scale, life);
    }

    private static boolean act(ServerLevel level, ServerPlayer player, Vocation vocation, Hero hero, int way, Now now) {
        Vec3 at = player.position(), look = player.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize();
        int rank = rank(hero);
        float grown = 1 + 0.12F * (rank - 1), arm = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * grown, power = (7 + Stat.level(hero) * 0.22F) * grown;
        switch (vocation) {
            case WARRIOR -> {   // charge and cleave
                Set<UUID> hit = new java.util.HashSet<>();
                Gifts.sound(level, player, SoundEvents.RAVAGER_ROAR, 0.5F, 1.5F);
                if (way != 2) Gifts.effect(player, MobEffects.RESISTANCE, 14, 1);
                Gifts.go(player, 11, (p, age) -> {
                    boolean last = age == 10;
                    if (!last && age % 2 == 0) Gifts.push(p, new Vec3(flat.x * 1.05, Math.min(0.05, p.getDeltaMovement().y), flat.z * 1.05));
                    for (LivingEntity e : Gifts.foes(level, p, p.position(), last ? way == 1 ? 5.5 : 3.6 : 1.3, e -> last || !hit.contains(e.getUUID()))) {
                        hit.add(e.getUUID());
                        blow(p, e, arm * (last ? 1.15F : 0.8F));
                        Vec3 away = e.position().subtract(p.position()).normalize();
                        e.push(away.x * 0.9, 0.35, away.z * 0.9);
                        e.syncVelocity = true;
                        if (last && way == 1) Gifts.effect(e, MobEffects.SLOWNESS, 40, 5);
                    }
                    level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY(), p.getZ(), 3, 0.3, 0.05, 0.3, 0.02);
                    if (!last) return;
                    level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX(), p.getY(0.6), p.getZ(), 3, 1, 0.1, 1, 0);
                    Gifts.sound(level, p, way == 1 ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.8F);
                    if (Fx.OLYMPUS) OlympusLink.fx(level, "SLASH", "BLOOD", p.position().add(0, 1, 0), p.getLookAngle(), 4.2F, 0, 12, -1);
                    if (way == 1) fx(level, "SHOCKWAVE", "EARTH", p.position(), 5.5F, 18);
                });
                if (way == 2) {
                    for (LivingEntity ally : Allies.near(player, 10)) {
                        Gifts.effect(ally, MobEffects.STRENGTH, 160, 0);
                        Gifts.effect(ally, MobEffects.RESISTANCE, 160, 0);
                    }
                    Gifts.effect(player, MobEffects.STRENGTH, 160, 0);
                    Gifts.effect(player, MobEffects.RESISTANCE, 160, 0);
                    if (Fx.OLYMPUS) OlympusLink.fx(level, "ROAR", "BLOOD", player.getEyePosition(), look, 6, 0, 24, player.getId());
                }
            }
            case ROGUE -> {   // step out of the shadow of somebody, or a bomb of smoke
                LivingEntity prey = aimed(level, player, 14 + rank);
                Vec3 behind = prey == null ? null : behind(level, player, prey);
                if (behind != null) {
                    smoke(level, at);
                    double yaw = Math.toDegrees(Math.atan2(prey.getZ() - behind.z, prey.getX() - behind.x)) - 90;
                    player.teleportTo(level, behind.x, behind.y, behind.z, Set.of(), (float) yaw, 5, false);
                    player.resetFallDistance();
                    level.sendParticles(ParticleTypes.PORTAL, behind.x, behind.y + 1, behind.z, 20, 0.3, 0.6, 0.3, 0.1);
                    Shadows.cloak(player, 30);
                }
                if (behind == null || way == 1) {
                    for (LivingEntity e : Gifts.foes(level, player, at, 6, _ -> true)) {
                        Gifts.effect(e, MobEffects.BLINDNESS, 80, 0);
                        Gifts.effect(e, MobEffects.SLOWNESS, 60, 1);
                        if (e instanceof Mob mob) mob.setTarget(null);
                    }
                    Gifts.go(player, 40, (p, age) -> {
                        if (age % 4 == 0) p.level().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.8, at.z, 5, 1.6, 0.5, 1.6, 0.006);
                    });
                    smoke(level, at);
                    Shadows.cloak(player, way == 1 ? 100 : 60);
                    if (way == 1) Gifts.effect(player, MobEffects.SPEED, 100, 1);
                }
                Gifts.sound(level, player, Chimes.STEALTH, 1, 0.8F);
            }
            case MAGE -> {   // everything out at once
                float words = level(player, "dragon_grimoires:arcane_power");
                int waves = way == 2 ? 3 : 1;
                Gifts.go(player, waves * 9, (p, age) -> {
                    if (age % 9 != 0) return;
                    float r = 5 + age / 9F;
                    for (LivingEntity e : Gifts.foes(level, p, p.position(), r, _ -> true)) {
                        e.damageCooldownTime = 0;
                        e.hurtServer(level, Gifts.magic(p), power * words * (way == 2 ? 0.62F : 1));
                        Vec3 away = e.position().subtract(p.position()).normalize();
                        e.push(away.x * 1.1, 0.35, away.z * 1.1);
                        e.syncVelocity = true;
                    }
                    Fx.wave(level, p.position().add(0, 0.6, 0), ParticleTypes.WITCH, 36, 0.8);
                    fx(level, "SHOCKWAVE", "VOID", p.position(), r + 0.5F, 16);
                    Gifts.sound(level, p, SoundEvents.ILLUSIONER_CAST_SPELL, 1, 0.8F + age * 0.02F);
                });
                fx(level, "PILLAR", "VOID", at, 1.4F, 20);
                Gifts.effect(player, MobEffects.ABSORPTION, 200, way == 1 ? 2 : 0);
                if (way == 1) Gifts.effect(player, MobEffects.RESISTANCE, 160, 1);
            }
            case ARCHER -> {   // rain of arrows where one looks
                HitResult seen = level.clip(new ClipContext(player.getEyePosition(), player.getEyePosition().add(look.scale(40)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                LivingEntity prey = aimed(level, player, 40);
                Vec3 spot = prey != null ? prey.position() : seen.getLocation();
                List<AbstractArrow> flying = new ArrayList<>();
                int many = 12 + rank * 2;
                Gifts.sound(level, player, SoundEvents.CROSSBOW_SHOOT, 1, 0.7F);
                fx(level, "TELL_CIRCLE", way == 1 ? "FIRE" : "GOLD", spot, 3.4F, 26);
                Gifts.go(player, 70, (p, age) -> {
                    if (age == 69) flying.forEach(net.minecraft.world.entity.Entity::discard);
                    if (age < 6 || age >= 6 + many || age % 2 != 0) return;
                    for (int i = 0; i < 2; i++) {
                        double a = p.getRandom().nextDouble() * Math.PI * 2, r = Math.sqrt(p.getRandom().nextDouble()) * 3.2;
                        Vec3 land = spot.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        Vec3 from = level.clip(new ClipContext(land.add(0, 0.5, 0), land.add(0, 13, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation().add(0, -0.3, 0);
                        Arrow arrow = new Arrow(level, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
                        arrow.setOwner(p);
                        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
                        arrow.setBaseDamage((1.6 + Stat.level(hero) * 0.05) * grown);
                        arrow.shoot(-Math.cos(a) * 0.05, -1, -Math.sin(a) * 0.05, 2.2F, 1);
                        if (way == 1) arrow.igniteForSeconds(10);
                        level.addFreshEntity(arrow);
                        flying.add(arrow);
                    }
                    if (age % 6 == 0) level.playSound(null, BlockPos.containing(spot), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.3F);
                });
                if (way == 2) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(spot, 9, 6, 9), e -> !Allies.spared(player, e))) {
                    now.marked.put(e.getUUID(), 200);
                    Gifts.effect(e, MobEffects.GLOWING, 200, 0);
                }
            }
            case SMITH -> {   // the metal remembers the fire
                now.hot = 200 + rank * 20;
                mend(player, way == 1 ? 0.4F : 0.15F);
                if (way == 1) for (LivingEntity ally : Allies.near(player, 8)) if (ally instanceof ServerPlayer friend) mend(friend, 0.25F);
                Gifts.sound(level, player, SoundEvents.ANVIL_USE, 0.7F, 0.9F);
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 1, at.z, 14, 0.4, 0.5, 0.4, 0);
                fx(level, "ERUPT", "FIRE", at, 1.6F, 18);
            }
            case MINER -> {   // a gallery in one blow, and ears for the ores
                Payloads.sense(player, (way == 2 ? 16 : 10) + rank, way == 2 ? 600 : 240);
                boolean pick = player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES) || player.getMainHandItem().isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                if (pick) tunnel(player, look, 3 + rank);
                for (LivingEntity e : Gifts.foes(level, player, at.add(flat.scale(way == 1 ? 3.5 : 2)), way == 1 ? 4.5 : 2.5, _ -> true)) {
                    blow(player, e, arm * (way == 1 ? 1.9F : 1.1F));
                    Gifts.effect(e, MobEffects.SLOWNESS, way == 1 ? 80 : 30, 3);
                }
                if (way == 1) fx(level, "RUBBLE", "EARTH", at.add(flat.scale(3.5)), 4.5F, 24);
                fx(level, "IMPACT", "EARTH", player.getEyePosition().add(look.scale(2)), 1.8F, 14);
                Gifts.sound(level, player, SoundEvents.MACE_SMASH_GROUND, 1, 0.7F);
            }
            case COOK -> {   // something for everybody, and boiling oil for the rest
                feast(player, player, way, rank);
                for (LivingEntity ally : Allies.near(player, 8)) feast(player, ally, way, rank);
                float hot = power * (way == 2 ? 1.5F : 0.7F);
                Vec3 pour = way == 2 ? at : at.add(flat.scale(2.6));
                for (LivingEntity e : Gifts.foes(level, player, pour, way == 2 ? 5.5 : 3, _ -> true)) {
                    e.igniteForSeconds(5);
                    e.damageCooldownTime = 0;
                    e.hurtServer(level, Gifts.magic(player), hot);
                    if (way == 2) Gifts.effect(e, MobEffects.SLOWNESS, 80, 2);
                }
                level.sendParticles(ParticleTypes.FALLING_HONEY, pour.x, pour.y + 1.4, pour.z, 40, 1.4, 0.3, 1.4, 0);
                level.sendParticles(ParticleTypes.FLAME, pour.x, pour.y + 0.3, pour.z, 24, 1.3, 0.1, 1.3, 0.02);
                fx(level, "HEAL", "GOLD", at, 2.4F, 24);
                Gifts.sound(level, player, SoundEvents.GENERIC_BURN, 0.6F, 1.2F);
                Gifts.sound(level, player, Chimes.BOND, 0.7F, 1.3F);
            }
            case TAMER -> {   // the pack of those who are gone
                int many = way == 1 ? 4 : 2;
                for (int i = 0; i < many; i++) wolf(level, player, i * Math.PI * 2 / many, rank);
                for (LivingEntity pet : Allies.near(player, 24)) if (!(pet instanceof Player)) {
                    pet.heal(pet.getMaxHealth() * (way == 2 ? 0.6F : 0.3F));
                    Gifts.effect(pet, MobEffects.STRENGTH, way == 2 ? 300 : 200, way == 2 ? 1 : 0);
                    if (way == 2) Gifts.effect(pet, MobEffects.RESISTANCE, 300, 0);
                    level.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY(1), pet.getZ(), 4, pet.getBbWidth() / 2, 0.3, pet.getBbWidth() / 2, 0);
                }
                Gifts.sound(level, player, Chimes.WHISTLE, 1, 1);
                fx(level, "SUMMON", "SOUL", at, 3, 28);
            }
            case WANDERER -> {   // the road goes on
                player.heal(player.getMaxHealth() * (0.2F + 0.03F * rank));
                player.getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).map(net.minecraft.world.effect.MobEffectInstance::getEffect).toList().forEach(player::removeEffect);
                player.getFoodData().eat(4, 0.4F);
                Gifts.effect(player, MobEffects.SPEED, way == 2 ? 200 : 120, way == 2 ? 2 : 1);
                Gifts.effect(player, MobEffects.RESISTANCE, 100, 0);
                if (way == 2) {
                    Gifts.push(player, new Vec3(flat.x * 0.9, 0.55, flat.z * 0.9));
                    Gifts.effect(player, MobEffects.SLOW_FALLING, 160, 0);
                    Gifts.effect(player, MobEffects.JUMP_BOOST, 200, 1);
                }
                if (way == 1) camp(player, at, rank);
                Gifts.sound(level, player, SoundEvents.PLAYER_BREATH, 1, 0.9F);
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.2, at.z, 18, 0.6, 0.6, 0.6, 0.02);
                fx(level, "HEAL", "WIND", at, 2, 22);
            }
        }
        return true;
    }

    private static float level(ServerPlayer player, String attribute) {
        var holder = BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(attribute));
        return holder.isEmpty() || player.getAttribute(holder.get()) == null ? 1 : (float) player.getAttributeValue(holder.get());
    }

    private static void smoke(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.8, at.z, 40, 0.7, 0.6, 0.7, 0.03);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.8, at.z, 24, 0.6, 0.6, 0.6, 0.04);
    }

    /** Whoever is closest to the cross, in sight. */
    @Nullable
    private static LivingEntity aimed(ServerLevel level, ServerPlayer player, double far) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(far), e -> e != player && e.isAlive() && !e.isSpectator() && !(e instanceof Player) && !Allies.with(player, e) && dot(eye, look, e) > 0.94 && e.distanceTo(player) <= far && player.hasLineOfSight(e))
                .stream().max(Comparator.comparingDouble(e -> dot(eye, look, e) - e.distanceTo(player) * 0.002)).orElse(null);
    }

    private static double dot(Vec3 eye, Vec3 look, LivingEntity e) {
        return e.position().add(0, e.getBbHeight() * 0.55, 0).subtract(eye).normalize().dot(look);
    }

    /** A free place at the back of somebody, or at one side. */
    @Nullable
    private static Vec3 behind(ServerLevel level, ServerPlayer player, LivingEntity prey) {
        double away = prey.getBbWidth() / 2 + 0.75;
        for (int turn : new int[]{0, 50, -50, 100, -100}) {
            Vec3 back = Vec3.directionFromRotation(0, prey.yBodyRot + turn).scale(-away);
            for (double up : new double[]{0.05, 1.05, -0.95}) {
                Vec3 to = prey.position().add(back).add(0, up, 0);
                BlockPos below = BlockPos.containing(to.x, to.y - 0.6, to.z);
                if (level.noCollision(player, player.getDimensions(player.getPose()).makeBoundingBox(to)) && !level.getBlockState(below).getCollisionShape(level, below).isEmpty()) return to;
            }
        }
        return null;
    }

    private static void mend(ServerPlayer player, float share) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isDamaged()) stack.setDamageValue(Math.max(0, stack.getDamageValue() - Math.max(4, Math.round(stack.getMaxDamage() * share))));
        }
    }

    /** Slice after slice, as the player would do it: what is protected stays, and what drops is theirs. */
    private static void tunnel(ServerPlayer player, Vec3 look, int deep) {
        Direction way = Direction.getApproximateNearest(look.x, look.y, look.z);
        BlockPos from = BlockPos.containing(player.getEyePosition());
        Direction.Axis axis = way.getAxis();
        ItemStack tool = player.getMainHandItem();
        int worn = tool.getDamageValue();
        int[] broken = {0};
        Gifts.go(player, deep * 2, (p, age) -> {
            if (age % 2 != 0 || p.getMainHandItem() != tool) return;
            BlockPos middle = from.relative(way, age / 2 + (axis == Direction.Axis.Y && way == Direction.DOWN ? 2 : 1));
            ServerLevel level = p.level();
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                BlockPos pos = axis == Direction.Axis.Y ? middle.offset(a, 0, b) : axis == Direction.Axis.X ? middle.offset(0, b, a) : middle.offset(a, b, 0);
                BlockState state = level.getBlockState(pos);
                float hard = state.getDestroySpeed(level, pos);
                if (state.isAir() || hard < 0 || hard > 25 || state.hasBlockEntity() || !state.getFluidState().isEmpty() || !(state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.is(BlockTags.MINEABLE_WITH_SHOVEL)) || state.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(state)) continue;
                if (p.gameMode.destroyBlock(pos)) broken[0]++;
            }
            level.sendParticles(ParticleTypes.CRIT, middle.getX() + 0.5, middle.getY() + 0.5, middle.getZ() + 0.5, 12, 0.8, 0.8, 0.8, 0.1);
            // one good blow wears the pick like a few
            if (!tool.isEmpty() && tool.isDamageableItem()) tool.setDamageValue(Math.min(tool.getDamageValue(), worn + 1 + broken[0] / 6));
        });
    }

    private static void feast(ServerPlayer cook, LivingEntity guest, int way, int rank) {
        if (guest instanceof ServerPlayer player) player.getFoodData().eat(6, 0.6F);
        guest.heal((4 + rank) * (way == 1 ? 1.6F : 1));
        Gifts.effect(guest, MobEffects.REGENERATION, 100, 1);
        Gifts.effect(guest, MobEffects.ABSORPTION, 600, way == 1 ? 1 : 0);
        if (way == 1) {
            Gifts.effect(guest, MobEffects.STRENGTH, 400, 0);
            Gifts.effect(guest, MobEffects.SPEED, 400, 0);
        }
        cook.level().sendParticles(ParticleTypes.HEART, guest.getX(), guest.getY(1.1), guest.getZ(), 4, 0.3, 0.2, 0.3, 0);
    }

    private static void wolf(ServerLevel level, ServerPlayer player, double angle, int rank) {
        Wolf wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.MOB_SUMMONED);
        if (wolf == null) return;
        BlockPos at = BlockPos.containing(player.getX() + Math.cos(angle) * 2, player.getY(), player.getZ() + Math.sin(angle) * 2);
        for (int i = 0; i < 4 && !level.getBlockState(at).getCollisionShape(level, at).isEmpty(); i++) at = at.above();
        wolf.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, player.getYRot(), 0);
        wolf.tame(player);
        wolf.setOrderedToSit(false);
        // the colour of snow and mist
        level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WOLF_VARIANT).get(net.minecraft.world.entity.animal.wolf.WolfVariants.SNOWY).ifPresent(v -> wolf.setComponent(net.minecraft.core.component.DataComponents.WOLF_VARIANT, v));
        wolf.setCustomName(Component.translatable("entity." + DragonHeroes.ID + ".spirit_wolf"));
        set(wolf, Attributes.MAX_HEALTH, 24 + rank * 8);
        set(wolf, Attributes.ATTACK_DAMAGE, 5 + rank * 2);
        set(wolf, Attributes.MOVEMENT_SPEED, 0.4);
        wolf.setHealth(wolf.getMaxHealth());
        wolf.getPersistentData().putLong(FLEETING, level.getGameTime() + 500);
        wolf.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.GLOWING, 520, 0, false, false));
        level.addFreshEntity(wolf);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wolf.getX(), wolf.getY(0.5), wolf.getZ(), 20, 0.3, 0.4, 0.3, 0.05);
        LivingEntity foe = player.getLastHurtMob() != null && player.getLastHurtMob().isAlive() ? player.getLastHurtMob() : player.getLastHurtByMob();
        if (foe != null && foe.isAlive() && !(foe instanceof Player)) wolf.setTarget(foe);
    }

    private static void set(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        if (e.getAttribute(attribute) != null) e.getAttribute(attribute).setBaseValue(value);
    }

    /** A fire on the road: rest for whoever sits around it. */
    private static void camp(ServerPlayer player, Vec3 at, int rank) {
        Gifts.go(player, 240, (p, age) -> {
            ServerLevel level = p.level();
            if (age % 5 == 0) {
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.25, at.z, 6, 0.18, 0.1, 0.18, 0.015);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y + 0.6, at.z, 0, 0, 0.07, 0, 1);
            }
            if (age % 40 == 0) {
                fx(level, "TELL_CIRCLE", "GOLD", at, 5, 44);
                level.playSound(null, BlockPos.containing(at), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 1.5F, 1);
            }
            if (age % 20 != 0) return;
            List<LivingEntity> all = new ArrayList<>(Allies.near(p, 24));
            all.add(p);
            for (LivingEntity e : all) if (e.position().distanceToSqr(at) < 30) e.heal(1 + 0.25F * rank);
        });
    }

    // ---- what changes with every trade, besides attributes

    static float given(ServerPlayer player, LivingEntity target, DamageSource source) {
        Vocation vocation = Traits.vocation(player);
        if (vocation == null) return 1;
        Now now = NOW.get(player.getUUID());
        float factor = 1;
        switch (vocation) {
            // the closer to the end, the harder: up to 25 %
            case WARRIOR -> factor *= 1 + 0.25F * (1 - Math.min(1, player.getHealth() / player.getMaxHealth()));
            case ARCHER -> {
                if (source.is(DamageTypeTags.IS_PROJECTILE) && target.getHealth() >= target.getMaxHealth()) factor *= 1.3F;
                if (now != null && now.marked.containsKey(target.getUUID())) factor *= 1.2F;
            }
            case MINER -> {
                if (under(player)) factor *= 1.1F;
            }
            default -> {
            }
        }
        if (now != null && now.hot > 0 && source.isDirect()) factor *= 1.25F;
        return factor;
    }

    static float taken(ServerPlayer player) {
        Now now = NOW.get(player.getUUID());
        return now != null && now.hot > 0 && way(player) == 2 ? 0.8F : 1;
    }

    private static boolean under(Player player) {
        return player.getY() < player.level().getSeaLevel() && !player.level().canSeeSky(player.blockPosition().above());
    }

    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level) || event.getInflictedDamage() <= 0) return;
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player && event.getSource().isDirect()) {
            Now now = NOW.get(player.getUUID());
            if (now != null && now.hot > 0) {
                event.getEntity().igniteForSeconds(4);
                level.sendParticles(ParticleTypes.LAVA, event.getEntity().getX(), event.getEntity().getY(0.6), event.getEntity().getZ(), 3, 0.2, 0.2, 0.2, 0);
            }
            ItemStack weapon = event.getSource().getWeaponItem();
            if (Traits.vocation(player) == Vocation.SMITH && weapon != null && (Weapon.of(weapon) == Weapon.HAMMER || Weapon.of(weapon) == Weapon.AXE) && player.getRandom().nextFloat() < 0.2F && event.getEntity().getMaxHealth() < 300) {
                Gifts.effect(event.getEntity(), MobEffects.SLOWNESS, 30, 5);
                Gifts.effect(event.getEntity(), MobEffects.WEAKNESS, 30, 1);
                level.playSound(null, event.getEntity().blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, 1.4F);
            }
        }
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().isDirect() && event.getSource().getEntity() instanceof LivingEntity foe && taken(player) < 1) foe.igniteForSeconds(4);
    }

    /** The beast of a tamer that kills feeds both. Spirits do not die: they go. */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Wolf wolf && wolf.getPersistentData().contains(FLEETING)) {
            event.setCanceled(true);
            wolf.setHealth(1);
            wolf.getPersistentData().putLong(FLEETING, 1);
            return;
        }
        ServerPlayer owner = Allies.owner(event.getSource().getEntity());
        if (owner == null || Traits.vocation(owner) != Vocation.TAMER || event.getEntity() == owner) return;
        owner.heal(2);
        if (event.getSource().getEntity() instanceof LivingEntity pet) pet.heal(4);
    }

    /** Cooks do not chew: half the time for food. Both sides count it. */
    @SubscribeEvent
    public static void onChew(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player && event.getDuration() > 2 && event.getItem().has(net.minecraft.core.component.DataComponents.FOOD) && Traits.vocation(player) == Vocation.COOK) event.setDuration(event.getDuration() - 1);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Vocation vocation = Traits.vocation(player);
        // the first time, or the first time since there are abilities
        if (vocation != null && player.tickCount % 100 == 60 && !Chronicle.of(player).known().contains("trades")) {
            Chronicle.learn(player, "trades");
            Component name = Component.translatable("craft." + DragonHeroes.ID + "." + vocation.id());
            player.sendSystemMessage(Component.translatable("message." + DragonHeroes.ID + ".craft", Component.keybind("key." + DragonHeroes.ID + ".craft").withColor(0xF0C860), name.copy().withColor(vocation.color), Component.translatable("craft." + DragonHeroes.ID + "." + vocation.id() + ".desc")).withColor(0xD8D0C0));
        }
        if (vocation == Vocation.MINER && player.tickCount % 40 == 0 && under(player)) player.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.HASTE, 60, 0, true, false, true));
        Now now = NOW.get(player.getUUID());
        if (now == null) return;
        if (now.second > 0) now.second--;
        if (!now.marked.isEmpty()) {
            now.marked.replaceAll((_, left) -> left - 1);
            now.marked.values().removeIf(left -> left <= 0);
        }
        if (now.hot > 0) {
            if (--now.hot % 4 == 0) {
                double a = Math.toRadians(player.yBodyRot + 40);
                player.level().sendParticles(now.hot % 12 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, player.getX() - Math.sin(a) * 0.55, player.getY() + 0.95, player.getZ() + Math.cos(a) * 0.55, 1, 0.08, 0.12, 0.08, 0.005);
            }
            if (now.hot == 0) player.level().playSound(null, player, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.3F, 1.2F);
        }
    }

    /** @return whether this spell, the fifth of a mage, is free */
    static boolean free(ServerPlayer player) {
        if (Traits.vocation(player) != Vocation.MAGE) return false;
        Now now = now(player);
        return now.castAt == player.tickCount ? now.castFree : now.casts >= 4;
    }

    static void cast(ServerPlayer player) {
        if (Traits.vocation(player) != Vocation.MAGE) return;
        Now now = now(player);
        now.castFree = free(player);
        now.castAt = player.tickCount;
        now.casts = now.castFree ? 0 : now.casts + 1;
        if (now.casts == 4) player.level().sendParticles(player, ParticleTypes.WITCH, false, false, player.getX(), player.getY(1), player.getZ(), 6, 0.3, 0.2, 0.3, 0);
    }

    // ---- what does not last

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().getPersistentData().contains(FLEETING)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFade(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Wolf wolf) || !(wolf.level() instanceof ServerLevel level) || wolf.tickCount % 5 != 0) return;
        long until = wolf.getPersistentData().getLongOr(FLEETING, 0);
        if (until == 0) return;
        level.sendParticles(ParticleTypes.SOUL, wolf.getX(), wolf.getY(0.6), wolf.getZ(), 1, 0.25, 0.2, 0.25, 0.01);
        if (level.getGameTime() < until && wolf.getOwner() != null) return;
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, wolf.getX(), wolf.getY(0.5), wolf.getZ(), 20, 0.3, 0.3, 0.3, 0.04);
        wolf.discard();
    }

    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        NOW.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppedEvent event) {
        NOW.clear();
    }
}
