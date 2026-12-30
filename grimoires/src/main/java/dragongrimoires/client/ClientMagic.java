package dragongrimoires.client;

import dragongrimoires.DragonGrimoires;
import dragongrimoires.School;
import dragongrimoires.client.Painter.Tex;
import dragongrimoires.entity.SpellEntity;
import dragongrimoires.network.Payloads;
import dragongrimoires.spell.Inscription;
import dragongrimoires.spell.Spell;
import dragongrimoires.spell.Spells;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** What the client knows about magic, and everything drawn around casters and spell entities. */
@EventBusSubscriber(modid = DragonGrimoires.ID, value = Dist.CLIENT)
public final class ClientMagic {
    private static final int RECOVER = 9;

    static final class Cast {
        final Spell spell;
        final int time;
        int age, released = -1;
        boolean cancelled;

        Cast(Spell spell, int time) {
            this.spell = spell;
            this.time = time;
        }
    }

    private static final Map<Integer, Cast> CASTS = new HashMap<>();
    private static final Map<String, long[]> COOLDOWNS = new HashMap<>();
    public static String selected = "";
    static float mana = 100, maxMana = 100, shownMana = 100;
    private static long clock;

    private ClientMagic() {
    }

    // ---- messages from the server

    public static void setMana(float value, float max) {
        mana = value;
        maxMana = max;
    }

    public static void setCooldown(String spell, int ticks) {
        COOLDOWNS.put(spell, new long[]{clock, clock + ticks});
    }

    /** @return the part of the cooldown still to wait, 1 to 0 */
    static float cooldown(Inscription spell, float partial) {
        long[] c = COOLDOWNS.get(spell.id());
        return c == null || c[1] <= clock ? 0 : Math.clamp((c[1] - clock - partial) / (c[1] - c[0]), 0F, 1F);
    }

    public static void onCasting(int entity, String id, int time, int phase) {
        if (phase == 0) {
            Spell spell = Spells.get(id);
            if (spell != null) CASTS.put(entity, new Cast(spell, time));
        } else {
            Cast cast = CASTS.get(entity);
            if (cast != null) {
                cast.released = 0;
                cast.cancelled = phase == 2;
            }
        }
    }

    public static void onEffect(Payloads.Effect e) {
        School school = School.values()[e.school()];
        switch (e.kind()) {
            case IMPACT -> {
                Fx.impact(school, e.a(), e.scale(), e.life());
                if (e.scale() > 4) Fx.shake(e.a(), 2.6F, 45);
            }
            case SIGIL -> Fx.sigil(school, e.a(), e.b(), e.scale(), e.life());
            case BOLT -> Fx.bolt(school, e.a(), e.b(), e.scale(), e.life());
            case STRIKE -> Fx.strike(e.a(), e.scale(), e.life());
            case SPIKE -> Fx.spike(e.a(), e.b(), e.scale(), e.life());
            case WINGS -> Fx.wings(school, e.entity(), e.life());
            case BLINK -> Fx.blink(e.a(), e.b(), e.life());
            case BUBBLE -> Fx.bubble(e.entity(), e.scale(), e.life());
            case VINES -> PlantFx.vines(e.entity(), e.life());
            case FANG -> EarthFx.fang(e.a(), e.b(), e.scale(), e.life(), e.entity());
            case BULWARK -> EarthFx.bulwark(e.entity(), e.scale(), e.life());
            case MANTLE -> WindFx.mantle(e.entity(), e.scale(), e.life());
            case DOWNBURST -> WindFx.downburst(e.a(), e.scale(), e.life());
            case DRAIN -> PlantFx.drain(e.a(), e.entity(), e.scale(), e.life());
            case SHOCKWAVE -> Fx.shockwave(school, e.a(), e.scale(), e.life());
            case RAY -> GreaterFx.ray(school, e.a(), e.b(), e.scale(), e.life());
            case PILLAR -> GreaterFx.pillar(school, e.a(), e.scale(), e.life());
            case HEAL -> GreaterFx.heal(school, e.entity(), e.a(), e.scale(), e.life());
            case AURA -> GreaterFx.aura(school, e.entity(), e.scale(), e.life());
            case DOME -> GreaterFx.dome(school, e.entity(), e.a(), e.scale(), e.life());
            case RING -> GreaterFx.ring(school, e.a(), e.b(), e.scale(), e.life());
            case PORTAL -> GreaterFx.portal(school, e.a(), e.b(), e.scale(), e.life());
            case MIST -> GreaterFx.mist(e.entity(), e.life());
            case RIFT -> GreaterFx.rift(e.a(), e.b(), e.scale(), e.life());
            case SHARDFALL -> GreaterFx.shardfall(e.a(), e.life(), e.entity());
            case SLASH -> GreaterFx.slash(school, e.a(), e.b(), e.scale(), e.life(), e.entity());
        }
    }

    // ---- state

    static CastPose.Frame frame(int entity, float partial) {
        Cast cast = CASTS.get(entity);
        if (cast == null) return null;
        float age = cast.age + partial, charge = Mth.smoothstep(Math.clamp(age / Math.max(3, cast.time * 0.8F), 0F, 1F));
        float in = Math.clamp(age / 3, 0F, 1F);
        if (cast.released < 0) return new CastPose.Frame(cast.spell.pose, charge, cast.spell.channel > 0 && age > cast.time ? 1 : 0, in, age);
        float after = (cast.released + partial) / RECOVER;
        return new CastPose.Frame(cast.spell.pose, charge, cast.cancelled ? 0 : Math.min(after + 0.15F, 1), in * Math.clamp((1 - after) * 2.2F, 0F, 1F), age);
    }

    static Cast ownCast() {
        var player = Minecraft.getInstance().player;
        return player == null ? null : CASTS.get(player.getId());
    }

    /** @return progress of the player's own cast, or -1 */
    static float ownProgress(float partial) {
        Cast cast = ownCast();
        return cast == null || cast.released >= 0 ? -1 : cast.spell.channel > 0 && cast.age >= cast.time ? 1 : Math.min(1, (cast.age + partial) / cast.time);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        clock++;
        shownMana += (mana - shownMana) * 0.35F;
        Fx.tick();
        for (Iterator<Map.Entry<Integer, Cast>> i = CASTS.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<Integer, Cast> entry = i.next();
            Cast cast = entry.getValue();
            cast.age++;
            if (cast.released >= 0 && ++cast.released > RECOVER || cast.age > 1200 || !(mc.level.getEntity(entry.getKey()) instanceof LivingEntity caster)) {
                i.remove();
                continue;
            }
            if (cast.released < 0) tickCaster(mc.level, caster, cast);
        }
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof SpellEntity spell) tickSpell(mc.level, spell);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        CASTS.clear();
        COOLDOWNS.clear();
        Fx.clear();
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (Fx.shake < 0.02F) return;
        float t = clock + (float) event.getPartialTick();
        event.setPitch(event.getPitch() + Mth.sin(t * 2.3F) * Fx.shake);
        event.setYaw(event.getYaw() + Mth.sin(t * 1.9F + 1) * Fx.shake * 0.8F);
        event.setRoll(event.getRoll() + Mth.sin(t * 2.7F + 2) * Fx.shake * 0.9F);
    }

    // ---- drawing

    private static boolean firstPerson(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        return entity == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
    }

    /** Where the power gathers: the tip of the wand. */
    private static Vec3 focus(LivingEntity caster, Spell.Pose pose, float partial, boolean released) {
        Vec3 look = caster.getViewVector(partial);
        if (firstPerson(caster)) {
            Vec3 side = Vec3.directionFromRotation(0, caster.getViewYRot(partial) + 90), up = side.cross(look);
            return caster.getEyePosition(partial).add(look.scale(1.35)).add(side.scale(pose == Spell.Pose.CHANNEL ? 0.2 : 0.42)).add(up.scale(pose == Spell.Pose.SKY && !released ? 0.25 : -0.18));
        }
        Vec3 feet = caster.getPosition(partial);
        float yaw = Mth.rotLerp(partial, caster.yBodyRotO, caster.yBodyRot);
        Vec3 forward = Vec3.directionFromRotation(0, yaw), side = Vec3.directionFromRotation(0, yaw + 90);
        return switch (pose) {
            case SKY -> feet.add(0, 2.75, 0).add(forward.scale(0.1));
            case SLAM -> feet.add(0, 2.45, 0).add(side.scale(0.35)).add(forward.scale(0.2));
            case CHANNEL -> feet.add(0, 1.3, 0).add(look.scale(1.05));
            case THRUST -> released ? feet.add(0, 1.35, 0).add(look.scale(1.2)).add(side.scale(0.3)) : feet.add(0, 1.75, 0).add(side.scale(0.65)).subtract(forward.scale(0.1));
        };
    }

    private static void tickCaster(ClientLevel level, LivingEntity caster, Cast cast) {
        School school = cast.spell.school;
        Vec3 focus = focus(caster, cast.spell.pose, 1, false);
        float reach = firstPerson(caster) ? 0.35F : 1;
        // power flows from the surroundings to the wand
        for (int i = 0; i < (cast.time > 20 ? 4 : 2); i++) {
            Vec3 from = focus.add(Fx.randomDirection().scale((0.7 + Fx.RANDOM.nextFloat() * 0.9) * reach));
            float size = (0.05F + Fx.RANDOM.nextFloat() * 0.05F) * reach;
            Fx.add(9, (p, age, t) -> {
                Vec3 now = focus(caster, cast.spell.pose, p.partial, false).lerp(from, (1 - t) * (1 - t));
                p.sprite(Tex.GLOW, now, size * 2.2F, 0, school.color, t);
                p.sprite(Tex.GLOW, now, size, 0, school.core, t);
            });
        }
        // and rises from the circle on the floor
        double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI;
        Vec3 rim = caster.position().add(Math.cos(a) * 1.35, 0.1, Math.sin(a) * 1.35);
        if (school == School.LIGHTNING) {
            if (cast.age % 3 == 0) {
                long seed = Fx.RANDOM.nextLong();
                Vec3 top = rim.add(0, 0.6 + Fx.RANDOM.nextFloat() * 0.9, 0);
                Fx.add(4, (p, age, t) -> p.bolt(rim, top, 0.018F, school.color, school.core, 1 - t, seed, 0));
            }
        } else if (school == School.WATER) Fx.drop(rim, new Vec3(Math.cos(a) * -0.02, 0.17 + Fx.RANDOM.nextFloat() * 0.08, Math.sin(a) * -0.02), 14, 0.07F);
        else if (school == School.EARTH) EarthFx.stone(rim, new Vec3(Math.sin(a) * 0.03, 0.13 + Fx.RANDOM.nextFloat() * 0.07, Math.cos(a) * -0.03), 16, 0.05F + Fx.RANDOM.nextFloat() * 0.05F, cast.age % 3 == 0);
        else if (school == School.WIND) {
            WindFx.curl(rim, new Vec3(Math.sin(a) * 0.1, 0.09 + Fx.RANDOM.nextFloat() * 0.05, Math.cos(a) * -0.1), 14, 0.1F, 0.2F, 0.8F);
            if (cast.age % 4 == 0) WindFx.feather(rim, new Vec3(Math.sin(a) * 0.06, 0.12, Math.cos(a) * -0.06), 22, 0.13F);
        } else if (school == School.PLANT) PlantFx.leaf(rim, new Vec3(Math.sin(a) * 0.05, 0.1 + Fx.RANDOM.nextFloat() * 0.05, Math.cos(a) * -0.05), 18, 0.1F, cast.age % 3 == 0);
        else if (school == School.ARCANE) GreaterFx.star(rim, new Vec3(Math.sin(a) * 0.03, 0.07 + Fx.RANDOM.nextFloat() * 0.05, Math.cos(a) * -0.03), 18, 0.15F);
        else Fx.puff(rim, new Vec3(0, 0.07 + Fx.RANDOM.nextFloat() * 0.06, 0), 16, 0.12F, 0.03F, school.core, school.color, 0.9F, 0);

        if (cast.spell.id.equals("dragon_breath") && cast.age >= cast.time) breath(level, caster);
    }

    private static void breath(ClientLevel level, LivingEntity caster) {
        Vec3 look = caster.getLookAngle(), from = focus(caster, Spell.Pose.CHANNEL, 1, true), motion = caster.getDeltaMovement();
        for (int i = 0; i < 8; i++) {
            Vec3 d = look.add(Fx.randomDirection().scale(0.15)).scale(0.7 + Fx.RANDOM.nextFloat() * 0.32).add(motion.x, 0, motion.z);
            Fx.flame(from.add(look.scale(Fx.RANDOM.nextFloat() * 0.7)), d, 13 + Fx.RANDOM.nextInt(8), 0.1F, 0.75F + Fx.RANDOM.nextFloat() * 0.55F, i % 4 * 0.45F, 0.9F);
        }
        for (int i = 0; i < 3; i++) Fx.spark(from, look.add(Fx.randomDirection().scale(0.22)).scale(0.75), 14, 0.035F, 0xFFE08A, 0.01F);
        if (level.getRandom().nextInt(3) == 0) {
            Vec3 at = from.add(look.scale(5 + Fx.RANDOM.nextFloat() * 3)).add(Fx.randomDirection());
            level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, look.x * 0.05, 0.06, look.z * 0.05);
        }
    }

    private static void tickSpell(ClientLevel level, SpellEntity spell) {
        Vec3 at = spell.position(), motion = spell.getDeltaMovement();
        switch (spell.kind()) {
            case LANCE -> {
                for (int i = 0; i < 3; i++)
                    Fx.flame(at.subtract(motion.scale(Fx.RANDOM.nextFloat())), Fx.randomDirection().scale(0.03), 11, 0.3F, 0.12F, 0.8F, 0.9F);
                Fx.spark(at, Fx.randomDirection().scale(0.12), 9, 0.03F, 0xFFE08A, 0.03F);
            }
            case SHARD -> Fx.puff(at, Fx.randomDirection().scale(0.015), 10, 0.16F, 0.03F, 0xFFFFFF, 0x5CC8FF, 0.5F, 0.001F);
            case ORB -> {
                Fx.spark(at.add(Fx.randomDirection().scale(0.5)), Fx.randomDirection().scale(0.13), 8, 0.03F, 0xE8D0FF, 0);
                Fx.puff(at, Fx.randomDirection().scale(0.03), 14, 0.7F, 0.15F, 0xC79BFF, 0x4B1FA8, 0.35F, 0);
            }
            case METEOR -> {
                for (int i = 0; i < 9; i++) {
                    Vec3 d = Fx.randomDirection();
                    Fx.flame(at.subtract(motion.scale(Fx.RANDOM.nextFloat())).add(d.scale(spell.size() * 0.9)), d.scale(0.06).subtract(motion.scale(0.05)), 18 + Fx.RANDOM.nextInt(12), 1.0F, 1.5F, Fx.RANDOM.nextFloat() * 1.2F, 0.9F);
                }
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y, at.z, 0, 0.02, 0);
                Fx.shake(at, 0.5F, 40);
            }
            case BLADE -> {
                Fx.drop(at.add(Fx.randomDirection().scale(0.5)), Fx.randomDirection().scale(0.04), 12, 0.07F);
                Fx.foam(at.subtract(motion.scale(0.4)), Fx.randomDirection().scale(0.03), 10, 0.25F, 0.08F, 0.45F);
            }
            case WAVE -> WaterFx.tickWave(spell, at, motion);
            case MAELSTROM -> WaterFx.tickMaelstrom(spell, at);
            case LEAF -> {
                if (spell.tickCount % 2 == 0) PlantFx.leaf(at, Fx.randomDirection().scale(0.03), 16, 0.09F, false);
                Fx.puff(at, Fx.randomDirection().scale(0.01), 9, 0.2F, 0.05F, 0xD8FF7C, 0x3C9A1C, 0.4F, 0);
            }
            case BOULDER -> {
                EarthFx.stone(at, Fx.randomDirection().scale(0.05), 12, 0.06F, spell.tickCount % 3 == 0);
                Fx.puff(at.subtract(motion.scale(0.5)), Fx.randomDirection().scale(0.02), 14, 0.35F, 0.7F, 0xD8B888, 0x7A5636, 0.35F, 0);
            }
            case COLOSSUS -> EarthFx.tickColossus(spell, at);
            case FEATHER -> {
                if (spell.tickCount % 2 == 0) WindFx.curl(at, Fx.randomDirection().scale(0.02), 10, 0.1F, 0.22F, 0.6F);
            }
            case UPDRAFT -> WindFx.tickUpdraft(spell, at);
            case ROC -> WindFx.tickRoc(spell, at);
            case BLOOM -> PlantFx.tickBloom(spell, at);
            case DEVOURER -> PlantFx.tickDevourer(spell, at);
            case BLIZZARD -> {
                float size = spell.size();
                for (int i = 0; i < 9; i++) {
                    double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = size * (0.35 + 0.65 * Math.sqrt(Fx.RANDOM.nextFloat()));
                    Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a)), around = new Vec3(-out.z, 0, out.x);
                    Fx.puff(at.add(out.scale(r)).add(0, Fx.RANDOM.nextFloat() * 3.6, 0), around.scale(0.3).add(out.scale(-0.05)), 18, 0.35F, 0.9F, 0xFFFFFF, 0x78BEEB, 0.2F, 0);
                }
                // hail
                if (spell.tickCount % 2 == 0 && spell.tickCount < spell.life() - 12) {
                    double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = size * Math.sqrt(Fx.RANDOM.nextFloat()) * 0.95;
                    Vec3 floor = at.add(Math.cos(a) * r, 0, Math.sin(a) * r), slant = new Vec3(-Math.sin(a) * 0.25, -1, Math.cos(a) * 0.25).normalize();
                    float length = 0.7F + Fx.RANDOM.nextFloat() * 0.6F;
                    Fx.add(9, (p, age, t) -> {
                        Vec3 tip = floor.subtract(slant.scale((1 - t) * 9));
                        p.crystal(tip.subtract(slant.scale(length)), slant, length, length * 0.16F, 0, 0xBFE9FF, 0.9F);
                        p.beam(tip.subtract(slant.scale(length * 3.5)), tip, 0, 0.12F, School.ICE.color, 0, 0.6F);
                    });
                    Fx.add(9 + 10, (p, age, t) -> {
                        if (age > 9) p.disc(Tex.RING, floor.add(0, 0.08, 0), new Vec3(0, 1, 0), (age - 9) * 0.12F, 0, School.ICE.core, (19 - age) / 10 * 0.8F);
                    });
                }
                if (spell.tickCount % 4 == 0) for (int i = 0; i < 6; i++) {
                    double a = Fx.RANDOM.nextFloat() * Mth.TWO_PI, r = size * Fx.RANDOM.nextFloat();
                    level.addParticle(ParticleTypes.SNOWFLAKE, at.x + Math.cos(a) * r, at.y + 2.5 + Fx.RANDOM.nextFloat() * 2, at.z + Math.sin(a) * r, -Math.sin(a) * 0.2, -0.12, Math.cos(a) * 0.2);
                }
            }
            default -> GreaterSpellsDraw.tick(spell, at, motion);
        }
    }

    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        Vector3f right = camera.orientation.transform(new Vector3f(1, 0, 0)), up = camera.orientation.transform(new Vector3f(0, 1, 0));
        float partial = mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Painter painter = new Painter(camera.pos, new Vec3(right), new Vec3(up), partial);
        CASTS.forEach((id, cast) -> {
            if (mc.level.getEntity(id) instanceof LivingEntity caster) drawCaster(painter, caster, cast);
        });
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof SpellEntity spell) {
                painter.zoom(spell.getPosition(partial), spell.area());
                drawSpell(painter, spell);
                painter.zoom(Vec3.ZERO, 1);
            }
        Fx.drawAll(painter);
        painter.submit(event.getPoseStack(), event.getSubmitNodeCollector());
    }

    private static void drawCaster(Painter p, LivingEntity caster, Cast cast) {
        Spell spell = cast.spell;
        School school = spell.school;
        Tex tex = Tex.sigil(school.ordinal());
        float age = cast.age + p.partial, charge = Math.min(1, age / cast.time);
        float alpha = cast.released < 0 ? 1 : Math.max(0, 1 - (cast.released + p.partial) / RECOVER);
        float burst = cast.released < 0 || cast.cancelled ? 1 : 1 + (1 - alpha) * 0.7F;
        boolean first = firstPerson(caster), big = spell.pose == Spell.Pose.SKY;
        Vec3 up = new Vec3(0, 1, 0), feet = caster.getPosition(p.partial), look = caster.getViewVector(p.partial);
        Vec3 focus = focus(caster, spell.pose, p.partial, cast.released >= 0 && !cast.cancelled);

        Fx.drawSigil(p, tex, school, feet.add(0, 0.05, 0), up, (big ? 2.1F : 1.45F) * Fx.easeOut(age / 6) * burst, age, alpha);
        if (big) {
            Fx.drawSigil(p, tex, school, feet.add(0, 3.4, 0), up, 1.7F * Fx.easeOut(age / 14) * burst, -age * 1.4F, alpha);
            p.disc(Tex.RING, feet.add(0, 3.4 + charge * 0.7, 0), up, 1.2F * charge * burst, age * 0.05F, school.core, alpha * 0.8F);
        }
        if (spell.pose == Spell.Pose.THRUST || spell.pose == Spell.Pose.CHANNEL) {
            // circle in front of the caster, the spell goes through it
            Vec3 gate = first ? focus.add(look.scale(0.5)) : feet.add(0, caster.getEyeHeight() - 0.25, 0).add(look.scale(1.5));
            float size = (first ? 0.34F : 0.85F) * Fx.easeOut(charge) * burst;
            Fx.drawSigil(p, tex, school, gate, look, size, age * 1.6F, alpha * (first ? 0.7F : 0.95F));
        }
        // orb growing at the tip of the wand
        float orb = (first ? 0.11F : 0.3F) * charge * alpha;
        p.sprite(Tex.GLOW, focus, orb * 2.6F * (1 + 0.12F * Mth.sin(age * 1.3F)), 0, school.color, 0.6F * alpha);
        p.sprite(Tex.GLOW, focus, orb * 1.1F, 0, school.core, alpha);
        if (school == School.LIGHTNING && !first && cast.released < 0)
            for (int i = 0; i < 2; i++) {
                Fx.RANDOM.setSeed((long) (age / 2) * 31 + i + caster.getId() * 977L);
                p.bolt(focus, focus.add(Fx.randomDirection().scale(0.55)), 0.012F, school.color, school.core, 0.9F, (long) (age / 2) + i * 100, 0);
                Fx.RANDOM.setSeed(System.nanoTime());
            }
        if (!first) drawBook(p, caster, school, age, alpha * Fx.easeOut(age / 5));
    }

    /** The grimoire opens and floats beside its owner while the pages turn. */
    private static void drawBook(Painter p, LivingEntity caster, School school, float age, float open) {
        if (open < 0.05F) return;
        float yaw = Mth.rotLerp(p.partial, caster.yBodyRotO, caster.yBodyRot);
        Vec3 forward = Vec3.directionFromRotation(0, yaw), left = Vec3.directionFromRotation(0, yaw - 90);
        drawOpenBook(p, caster.getPosition(p.partial).add(0, 1.12 + Mth.sin(age * 0.18F) * 0.05, 0).add(left.scale(0.72)).add(forward.scale(0.5)), forward, school, age, open);
    }

    /** @param forward horizontal, away from whoever reads it */
    static void drawOpenBook(Painter p, Vec3 at, Vec3 forward, School school, float age, float open) {
        Vec3 left = new Vec3(forward.z, 0, -forward.x);
        // the book leans towards the reader
        Vec3 across = left.scale(-1), tall = forward.scale(0.82).add(0, 0.57, 0), out = across.cross(tall).normalize();
        double spread = 0.3 + 1.0 * open;
        float half = 0.3F * Math.min(1, open * 1.5F), height = 0.2F * Math.min(1, open * 1.5F);
        Vec3 h = tall.normalize().scale(height);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 wing = across.scale(side * Math.sin(spread)).add(out.scale(Math.cos(spread))).scale(half);
            page(p, at.subtract(out.scale(0.02)), wing.scale(1.06), h.scale(1.08), side, 0, 0.5F);
            page(p, at, wing, h, side, 0.5F, 1);
        }
        for (int i = 0; i < 3; i++) {
            double turn = (age * 0.09 + i / 3.0) % 1, a = Mth.lerp(turn, spread, -spread);
            Vec3 wing = across.scale(Math.sin(a)).add(out.scale(Math.cos(a))).scale(half * 0.96);
            page(p, at.add(out.scale(0.01)), wing, h.scale(0.97), 1, 0.5F, 1);
        }
        p.sprite(Tex.GLOW, at.add(out.scale(0.15)), 0.55F * open, 0, school.color, 0.4F * open);
        p.disc(Tex.sigil(school.ordinal()), at.add(out.scale(0.32)), out, 0.24F * open, -age * 0.08F, school.color, 0.9F * open);
    }

    private static void page(Painter p, Vec3 spine, Vec3 wing, Vec3 h, int side, float v0, float v1) {
        p.quad(Tex.BOOK, spine.add(h), spine.add(wing).add(h), spine.add(wing).subtract(h), spine.subtract(h), side < 0 ? 0.5F : 0.5F, v0, side < 0 ? 0 : 1, v1, -1, -1);
    }

    private static void drawSpell(Painter p, SpellEntity spell) {
        SpellEntity.Kind kind = spell.kind();
        School school = kind.school;
        Vec3 at = spell.getPosition(p.partial), motion = spell.getDeltaMovement(), direction = motion.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : motion.normalize();
        float age = spell.tickCount + p.partial, size = spell.size();
        switch (kind) {
            case LANCE -> {
                trail(p, spell, at, 0.3F, 0xFF5A10, 0.75F);
                trail(p, spell, at, 0.1F, 0xFFF0B8, 1);
                p.sprite(Tex.GLOW, at, 0.95F + 0.1F * Mth.sin(age * 1.7F), 0, 0xFF6A14, 0.95F);
                p.sprite(Tex.GLOW, at, 0.4F, 0, 0xFFF3C0, 1);
                p.beam(at.subtract(direction.scale(0.5)), at.add(direction.scale(0.9)), 0.3F, 0, 0xFFD070, 1, 1);
                p.disc(Tex.RING, at.subtract(direction.scale(0.25)), direction, 0.42F, age * 0.3F, 0xFF9A30, 0.8F);
            }
            case SHARD -> {
                trail(p, spell, at, 0.12F, 0x7FD4FF, 0.7F);
                p.crystal(at.subtract(direction.scale(0.4 * size)), direction, 0.95F * size, 0.12F * size, age * 0.6F, 0xBFE9FF, 0.95F);
                p.sprite(Tex.GLOW, at, 0.5F * size, 0, 0x5CC8FF, 0.6F);
            }
            case ORB -> {
                float grow = Fx.easeOut(age / 8), beat = 1 + 0.08F * Mth.sin(age * 0.9F);
                p.sprite(Tex.GLOW, at, 1.9F * grow * beat, 0, 0x7A2CFF, 0.9F);
                p.sprite(Tex.GLOW, at, 0.85F * grow * beat, 0, 0xF3E4FF, 1);
                p.sprite(Tex.PUFF, at, 0.8F * grow, age * 0.12F, 0xB47CFF, 0.8F);
                for (int i = 0; i < 3; i++) {
                    Vec3 axis = new Vec3(Math.sin(age * 0.06 + i * 2.1), Math.cos(age * 0.045 + i * 1.3), Math.sin(i * 2.4 + age * 0.03)).normalize();
                    p.disc(i == 0 ? Tex.SIGIL_LIGHTNING : Tex.RING, at, axis, (0.95F + i * 0.13F) * grow, age * 0.15F, i == 0 ? 0xC79BFF : 0x9A5CFF, 0.75F);
                }
                for (int i = 0; i < 4; i++) {
                    long seed = (long) (age / 2) * 17 + i * 7919L;
                    double a = seed * 2.399, b = Math.sin(seed * 1.7);
                    Vec3 d = new Vec3(Math.cos(a) * Math.sqrt(1 - b * b), b, Math.sin(a) * Math.sqrt(1 - b * b));
                    p.bolt(at, at.add(d.scale(1.35 * grow)), 0.02F, school.color, school.core, 1, seed, 1);
                }
            }
            case BLADE -> WaterFx.blade(p, at, direction, size, age, spell.getId() * 2.4F);
            case WAVE -> WaterFx.wave(p, at, direction, age, spell.life());
            case MAELSTROM -> WaterFx.maelstrom(p, at, size, age, spell.life());
            case LEAF -> {
                float near = age < 8 ? 1 : PlantFx.near(p, at);
                trail(p, spell, at, 0.34F * near, 0x4CC020, 0.55F * near);
                trail(p, spell, at, 0.12F * near, 0xE8FFA0, 0.8F * near);
                PlantFx.razor(p, at, direction, size, age, spell.getId());
            }
            case BOULDER -> EarthFx.boulder(p, at, size * Math.min(1, 0.4F + age / 4), age, spell.getId());
            case COLOSSUS -> EarthFx.colossus(p, spell, at, age);
            case FEATHER -> {
                float near = age < 6 ? 1 : PlantFx.near(p, at);
                trail(p, spell, at, 0.11F * near, 0xB8F0F4, 0.7F * near);
                WindFx.plume(p, at.subtract(direction.scale(0.45 * size)), direction.scale(0.95 * size), Painter.side(direction).xRot(age * 0.9F), 0.15F * size, 0xFFFFFF, 0xBDF0F2);
            }
            case UPDRAFT -> WindFx.updraft(p, spell, at, age);
            case ROC -> WindFx.roc(p, spell, at, age);
            case BLOOM -> PlantFx.bloom(p, at, size, age, spell.life());
            case DEVOURER -> PlantFx.devourer(p, spell, at, age);
            case METEOR -> {
                p.sprite(Tex.GLOW, at, size * 4.2F, 0, 0xFF5A10, 0.5F);
                trail(p, spell, at, size * 1.5F, 0xFF5A10, 0.7F);
                trail(p, spell, at, size * 0.8F, 0xFFD070, 0.9F);
                p.rock(at, size, age * 0.16F, age * 0.11F);
                p.disc(Tex.RING, at.add(direction.scale(size * 0.8)), direction, size * 1.9F, age * 0.1F, 0xFFB050, 0.6F);
            }
            case BLIZZARD -> {
                float alpha = Math.min(1, (spell.life() - age) / 12), grow = Fx.easeOut(age / 12);
                Vec3 up = new Vec3(0, 1, 0);
                Fx.drawSigil(p, Tex.SIGIL_ICE, school, at.add(0, 0.07, 0), up, size * grow, age * 0.7F, alpha);
                // ribbons of wind spiralling up
                for (int ribbon = 0; ribbon < 5; ribbon++) {
                    Vec3 last = null;
                    for (int i = 0; i <= 14; i++) {
                        double t = i / 14.0, a = age * 0.17 + ribbon * Math.PI * 0.4 + t * 2.6, r = size * (0.95 - 0.35 * t) * grow;
                        Vec3 now = at.add(Math.cos(a) * r, 0.2 + t * 3.8, Math.sin(a) * r);
                        if (last != null) {
                            float fade = (float) Math.sin(t * Math.PI) * 0.6F * alpha;
                            p.beam(last, now, 0.26F, 0.26F, ribbon % 2 == 0 ? 0x9FDCFF : 0xFFFFFF, fade, fade);
                        }
                        last = now;
                    }
                }
            }
            default -> GreaterSpellsDraw.draw(p, spell, at, age);
        }
    }

    private static void trail(Painter p, SpellEntity spell, Vec3 head, float width, int rgb, float alpha) {
        Vec3 last = head;
        int i = 0, n = spell.trail.size();
        for (Vec3 at : spell.trail) {
            if (i++ == 0) continue;     // current tick position, ahead of the interpolated one
            float a = 1 - (i - 1F) / n, b = 1 - (float) i / n;
            p.beam(last, at, width * a, width * b, rgb, alpha * a, alpha * b);
            last = at;
        }
    }
}
