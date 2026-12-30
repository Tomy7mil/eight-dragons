package olympus.boss;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Sounds;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.mob.Guardian;
import olympus.net.FxKind;

/** The dog of Hades lets everybody in and nobody out. As the Sibyl knew, a cake with honey makes its three heads forget their duty. */
final class Cerberus extends Boss {
    private Vec3 prey = Vec3.ZERO;
    private long hungry;

    Cerberus(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.CERBERUS);
    }

    @Override
    protected void addAttacks() {
        this.add("bites").range(0, 4).weight(16).lock(20).at(1, () -> this.tellCone(4.4, 34, 9)).at(10, () -> this.snap(0.7F)).at(16, () -> this.snap(0.7F)).at(22, () -> this.snap(1.1F));
        this.swing(this.add("claw"), 2, 12, 4, 60, 1, 0.8, 0.25, 0).range(0, 3).weight(9);
        this.add("breath").range(1, 12).weight(13).rest(140).lock(9).at(1, () -> {
            this.tellCone(10, 38, 13);
            this.fx(FxKind.CHARGE, this.mouth(), 2, 12);
        }).every(t -> {
            if (t < 14 || t > 50) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 1.8F);
            Vec3 side = this.forward().yRot((t % 3 - 1) * 0.45F);
            this.breathe(Theme.SOUL, this.mouth().add(side.scale(0.5)), t, 10, 38, 0.38F, e -> this.weaken(e, net.minecraft.world.effect.MobEffects.WITHER, 50, 0));
            if (t % 14 == 0) this.zone(Zone.Kind.FLAMES, this.floor(this.ahead(6, 1, 0)), 1.8F, 80, 0.3F);
        });
        this.add("pounce").range(5, 22).weight(12).rest(130).lock(9).at(3, () -> {
            this.prey = this.floor(this.getTarget() == null ? this.ahead(8, 0, 0) : this.getTarget().position());
            this.tellCircle(this.prey, 3.6, 23);
        }).at(12, () -> this.leap(this.prey, 14, 3.4, () -> {
            this.fx(FxKind.IMPACT, this.position(), 3.6F, 20);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 1.4F, 0.7F);
            this.circle(this.position(), 3.6, 1.2F, 0.7, 0.4);
            this.ripple(this.position(), 12, 0.75, 0.6F);
        }));
        this.add("volley", "bites").range(6, 26).weight(13).rest(90).lock(22).at(10, () -> this.fire(0.9)).at(16, () -> this.fire(-0.9)).at(22, () -> this.fire(0));
        this.add("howl", "roar").range(0, 26).weight(8).rest(420).at(14, () -> {
            this.roar();
            this.summon(Guardian.Kind.SHADE, 2 + this.phase() / 2, 5);
        });
        this.add("graves", "stomp").range(0, 20).weight(9).rest(170).at(20, () -> {
            this.sound(SoundEvents.WITHER_AMBIENT, 2, 0.5F);
            for (int i = 0; i < 6; i++) this.fall(Theme.SOUL, FxKind.HANDS, i == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(1, this.kind.arena * 0.7), 2.4, 20 + i * 3, 0.8F, e -> this.weaken(e, net.minecraft.world.effect.MobEffects.SLOWNESS, 60, 2));
        });
        this.add("hunt", "gallop").phase(2).range(4, 28).weight(13).rest(200).length(66).lock(8).pause(20).every(t -> {
            if (this.getTarget() != null) this.face(this.getTarget().position(), 3.2F);
            if (t % 6 == 0) this.zone(Zone.Kind.FLAMES, this.position(), 1.6F, 90, 0.35F);
            if (this.slide(this.forward(), 0.54) && t > 10) this.stopAttack();
            this.touch(0.3, 1.1F, 1.1, 0.45);
        });
    }

    private void snap(float power) {
        this.sound(SoundEvents.PHANTOM_BITE, 2, 0.5F);
        this.slash(3.6, 2);
        this.cone(4.4, 36, power, 0.35, 0.1);
        if (power > 1) return;
        this.slide(this.forward(), 0.5);
    }

    private void fire(double side) {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.sound(SoundEvents.GHAST_SHOOT, 2, 0.6F);
        Vec3 from = this.ahead(2.4, 2.9, side);
        this.shoot(Missile.Kind.FIREBALL, from, target.getBoundingBox().getCenter(), 0.95, 0.9F).seek(target, 0.035).blast(2.2, 0.6F * (float) this.kind.damage).onLand(at -> {
            if (this.phase() > 1) this.zone(Zone.Kind.FLAMES, this.floor(at), 1.6F, 70, 0.3F);
        });
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.CAKE) && !stack.is(Items.HONEY_BLOCK) || this.state() != State.FIGHTING) return super.mobInteract(player, hand);
        if (this.level().isClientSide()) return InteractionResult.SUCCESS;
        if (this.level().getGameTime() < this.hungry) return InteractionResult.FAIL;
        this.hungry = this.level().getGameTime() + 1200;
        stack.consume(1, player);
        this.sound(SoundEvents.HONEY_DRINK.value(), 3, 0.5F);
        this.stun(140);
        return InteractionResult.SUCCESS;
    }

    @Override
    public Vec3 mouth() {
        return this.ahead(2.6, 2.8, 0);
    }

    @Override
    public SoundEvent voice() {
        return Sounds.HOWL;
    }

    @Override
    public float pitch() {
        return 0.45F;
    }
}
