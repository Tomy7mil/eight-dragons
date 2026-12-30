package dragonrealms.faith.item;

import dragonrealms.faith.Grace;
import dragonrealms.faith.Noises;
import dragonrealms.faith.mob.Sign;
import dragonrealms.realm.Faith;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/** The weapons of the knights, each one with a power on the right button that goes as strong as its owner strikes. */
public class Arm extends Lored {
    public enum Kind {
        HOLY_LONGSWORD(Faith.CATHOLIC, 9, 1.6F, 240), HOLY_HALBERD(Faith.CATHOLIC, 11, 1.1F, 360), HELL_SWORD(Faith.SATANIC, 10, 1.4F, 260), HELL_SCYTHE(Faith.SATANIC, 11.5F, 1.1F, 220);

        public final Faith faith;
        public final float damage, speed;
        final int rest;

        Kind(Faith faith, float damage, float speed, int rest) {
            this.faith = faith;
            this.damage = damage;
            this.speed = speed;
            this.rest = rest;
        }

        public String id() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    public final Kind kind;

    public Arm(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(stack)) return InteractionResult.FAIL;
        if (!(world instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        if (!this.act(level, player)) return InteractionResult.FAIL;
        if (!player.isCreative()) stack.hurtAndBreak(2, player, hand.asEquipmentSlot());
        player.getCooldowns().addCooldown(stack, player.isCreative() ? 20 : this.kind.rest);
        return InteractionResult.SUCCESS;
    }

    private boolean act(ServerLevel level, Player player) {
        float power = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        switch (this.kind) {
            case HOLY_LONGSWORD -> {
                Sign.put(level, Sign.Kind.JUDGEMENT, Faith.CATHOLIC, player, Grace.ahead(player, 20), 2.6, power * 1.5F, 14, 42);
                level.playSound(null, player, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 1.7F);
            }
            case HOLY_HALBERD -> {
                Sign.put(level, Sign.Kind.VOW, Faith.CATHOLIC, player, player.position(), 4.5, 0, 0, 160).on(player);
                for (LivingEntity e : Grace.near(player, level, player.position(), 4.5, 2.5)) Grace.hit(Faith.CATHOLIC, player, player, e, power * 0.8F, 1.1, 0.35);
                level.playSound(null, player, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9F, 1.6F);
            }
            case HELL_SWORD -> {
                Vec3 f = Vec3.directionFromRotation(0, player.getYRot());
                List<LivingEntity> met = Grace.near(player, level, player.position(), 5, 2.5).stream().filter(e -> e.position().subtract(player.position()).multiply(1, 0, 1).normalize().dot(f) > 0.3).toList();
                for (LivingEntity e : met) if (Grace.hit(Faith.SATANIC, player, player, e, power * 1.1F, 0.4, 0.15)) {
                    e.igniteForSeconds(6);
                    player.heal(2);
                }
                for (int i = -4; i <= 4; i++) {
                    Vec3 d = f.yRot(i * 0.19F);
                    level.sendParticles(ParticleTypes.FLAME, player.getX() + d.x * 2.6, player.getY() + 1, player.getZ() + d.z * 2.6, 7, d.x * 0.6, 0.15, d.z * 0.6, 0.04);
                }
                level.playSound(null, player, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1, 0.6F);
                level.playSound(null, player, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.6F);
            }
            case HELL_SCYTHE -> {
                List<LivingEntity> met = Grace.near(player, level, Grace.ahead(player, 18), 3, 3).stream().filter(player::hasLineOfSight).limit(4).toList();
                if (met.isEmpty()) return false;
                for (LivingEntity e : met) {
                    Sign.put(level, Sign.Kind.CHAIN, Faith.SATANIC, player, e.position(), 1, 0, 0, 16).on(e);
                    if (!Grace.hit(Faith.SATANIC, player, player, e, power * 0.7F, 0, 0)) continue;
                    Vec3 to = player.position().subtract(e.position());
                    double hold = 1 - Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * 0.8;
                    e.setDeltaMovement(to.x * 0.2 * hold, Math.min(0.5, 0.3 + to.y * 0.1), to.z * 0.2 * hold);
                    e.syncVelocity = true;
                    e.igniteForSeconds(3);
                    e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1), player);
                }
                level.playSound(null, player, Noises.CHAIN_SNAP, SoundSource.PLAYERS, 1.4F, 0.6F);
            }
        }
        return true;
    }

    /** Called when a blow of a player lands: more for whom the faith weighs on. */
    public float weigh(LivingEntity target) {
        return Grace.weight(this.kind.faith, target);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (this.kind == Kind.HELL_SWORD) target.igniteForSeconds(4);
        if (this.kind == Kind.HOLY_LONGSWORD && target.level() instanceof ServerLevel level && Grace.unholy(target)) level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(), 8, 0.2, 0.3, 0.2, 0.08);
        if (this.kind == Kind.HELL_SCYTHE) attacker.heal(0.75F);
    }
}
