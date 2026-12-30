package com.iafenvoy.iceandfire.particle.breath;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** One piece of what the dragons of fire, ice and lightning breathe: a tongue of flame, a flake, a fern of frost... */
public final class BreathMote extends SingleQuadParticle {
    /** Pictures in particles/breath.json, by their place there: tools/dragon_art/breath_art.py writes them in this order. */
    public enum Look {
        FLAME(0, 8), SMOKE(8, 3), EMBER(11, 1), GLOW(12, 1), MIST(13, 3), FLAKE(16, 3), NEEDLE(19, 1), RIME(20, 6), CRYSTAL(26, 3), SPARK(29, 4);

        final int first, count;

        Look(int first, int count) {
            this.first = first;
            this.count = count;
        }
    }

    private static final int PICTURES = 33;
    @Nullable
    private static SpriteSet sprites;
    private final Look look;
    private final float from, to, spin, strength;
    private final boolean flies;
    private final float calm;
    private float drift;
    @Nullable
    private Quaternionf lies;

    private BreathMote(ClientLevel level, Look look, Vec3 at, Vec3 way, float from, float to, int life, float strength) {
        super(level, at.x, at.y, at.z, picture(look.first));
        this.look = look;
        this.setParticleSpeed(way.x, way.y, way.z);
        this.flies = way.lengthSqr() > 0.004;
        this.from = from;
        this.to = to;
        this.lifetime = Math.max(life, 2);
        this.strength = this.alpha = strength;
        this.quadSize = from;
        this.hasPhysics = false;
        this.gravity = 0;
        this.spin = (this.random.nextFloat() - 0.5F) * switch (look) {
            case FLAKE -> 0.7F;
            case SPARK -> 1.5F;
            case NEEDLE, RIME, CRYSTAL, GLOW -> 0;
            default -> 0.16F;
        };
        this.roll = this.oRoll = look == Look.RIME || look == Look.CRYSTAL || this.points() ? 0 : this.random.nextFloat() * Mth.TWO_PI;
        // what flies fast flies straight
        this.calm = 1 / (1 + 7 * (float) way.length());
        this.drift = (this.random.nextFloat() - 0.5F) * 0.25F * this.calm;
        this.setSprite(picture(look.first + (look == Look.FLAME || look == Look.RIME ? 0 : this.random.nextInt(look.count))));
        // a flame is only turned over: its head has to stay in front
        if (this.random.nextBoolean() && look != Look.NEEDLE) this.uvFlip = look == Look.FLAME ? UvFlip.VERTICAL : UvFlip.HORIZONTAL;
    }

    private static net.minecraft.client.renderer.texture.TextureAtlasSprite picture(int index) {
        return sprites.get(index, PICTURES - 1);
    }

    public static ParticleProvider<SimpleParticleType> factory(SpriteSet set) {
        sprites = set;
        return (type, level, x, y, z, vx, vy, vz, random) -> new BreathMote(level, Look.FLAME, new Vec3(x, y, z), new Vec3(vx, vy, vz), 0.2F, 0.4F, 14, 0.9F);
    }

    /** Adds one to the world that is on the screen. Sizes are half the width in blocks, at the beginning and at the end. */
    static BreathMote add(Look look, Vec3 at, Vec3 way, float from, float to, int life, float strength) {
        Minecraft client = Minecraft.getInstance();
        BreathMote mote = new BreathMote(client.level, look, at, way, from, to, life, strength);
        client.particleEngine.add(mote);
        return mote;
    }

    public BreathMote tint(float r, float g, float b) {
        this.setColor(r, g, b);
        return this;
    }

    /** How fast it falls (or rises, below zero), and how much of its speed it keeps every tick. */
    public BreathMote air(float gravity, float friction) {
        this.gravity = gravity;
        this.friction = friction;
        return this;
    }

    public BreathMote solid() {
        this.hasPhysics = true;
        this.setSize(0.1F, 0.1F);
        return this;
    }

    /** Lies on a surface that looks to that side. */
    public BreathMote on(Vec3 normal) {
        this.lies = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), normal.toVector3f()).rotateZ(this.random.nextFloat() * Mth.TWO_PI);
        return this;
    }

    /** Splinters and tongues of flame look to where they fly, those that hang in the air to any side. */
    private boolean points() {
        return this.look == Look.NEEDLE || this.look == Look.FLAME && this.flies;
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll += this.spin;
        if (this.look == Look.FLAME || this.look == Look.MIST || this.look == Look.SMOKE) {
            // the way bends, as if the air were full of whirls
            double x = this.xd * Math.cos(this.drift) - this.zd * Math.sin(this.drift);
            this.zd = this.xd * Math.sin(this.drift) + this.zd * Math.cos(this.drift);
            this.xd = x;
            this.drift += (this.random.nextFloat() - 0.5F) * 0.06F * this.calm;
        }
        super.tick();
        float t = this.age / (float) this.lifetime;
        switch (this.look) {
            case FLAME -> {
                this.setSprite(picture(Math.min((int) (t * 8.2F), 7)));
                this.alpha = this.strength * Math.clamp((1 - t) * 4, 0, 1);
                this.yd += 0.004 * t * (1 + this.quadSize);
                this.ground(0.05);
            }
            case MIST -> {
                this.alpha = this.strength * Math.min(this.age / 2F, 1) * (1 - t * t);
                this.ground(0.03);
            }
            case SMOKE -> this.alpha = this.strength * Math.min(this.age / 4F, 1) * (1 - t);
            case EMBER -> this.alpha = t < 0.6F ? 1 : this.random.nextFloat() < (1 - t) * 2 ? 1 : 0.15F;
            case GLOW -> this.alpha = this.strength * (1 - t);
            case FLAKE -> this.alpha = Math.clamp((1 - t) * 4, 0, 1) * (this.random.nextInt(5) == 0 ? 1 : 0.85F);
            case NEEDLE -> this.alpha = Math.clamp((1 - t) * 5, 0, 1);
            case SPARK -> {
                this.setSprite(picture(this.look.first + this.random.nextInt(4)));
                this.alpha = this.random.nextFloat() < 0.25F ? 0.2F : 1 - t * 0.6F;
            }
            case RIME -> {
                this.setSprite(picture(this.look.first + Math.min(this.age / 2, 5)));
                this.alpha = this.strength * Math.clamp((1 - t) * 3, 0, 1);
            }
            case CRYSTAL -> this.alpha = Math.clamp((1 - t) * 4, 0, 1);
        }
    }

    /** What is as big as this rolls along over the ground instead of sinking into it, and ends in a wall. */
    private void ground(double lift) {
        if (this.age % 2 != 0 || this.age < 2) return;
        if (this.level.getBlockState(BlockPos.containing(this.x, this.y, this.z)).isSolidRender()) this.remove();
        else {
            float half = this.quadSize() * 0.75F;
            for (float down = Math.min(half, 0.9F); down <= half + 0.89F; down += 0.9F)
                if (this.level.getBlockState(BlockPos.containing(this.x, this.y - Math.min(down, half), this.z)).isSolidRender()) {
                    this.yd = Math.max(this.yd, lift + half * 0.09);
                    return;
                }
        }
    }

    private float quadSize() {
        float t = Math.clamp(this.age / (float) this.lifetime, 0, 1);
        return this.from + (this.to - this.from) * (1 - (1 - t) * (1 - t));
    }

    /** Smaller right in front of the eyes, so that a breath never covers the whole screen. */
    @Override
    public float getQuadSize(float partial) {
        float t = Math.clamp((this.age + partial) / this.lifetime, 0, 1);
        float size;
        if (this.look == Look.CRYSTAL || this.look == Look.RIME) {
            float g = Math.min((this.age + partial) / (this.look == Look.RIME ? 9 : 5), 1);
            size = this.to * (1 - (1 - g) * (1 - g)) * (this.look == Look.CRYSTAL ? 1 - Math.max(0, t - 0.85F) * 3 : 1);
        } else size = this.from + (this.to - this.from) * (1 - (1 - t) * (1 - t));
        if (this.lies != null) return size;
        double far = Minecraft.getInstance().gameRenderer.mainCamera().position().distanceTo(new Vec3(this.x, this.y, this.z));
        return size * (float) Math.clamp((far - 0.4) / (1.6 + size * 2.2), 0.06, 1);
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partial) {
        if (this.lies != null) {
            this.extractRotatedQuad(state, camera, this.lies, partial);
            return;
        }
        if (this.look == Look.CRYSTAL) {
            // stands on its lower edge
            Quaternionf upright = new Quaternionf();
            FacingCameraMode.LOOKAT_Y.setRotation(upright, camera, partial);
            Vec3 eye = camera.position();
            this.extractRotatedQuad(state, upright.normalize(), (float) (this.x - eye.x), (float) (this.y - eye.y) + this.getQuadSize(partial) * 0.96F, (float) (this.z - eye.z), partial);
            return;
        }
        if (this.points()) {
            Quaternionf rotation = new Quaternionf(camera.rotation());
            Vector3f way = new Vector3f((float) this.xd, (float) this.yd, (float) this.zd);
            new Quaternionf(rotation).conjugate().transform(way);
            rotation.rotateZ((float) Math.atan2(way.y, way.x) + Mth.lerp(partial, this.oRoll, this.roll));
            this.extractRotatedQuad(state, camera, rotation, partial);
            return;
        }
        super.extract(state, camera, partial);
    }

    @Override
    protected int getLightCoords(float partial) {
        return switch (this.look) {
            case FLAME, EMBER, GLOW, SPARK -> 0xF000F0;
            // ice catches every light, and has some of its own
            case MIST, FLAKE, NEEDLE, RIME, CRYSTAL -> {
                int light = super.getLightCoords(partial);
                yield Math.max(light & 0xFFFF, this.look == Look.CRYSTAL || this.look == Look.RIME ? 144 : 224) | light & 0xFF0000;
            }
            default -> super.getLightCoords(partial);
        };
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
