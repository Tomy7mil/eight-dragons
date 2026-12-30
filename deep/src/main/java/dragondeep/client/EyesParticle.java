package dragondeep.client;

import dragondeep.client.fear.Sights;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.Vec3;

/** Two points that throw back a light. They are open, they blink, and when somebody looks at them they shut; those beside them have seen it and shut as well. */
public final class EyesParticle extends SingleQuadParticle {
    private static final int KINDS = 3, FRAMES = 4;
    private static SpriteSet sprites;

    /** Those that belong together. */
    public static final class Pack {
        /** ticks since the first of them has been looked at, or -1 */
        int caught = -1;
        int age;
        boolean many;

        public Pack(boolean many) {
            this.many = many;
        }
    }

    private final Pack pack;
    private final int kind, number, delay;
    private int stared, shut, blink;
    /** 0 is wide open, 3 is shut */
    private float lid = 3;

    public EyesParticle(ClientLevel level, Vec3 at, Pack pack, int number) {
        super(level, at.x, at.y, at.z, sprites.get(0, KINDS * FRAMES - 1));
        this.pack = pack;
        this.number = number;
        this.kind = this.random.nextInt(KINDS);
        this.delay = number * 9 + this.random.nextInt(14);
        this.lifetime = 420 + this.random.nextInt(120);
        this.gravity = 0;
        this.hasPhysics = false;
        this.setParticleSpeed(0, 0, 0);
        this.quadSize = 0.42F + this.random.nextFloat() * 0.17F;
        float warm = this.random.nextFloat();
        this.setColor(0.82F, 0.84F - 0.06F * warm, 0.72F - 0.2F * warm);
        this.blink = 60 + this.random.nextInt(90);
        this.alpha = 0;
        this.look();
    }

    static ParticleProvider<SimpleParticleType> factory(SpriteSet set) {
        sprites = set;
        return (_, level, x, y, z, _, _, _, _) -> new EyesParticle(level, new Vec3(x, y, z), new Pack(false), 0);
    }

    @Override
    public void tick() {
        super.tick();
        LocalPlayer you = Minecraft.getInstance().player;
        if (you == null) return;
        if (this.number == 0) this.pack.age++;
        Vec3 at = new Vec3(this.x, this.y, this.z);
        double far = at.distanceTo(you.getEyePosition());
        if (this.shut == 0 && this.lid < 1) {
            // the closer, the wider the look may miss them
            if (Sights.sees(at) > Math.cos(Math.toRadians(Math.max(7, 60 / Math.max(4, far) + 5)))) this.stared++;
            else if (this.stared > 0) this.stared--;
            // one has to have seen them; then they are gone
            if (this.stared > 5 || far < 9) {
                this.shut = 1;
                if (this.pack.caught < 0) {
                    this.pack.caught = this.age;
                    Sights.sound("eyes.shut", at, 0.7F);
                }
            } else if (this.pack.caught >= 0 && this.random.nextInt(12) == 0) this.shut = 1;
        }
        if (this.shut > 0) this.shut++;
        boolean open = this.age > this.delay && this.shut == 0 && this.age < this.lifetime - 14;
        if (--this.blink < -4) this.blink = 50 + this.random.nextInt(130);
        this.lid = Math.clamp(this.lid + (open && this.blink > 0 ? -0.45F : 1.1F), 0, 3);
        this.alpha = this.lid > 2.6F ? 0 : 0.92F;
        if (this.shut > 8) this.remove();
        this.look();
    }

    private void look() {
        this.setSprite(sprites.get(this.kind * FRAMES + Math.min(FRAMES - 1, (int) this.lid), KINDS * FRAMES - 1));
    }

    @Override
    public int getLightCoords(float partial) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }
}
