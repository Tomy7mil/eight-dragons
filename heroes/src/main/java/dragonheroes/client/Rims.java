package dragonheroes.client;

import com.google.common.reflect.TypeToken;
import dragonheroes.Config;
import dragonheroes.DragonHeroes;
import dragonheroes.Levels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

import java.util.HashSet;
import java.util.Set;

/** The coloured rim of monsters, which tells their level. Never through a wall: only of those that one sees. */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class Rims {
    private static final double FAR = 30;
    /** by number: the monsters in sight */
    private static Set<Integer> seen = Set.of();

    /** those that live from not being seen well: their level stands beside their hearts, and that is all */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> NO_RIM = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, dragonheroes.DragonHeroes.id("no_rim"));

    private Rims() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || Config.RIMS.get() == Config.Rim.NEVER) {
            seen = Set.of();
            return;
        }
        if (mc.isPaused() || mc.player.tickCount % 3 != 0) return;
        Set<Integer> now = new HashSet<>();
        Vec3 eye = mc.gameRenderer.mainCamera().position(), look = mc.player.getLookAngle();
        Mob aimed = null;
        double best = 0.985;
        // a mimic that plays the chest counts as unseen: its rim would give it away
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Mob mob) || Levels.of(mob) == 0 || mob.is(NO_RIM) || !mob.isAlive() || mob.isInvisibleTo(mc.player) || mob.distanceToSqr(mc.player) > FAR * FAR || !mc.player.hasLineOfSight(mob)) continue;
            if (Config.RIMS.get() == Config.Rim.ALWAYS) now.add(mob.getId());
            else {
                double straight = mob.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
                if (straight > best) {
                    best = straight;
                    aimed = mob;
                }
            }
        }
        if (aimed != null) now.add(aimed.getId());
        seen = now;
    }

    @SubscribeEvent
    public static void onState(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<EntityRenderer<Entity, EntityRenderState>>() {
        }, (entity, state) -> {
            // whoever glows for another reason goes on doing so
            if (state.outlineColor == 0 && !seen.isEmpty() && seen.contains(entity.getId())) state.outlineColor = ARGB.opaque(Levels.color(Levels.of(entity)));
        });
    }
}
