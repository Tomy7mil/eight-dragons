package dragondeep.client.fear;

import dragondeep.DragonDeep;
import dragondeep.mob.Hondura;
import dragondeep.mob.StillOne;
import dragondeep.noise.Airs;
import dragondeep.noise.Noise;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** How somebody who walks through the Echo must feel, as far as a client can know it: from 0, safe, to 1. */
final class Senses {
    /** what the server has told: how loud one is (0 to 100, -1 elsewhere) and what the air is like */
    static int loud = -1;
    static Airs.Kind air = Airs.Kind.OPEN;
    static BlockPos door = BlockPos.ZERO;

    float tension;
    /** 0 to 1 */
    float noise, dark, alone, weak;
    /** how far away the closest hostile one is, and the mother of the wardens */
    double foe, hondura;
    boolean fight, moves, here;
    /** the one that stands at the border of the fog: how far away, and whether one looks at it now */
    double figure;
    Vec3 figureAt = Vec3.ZERO;
    boolean stares;
    String land = "gardens";
    /** ticks: without a step, since the last blow, since the last fright, since one came */
    int stands, sinceHurt = 9999, sinceFright, since;
    private Vec3 last = Vec3.ZERO;
    private float health;

    void forget() {
        this.tension = 0;
        this.noise = this.dark = this.alone = this.weak = 0;
        this.foe = this.hondura = this.figure = 999;
        this.fight = this.moves = this.here = this.stares = false;
        this.stands = this.sinceFright = this.since = 0;
        this.sinceHurt = 9999;
        this.health = 0;
    }

    /** near a door that stands open, in the ancient city above */
    boolean threshold() {
        return !this.here && air == Airs.Kind.DOOR;
    }

    void tick(Minecraft mc, LocalPlayer player, ClientLevel level) {
        boolean echo = DragonDeep.here(level);
        if (echo != this.here) {
            this.here = echo;
            this.since = 0;
            this.tension = 0;
        }
        this.since++;
        this.sinceFright++;
        this.sinceHurt++;
        if (player.getHealth() < this.health - 0.4F) this.sinceHurt = 0;
        this.health = player.getHealth();
        Vec3 at = player.position();
        this.moves = at.subtract(this.last).horizontalDistanceSqr() > 0.0009;
        this.stands = this.moves ? 0 : this.stands + 1;
        this.last = at;
        this.noise = Math.max(0, loud) / Noise.FULL;
        if (player.tickCount % 10 == 0) this.look(mc, player, level);
        this.fight = this.sinceHurt < 200 || this.weak > 0.7F && this.foe < 32;
        float to = !this.here ? this.threshold() ? 0.3F : 0 : air == Airs.Kind.CALM ? 0 : Math.clamp(0.1F + 0.36F * this.noise + 0.17F * this.dark + 0.12F * this.alone + 0.2F * (float) Math.clamp((40 - this.foe) / 28, 0, 1) + 0.18F * this.weak + (this.figure < 60 ? 0.13F : 0)
                + 0.16F * Math.min(1, this.sinceFright / 7200F) + 0.09F * (float) Math.sin(this.since / 760F), 0, 1);
        // it comes within half a minute and goes within more than one; under the bell one breathes again at once
        float step = to > this.tension ? 0.0019F : air == Airs.Kind.CALM ? 0.012F : 0.0008F;
        this.tension += Math.clamp(to - this.tension, -step, step);
    }

    private static int shines(ItemStack stack) {
        return stack.isEmpty() ? 0 : Block.byItem(stack.getItem()).defaultBlockState().getLightEmission();
    }

    private void look(Minecraft mc, LocalPlayer player, ClientLevel level) {
        BlockPos eyes = BlockPos.containing(player.getEyePosition());
        int light = Math.max(level.getBrightness(LightLayer.BLOCK, eyes), Math.max(shines(player.getMainHandItem()), shines(player.getOffhandItem())) - 2);
        this.dark = 1 - Math.clamp(light / 12F, 0, 1);
        this.weak = 1 - Math.clamp(player.getHealth() / Math.max(1, player.getMaxHealth()) * 1.25F, 0, 1);
        double friend = 999;
        for (Player other : level.players()) if (other != player && !other.isSpectator()) friend = Math.min(friend, other.distanceTo(player));
        boolean company = false;
        this.foe = this.hondura = this.figure = 999;
        this.stares = false;
        for (Entity e : level.entitiesForRendering()) {
            if (e == player || !(e instanceof LivingEntity living) || living.isDeadOrDying()) continue;
            double d = e.distanceTo(player);
            if (e instanceof Hondura) this.hondura = Math.min(this.hondura, d);
            else if (e instanceof StillOne one && !one.isAggressive() && one.walkAnimation.speed() < 0.05F) {
                // as long as it only stands there it is nothing but a thought, and while one looks at it nothing else dares to make a sound
                if (d < this.figure) this.figureAt = one.position();
                this.figure = Math.min(this.figure, d);
                this.stares |= sees(one.getEyePosition()) > 0.94 && player.hasLineOfSight(one);
            }
            else if (e instanceof Enemy) this.foe = Math.min(this.foe, d);
            else if (d < 12 && e instanceof OwnableEntity pet && pet.getOwner() == player) company = true;
            // whoever has made up their mind to strike counts more than one that wanders about
            if (d < 20 && e instanceof Mob mob && e instanceof Enemy && mob.isAggressive()) this.sinceHurt = Math.min(this.sinceHurt, 140);
        }
        int all = mc.getConnection() == null ? 1 : mc.getConnection().getOnlinePlayers().size();
        this.alone = (friend < 999 ? (float) Math.clamp((friend - 8) / 32, 0, 1) : all > 1 ? 1 : 0.7F) * (company ? 0.6F : 1);
        if (!this.here) return;
        ResourceKey<?> biome = level.getBiome(player.blockPosition()).unwrapKey().orElse(null);
        if (biome != null && biome.identifier().getNamespace().equals(DragonDeep.ID)) this.land = Beds.land(biome.identifier().getPath());
    }

    /** Whether one looks at a place, more or less: 1 is right in the middle. */
    static double sees(Vec3 at) {
        var camera = Minecraft.getInstance().gameRenderer.mainCamera();
        Vec3 to = at.subtract(camera.position());
        double d = to.length();
        return d < 0.1 ? 0 : to.scale(1 / d).dot(new Vec3(camera.forwardVector()));
    }

    static @Nullable LocalPlayer player() {
        return Minecraft.getInstance().player;
    }
}
