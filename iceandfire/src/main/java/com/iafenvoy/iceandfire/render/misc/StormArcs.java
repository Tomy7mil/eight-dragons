package com.iafenvoy.iceandfire.render.misc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lightning that is born, forks, and glows on for a moment after it has struck. Every arc is a ribbon of three layers of
 * light: a white thread, a blue cord around it and a violet halo.
 */
public final class StormArcs {
    private static final class Arc {
        private final Vec3[] at;
        private final float width, life, seed;
        private int age;

        private Arc(Vec3[] at, float width, float life, float seed) {
            this.at = at;
            this.width = width;
            this.life = life;
            this.seed = seed;
        }
    }

    private final List<Arc> arcs = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private int tick = Integer.MIN_VALUE;

    /** True once for every new tick; then the old arcs have become older. */
    public boolean advance(int now) {
        if (now == this.tick) return false;
        int steps = this.tick == Integer.MIN_VALUE ? 1 : Math.clamp(now - this.tick, 1, 10);
        this.tick = now;
        for (Iterator<Arc> i = this.arcs.iterator(); i.hasNext(); ) {
            Arc a = i.next();
            a.age += steps;
            if (a.age >= a.life) i.remove();
        }
        return true;
    }

    public boolean isEmpty() {
        return this.arcs.isEmpty();
    }

    /** A bolt from one place to another, with forks that end in the air. */
    public void strike(Vec3 from, Vec3 to, float width, float life, int forks) {
        if (this.arcs.size() > 60) return;
        double length = from.distanceTo(to);
        Vec3[] at = this.path(from, to, Math.clamp((int) (length / 1.1), 6, 26), length * 0.055);
        this.arcs.add(new Arc(at, width, life, this.random.nextFloat()));
        Vec3 way = to.subtract(from).normalize();
        for (int i = 0; i < forks; i++) {
            int root = 1 + this.random.nextInt(at.length - 2);
            double reach = length * (0.12 + this.random.nextDouble() * 0.2) * (1 - 0.5 * root / at.length);
            Vec3 off = way.add(this.random.nextGaussian() * 0.55, this.random.nextGaussian() * 0.55, this.random.nextGaussian() * 0.55).normalize().scale(reach);
            Vec3[] twig = this.path(at[root], at[root].add(off), Math.clamp((int) (reach / 0.9), 3, 10), reach * 0.1);
            this.arcs.add(new Arc(twig, width * 0.5F, life * 0.75F, this.random.nextFloat()));
        }
    }

    /** A small arc that jumps between two places on a ball around the middle. */
    public void around(Vec3 middle, double radius, float width, float life) {
        if (this.arcs.size() > 60) return;
        Vec3 a = this.away(), b = a.add(this.away().scale(1.1)).normalize();
        this.arcs.add(new Arc(this.path(middle.add(a.scale(radius)), middle.add(b.scale(radius)), 5, radius * 0.22), width, life, this.random.nextFloat()));
    }

    /** One that creeps over the ground away from where it has struck. */
    public void creep(Vec3 from, double reach, float width, float life) {
        if (this.arcs.size() > 60) return;
        double a = this.random.nextDouble() * Math.PI * 2;
        this.arcs.add(new Arc(this.path(from, from.add(Math.cos(a) * reach, 0.1, Math.sin(a) * reach), 7, reach * 0.12), width, life, this.random.nextFloat()));
    }

    private Vec3 away() {
        return new Vec3(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).normalize();
    }

    private Vec3[] path(Vec3 from, Vec3 to, int pieces, double loose) {
        Vec3[] at = new Vec3[pieces + 1];
        Vec3 bow = this.away().scale(loose * 1.2);
        for (int i = 0; i <= pieces; i++) {
            double t = (double) i / pieces, free = Math.sin(t * Math.PI);
            Vec3 p = from.lerp(to, t).add(bow.scale(free));
            at[i] = i == 0 || i == pieces ? p : p.add(this.away().scale(loose * (0.35 + 0.65 * free) * this.random.nextDouble()));
        }
        return at;
    }

    /** The stack stands at the origin of the world, moved by minus the place of the camera. */
    public void submit(PoseStack stack, SubmitNodeCollector collector, Vec3 eye, float partial) {
        if (this.arcs.isEmpty()) return;
        List<Arc> now = List.copyOf(this.arcs);
        int[] ages = now.stream().mapToInt(a -> a.age).toArray();
        collector.submitCustomGeometry(stack, RenderTypes.lightning(), (pose, buffer) -> {
            for (int i = 0; i < ages.length; i++) {
                Arc a = now.get(i);
                float t = (ages[i] + partial) / a.life;
                if (t >= 1) continue;
                // at once at its brightest, a flicker, and then the light that stays in the eye
                float flash = t < 0.35F ? 1 : 1 - (t - 0.35F) / 0.65F, flicker = 0.8F + 0.2F * (float) Math.sin((t * 23 + a.seed) * 6.28);
                float light = flash * flicker, thin = 0.4F + 0.6F * flash;
                layer(pose, buffer, a.at, eye, a.width * 11 * thin, 0.34F, 0.16F, 1, 0.24F * light);
                layer(pose, buffer, a.at, eye, a.width * 4 * thin, 0.40F, 0.50F, 1, 0.55F * light);
                layer(pose, buffer, a.at, eye, a.width * 1.3F * thin, 0.95F, 0.97F, 1, light * flash);
            }
        });
    }

    private static void layer(PoseStack.Pose pose, VertexConsumer buffer, Vec3[] at, Vec3 eye, float width, float r, float g, float b, float a) {
        Shine.ribbon(pose, buffer, at, eye, width, width * 0.55F, r, g, b, a, a);
    }
}
