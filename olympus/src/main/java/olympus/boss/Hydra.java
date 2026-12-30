package olympus.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Sounds;
import olympus.Theme;
import olympus.entity.Missile;
import olympus.entity.Zone;
import olympus.net.FxKind;
import olympus.net.Payloads;

import java.util.ArrayList;
import java.util.List;

/** Cut one head and two will grow, unless fire closes the wound. The one in the middle cannot die. */
final class Hydra extends Boss {
    private static final int HEADS = 7, WOUND = 130;
    /** ticks until a wound closes with new heads; 0: there is a head, -1: there is none and there may be, -2: burnt for ever */
    private final int[] wound = new int[HEADS];
    private float cut;

    Hydra(EntityType<? extends Boss> type, Level level) {
        super(type, level, BossKind.HYDRA);
        if (!level.isClientSide()) this.regrow();
    }

    private void regrow() {
        this.cut = 0;
        for (int i = 0; i < HEADS; i++) this.head(i, i < 5 ? 0 : -1);
    }

    private void head(int i, int state) {
        this.wound[i] = state;
        this.hide(neck(i), state != 0);
    }

    private static String neck(int i) {
        return "neck" + i + "_1";
    }

    @Override
    public List<String> hideable() {
        List<String> all = new ArrayList<>();
        for (int i = 0; i < HEADS; i++) all.add(neck(i));
        return all;
    }

    private int heads() {
        int n = 0;
        for (int w : this.wound) if (w == 0) n++;
        return n;
    }

    @Override
    protected void addAttacks() {
        this.add("strike").range(0, 6).weight(16).lock(20).at(2, () -> this.tellCone(6, 40, 10)).at(12, () -> this.snap(1)).at(18, () -> this.snap(2)).at(24, () -> this.snap(0));
        this.add("breathe").range(1, 14).weight(13).rest(150).lock(10).at(1, () -> {
            this.tellCone(11, 46, 15);
            this.fx(FxKind.CHARGE, this.mouth(), 2.4F, 14);
        }).every(t -> {
            if (t < 16 || t > 56) return;
            if (this.getTarget() != null) this.face(this.getTarget().position(), 1.4F);
            this.breathe(Theme.VENOM, this.mouth().add(this.forward().yRot((t % 3 - 1) * 0.5F)), t, 11, 46, 0.14F + 0.045F * this.heads(), e -> this.weaken(e, MobEffects.POISON, 70, 1));
            if (t % 12 == 0) this.zone(Zone.Kind.VENOM, this.floor(this.ahead(7, 1, this.random.nextGaussian() * 3)), 2, 110, 0.25F);
        });
        Attack spit = this.add("spit").range(5, 28).weight(14).rest(80).lock(36);
        for (int i = 0; i < HEADS; i++) {
            int n = i;
            spit.at(12 + i * 4, () -> {
                if (this.wound[n] == 0) this.venom(n);
            });
        }
        this.add("tailspin").range(0, 5).weight(11).rest(90).lock(1).at(1, () -> this.tellCircle(this.position(), 7, 13)).at(13, () -> this.slash(6.4, 0)).at(14, () -> {
            this.sound(SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.5F);
            this.circle(this.position(), 7, 1, 1.2, 0.35);
        });
        this.add("stomp").range(0, 10).weight(9).rest(130).at(2, () -> this.tellCircle(this.position(), 4.4, 18)).at(20, () -> {
            this.fx(FxKind.IMPACT, this.position(), 4.4F, 22);
            this.sound(SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6F);
            this.circle(this.position(), 4.4, 1.1F, 0.8, 0.5);
            this.ripple(this.position(), 15, 0.7, 0.7F);
        });
        this.add("swamp", "roar").phase(2).range(0, 30).weight(11).rest(240).at(14, () -> {
            this.roar();
            for (int i = 0; i < 9; i++) {
                Vec3 at = i % 3 == 0 && this.getTarget() != null ? this.floor(this.getTarget().position()) : this.somewhere(2, this.kind.arena * 0.75);
                this.later(i * 4, () -> {
                    this.zone(Zone.Kind.SERPENTS, at, 2.2F, 70, 0.8F);
                    this.zone(Zone.Kind.VENOM, at, 2.2F, 150, 0.25F);
                });
            }
        });
    }

    private void snap(int head) {
        // a neck that is not there does not bite
        if (this.wound[head] != 0) return;
        this.sound(SoundEvents.PHANTOM_BITE, 2, 0.4F);
        this.slash(5, 2);
        this.cone(6, 42, head == 0 ? 1.1F : 0.75F, 0.5, 0.2);
    }

    private void venom(int head) {
        LivingEntity target = this.getTarget();
        if (target == null) return;
        this.sound(SoundEvents.LLAMA_SPIT, 2, 0.5F);
        Vec3 from = this.ahead(4, 4.4, (head % 2 == 0 ? 0.5 : -0.5) * head), to = target.position().add(this.random.nextGaussian() * head * 0.4, 0, this.random.nextGaussian() * head * 0.4);
        this.shoot(Missile.Kind.GLOB, from, to.add(0, from.distanceTo(to) * 0.24, 0), 1.05, 0.7F).scale(1.3F).onHit(e -> this.weaken(e, MobEffects.POISON, 100, 1)).onLand(at -> this.zone(Zone.Kind.VENOM, this.floor(at), 1.8F, 90, 0.25F));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        for (int i = 0; i < HEADS; i++) {
            if (this.wound[i] <= 0) continue;
            if (this.wound[i] % 8 == 0) Payloads.fx(level, FxKind.IMPACT, Theme.BLOOD, this.stump(i), 0.5F, 9);
            if (--this.wound[i] > 0) continue;
            // two for one
            this.grow(i);
            for (int k = HEADS - 1; k > 0; k--)
                if (this.wound[k] == -1) {
                    this.grow(k);
                    break;
                }
            this.heal(this.getMaxHealth() * 0.035F);
            this.wound[i] = 0;
        }
    }

    private void grow(int i) {
        this.head(i, 0);
        this.fx(FxKind.HEAL, this.stump(i), 1.6F, 26);
        this.sound(Sounds.HISS, 3, 0.4F);
    }

    private Vec3 stump(int i) {
        return this.ahead(1.9, 2.4, i == 0 ? 0 : (i % 2 == 0 ? -0.45 : 0.45) * i);
    }

    @Override
    protected float defend(DamageSource source, float amount) {
        boolean fire = source.is(DamageTypeTags.IS_FIRE) || source.is(Theme.FIRE.damage) || this.isOnFire() || source.getEntity() instanceof LivingEntity by && this.burns(by);
        if (fire) for (int i = 1; i < HEADS; i++)
            if (this.wound[i] > 0) {
                this.wound[i] = -2;
                Payloads.fx(this.server(), FxKind.ERUPT, Theme.FIRE, this.stump(i), 1.2F, 24);
                this.sound(SoundEvents.FIRE_EXTINGUISH, 2, 0.6F);
            }
        this.cut += amount;
        if (this.cut > this.getMaxHealth() * 0.05F && this.state() == State.FIGHTING) this.behead();
        return this.heads() == 1 ? amount * 1.5F : amount;
    }

    /** a torch in either hand is enough, as it was for Iolaus */
    private boolean burns(LivingEntity by) {
        return by.getOffhandItem().is(net.minecraft.world.item.Items.TORCH) || by.getMainHandItem().is(net.minecraft.world.item.Items.TORCH);
    }

    private void behead() {
        this.cut = 0;
        List<Integer> able = new ArrayList<>();
        for (int i = 1; i < HEADS; i++) if (this.wound[i] == 0) able.add(i);
        if (able.isEmpty()) return;
        int i = able.get(this.random.nextInt(able.size()));
        this.head(i, WOUND);
        Payloads.fx(this.server(), FxKind.IMPACT, Theme.BLOOD, this.stump(i).add(0, 1, 0), 2, 20);
        this.sound(SoundEvents.RAVAGER_HURT, 3, 0.5F);
        if (able.size() == 1) this.stun(120);
    }

    @Override
    protected void onReset() {
        this.regrow();
    }

    @Override
    public Vec3 mouth() {
        return this.ahead(4, 4.2, 0);
    }

    @Override
    public SoundEvent voice() {
        return SoundEvents.ENDER_DRAGON_GROWL;
    }
}
