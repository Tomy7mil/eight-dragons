package dragondeep.mob;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import olympus.Theme;
import olympus.Wrath;
import olympus.entity.Missile;
import olympus.net.FxKind;

/** It floats and sings. Its notes look for whoever listens; its choir mends the others and runs over the floor in rings. Whoever comes too close holds only a robe. */
public class Chorister extends DeepCreature {
    private static final float[] TUNE = {1, 1.19F, 1.5F, 1.33F, 0.89F, 1.12F};

    public Chorister(EntityType<? extends Chorister> type, Level level) {
        super(type, level, "chorister", Theme.SOUL, new Voice(SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundEvents.EVOKER_HURT, SoundEvents.EVOKER_DEATH, 0.5F), true);
        this.keep = 8;
        this.hover = 0.4;
        this.act("note").range(3, 17).rest(46).aim(15).at(8, () -> this.sing(1)).at(16, () -> {
            for (int i = -1; i <= 1; i++) {
                Vec3 from = this.spot(0.9, i * 0.6, 1.9), to = this.aim(from).yRot(i * 0.35F);
                Missile.shoot(this, Missile.Kind.ORB, this.theme, from, to.scale(0.42), this.damage(0.62)).seek(this.getTarget(), 0.045).scale(0.8F).onHit(e -> e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0), this));
            }
            this.sing(2);
        });
        this.act("chant").range(0, 15).rest(240).weight(8).aim(20).during(20, 62, t -> {
            if (t % 7 == 0) this.sing(t / 7);
            if (t % 14 == 6) this.ripple(Wrath.floor(this.level(), this.position()), 11, 0.5, 0.7);
            if (t % 20 == 0) for (Mobile m : this.choir()) m.mend();
        }).at(4, () -> this.fx(FxKind.CHARGE, this.position().add(0, 1.4, 0), 1.8, 18));
        this.act("veil").range(0, 3.2).rest(120).weight(60).aim(0).at(14, () -> {
            Vec3 best = null;
            for (int i = 0; i < 16 && best == null; i++) {
                double a = this.random.nextDouble() * Math.PI * 2, r = 7 + this.random.nextDouble() * 4;
                best = this.footing(this.position().add(Math.cos(a) * r, 0, Math.sin(a) * r));
            }
            if (best == null) return;
            this.fx(FxKind.SUMMON, this.position(), 1.4, 20);
            this.teleportTo(best.x, best.y + 0.3, best.z);
            this.fx(FxKind.SUMMON, this.position(), 1.4, 20);
            this.playSound(SoundEvents.ALLAY_DEATH, 1, 0.6F);
        });
    }

    private void sing(int i) {
        this.playSound(dragondeep.Content.CHIME.get(), 1.3F, 0.6F * TUNE[Math.floorMod(i, TUNE.length)]);
    }

    /** Those close by who might have said it: whoever has a name of their own and goes about with people. */
    private static java.util.List<LivingEntity> friends(ServerLevel level, net.minecraft.server.level.ServerPlayer player) {
        return level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48), e -> !(e instanceof net.minecraft.world.entity.player.Player) && net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("dragon_realms") && !e.getName().getString().equals(e.getType().getDescription().getString()))
                .stream().sorted(java.util.Comparator.comparingDouble(player::distanceToSqr)).toList();
    }

    private static boolean danger(LivingEntity e) {
        return e.getHealth() < e.getMaxHealth() * 0.6F || e.hurtTime > 0 || e instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null;
    }

    /** What companions say on the way, any day. Down here, from the wrong side, it sounds different. */
    private static final String[] LINES = {"bond.dragon_realms.idle.kind.0", "bond.dragon_realms.idle.shy.1", "bond.dragon_realms.yes.follow.0", "mind.dragon_realms.idle.count.1", "mind.dragon_realms.idle.lean.2", "mind.dragon_realms.idle.stroll.0", "mind.dragon_realms.idle.dance.0"};
    private int speaks = 500;

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (this.getTarget() != null || this.act != null || --this.speaks > 0) return;
        this.speaks = 700 + this.random.nextInt(900);
        if (!(level.getNearestPlayer(this, 30) instanceof net.minecraft.server.level.ServerPlayer p) || p.isSpectator() || !dragondeep.DragonDeep.here(level) || p.getHealth() < p.getMaxHealth() * 0.6F) return;
        // nobody who really is in danger is mocked, and nothing it says asks for anything or warns of anything
        if (!level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() != null).isEmpty()) return;
        var friends = friends(level, p);
        if (friends.stream().anyMatch(Chorister::danger)) return;
        var who = friends.isEmpty() ? null : friends.getFirst().getDisplayName();
        var line = net.minecraft.network.chat.Component.translatable(LINES[this.random.nextInt(LINES.length)]);
        this.play("speak");
        level.playSound(null, this, dragondeep.Content.WHISPER.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.4F, 0.9F);
        p.sendOverlayMessage((who == null ? net.minecraft.network.chat.Component.translatable("message.dragon_deep.voice", line) : net.minecraft.network.chat.Component.translatable("message.dragon_deep.voice.of", who, line)).withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
    }

    private record Mobile(DeepCreature who) {
        void mend() {
            if (this.who.getHealth() >= this.who.getMaxHealth()) return;
            this.who.heal(this.who.getMaxHealth() * 0.06F);
            olympus.net.Payloads.fx((ServerLevel) this.who.level(), FxKind.HEAL, Theme.SOUL, this.who.position().add(0, 1, 0), 0.9F, 16);
        }
    }

    private java.util.List<Mobile> choir() {
        return this.level().getEntitiesOfClass(DeepCreature.class, this.getBoundingBox().inflate(14), LivingEntity::isAlive).stream().map(Mobile::new).toList();
    }

    @Override
    public float gaze() {
        return 0.6F;
    }

    @Override
    protected float stride() {
        return 12;
    }
}
