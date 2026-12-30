package dragonmotion.client;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** The hearts of every creature above its head, dragons included, in the colour of their element. Bosses have a bar of their own. */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Hearts {
    /** creatures whose health is already on the screen */
    private static final TagKey<EntityType<?>> OWN_BAR = TagKey.create(Registries.ENTITY_TYPE, DragonMotion.id("own_health_bar"));
    /** peaceful people, of whom there are many: only when they are hurt or looked at */
    private static final TagKey<EntityType<?>> QUIET = TagKey.create(Registries.ENTITY_TYPE, DragonMotion.id("quiet_hearts"));
    private static final Identifier SHEET = DragonMotion.id("textures/gui/hearts.png");
    private static final int LIGHT = 0xF000F0, CELL = 10, WIDTH = 64, HEIGHT = 128, IN_ROW = 10;
    /** columns of the sheet */
    private static final int EMPTY = 0, FULL = 1, HALF = 2, LOST = 3, HALF_LOST = 4;
    /** ticks that hearts stay after a blow, and that the lost ones take to go */
    private static final int REMEMBER = 120, LOSING = 14;

    private static final Map<Integer, Shown> SHOWN = new HashMap<>();
    /** something short to tell in front of the hearts, such as a level, for whoever knows it; or null */
    public static java.util.function.Function<Mob, @Nullable Component> before = _ -> null;

    /** peaceful people: nobody wants to know how many blows a neighbour can take, as long as they are well */
    public static java.util.function.Predicate<Mob> neighbour = _ -> false;

    private static final class Shown {
        float alpha, alphaBefore, health = -1, before, top, topBefore;
        int sinceHurt = REMEMBER;
        boolean seen;
    }

    private Hearts() {
    }

    // ---- who shows them

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || Settings.HEARTS.get() == Settings.When.NEVER) {
            SHOWN.clear();
            return;
        }
        if (mc.isPaused()) return;
        SHOWN.values().forEach(s -> s.seen = false);
        Mob aimed = aimed(mc);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Mob mob) || !has(mc, mob)) continue;
            double distance = mc.player.distanceTo(mob) - mob.getBbWidth() / 2;
            if (distance > far(mob)) continue;
            Shown shown = SHOWN.computeIfAbsent(mob.getId(), _ -> new Shown());
            shown.seen = true;
            float health = mob.getHealth(), top = top(mob);
            if (shown.health < 0) {
                shown.health = health;
                shown.top = top;
            }
            shown.topBefore = shown.top;
            shown.top = Mth.lerp(0.2F, shown.top, top);
            if (health < shown.health - 0.01F) {
                // blows in a row lose their hearts together
                if (shown.sinceHurt >= LOSING) shown.before = shown.health;
                shown.sinceHurt = 0;
            } else if (shown.sinceHurt < REMEMBER) shown.sinceHurt++;
            shown.health = health;
            boolean wanted = mob == aimed && !neighbour.test(mob) || shown.sinceHurt < REMEMBER || health < mob.getMaxHealth() - 0.5F || Settings.HEARTS.get() == Settings.When.ALWAYS && !neighbour.test(mob) && !mob.getType().builtInRegistryHolder().is(QUIET) && distance < far(mob) * 0.7;
            shown.alphaBefore = shown.alpha;
            shown.alpha = Mth.approach(shown.alpha, wanted ? 1 : 0, 0.2F);
        }
        SHOWN.values().removeIf(s -> !s.seen);
    }

    private static boolean has(Minecraft mc, Mob mob) {
        return mob.isAlive() && !mob.getType().builtInRegistryHolder().is(OWN_BAR) && !mob.isInvisibleTo(mc.player) && mob != mc.player.getVehicle() && !(mob instanceof DragonBaseEntity dragon && dragon.isModelDead());
    }

    /** Big ones are seen from further away. */
    private static double far(Mob mob) {
        return Math.min(96, 24 + bulk(mob) * 8);
    }

    /** The box of a dragon is only its trunk. */
    private static float bulk(Mob mob) {
        return mob instanceof DragonBaseEntity dragon ? Math.max(mob.getBbWidth(), dragon.getRenderSize() * 0.26F) : mob.getBbWidth();
    }

    /** Above the head: a grown dragon that stands carries it much higher than its trunk. */
    private static float top(Mob mob) {
        if (!(mob instanceof DragonBaseEntity dragon)) return mob.getBbHeight();
        boolean stands = !dragon.isFlying() && !dragon.isHovering() && !dragon.isSleeping();
        return mob.getBbHeight() * (stands ? Mth.clampedMap(dragon.getRenderSize(), 8, 16, 1.3F, 2.4F) : 1.15F);
    }

    /** What the player looks at, much further than the hand reaches. */
    @Nullable
    private static Mob aimed(Minecraft mc) {
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        HitResult wall = mc.player.pick(64, 1, false);
        double closest = wall.getType() == HitResult.Type.MISS ? 64 : wall.getLocation().distanceTo(eye);
        Mob best = null;
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof Mob mob && has(mc, mob)) {
                var hit = mob.getBoundingBox().inflate(0.2).clip(eye, eye.add(look.scale(closest)));
                if (hit.isEmpty()) continue;
                closest = hit.get().distanceTo(eye);
                best = mob;
            }
        return best;
    }

    // ---- how they look

    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || SHOWN.isEmpty() || mc.gui.hud.isHidden() || FirstPerson.away.getAsBoolean()) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        var deltas = mc.getDeltaTracker();
        PoseStack pose = event.getPoseStack();
        SHOWN.forEach((id, shown) -> {
            if (!(mc.level.getEntity(id) instanceof Mob mob)) return;
            float partial = deltas.getGameTimeDeltaPartialTick(!mc.level.tickRateManager().isEntityFrozen(mob)), alpha = Mth.lerp(partial, shown.alphaBefore, shown.alpha);
            if (alpha < 0.05F) return;
            boolean named = mob.shouldShowName() || mob.hasCustomName() && mob == mc.crosshairPickEntity;
            Vec3 at = mob.getPosition(partial).add(0, Mth.lerp(partial, shown.topBefore, shown.top), 0).subtract(camera.pos);
            // in front of the horns and wings of a dragon, not among them
            if (mob instanceof DragonBaseEntity dragon) at = at.scale(1 - Math.min(0.6, dragon.getRenderSize() * 0.55 / at.length()));
            // they shrink with the distance, but slower than the rest of the world
            float size = Math.clamp(0.55F + 0.45F * bulk(mob), 0.8F, 5) * (float) Math.sqrt(Math.max(1, at.length() / 8)) * Settings.of(Settings.HEART_SIZE);
            // at arm's length they would cover the whole screen
            size *= Math.clamp((float) at.length() / (3.5F + bulk(mob)), 0.3F, 1);
            at = at.add(0, 0.12 + 0.1 * size + (named ? 0.3 : 0), 0);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.rotate(camera.orientation);
            pose.scale(0.022F * size, -0.022F * size, 0.022F * size);
            draw(mc, pose, event.getSubmitNodeCollector(), mob, shown, shown.sinceHurt + partial, alpha);
            pose.popPose();
        });
    }

    private static void draw(Minecraft mc, PoseStack pose, SubmitNodeCollector collector, Mob mob, Shown shown, float sinceHurt, float alpha) {
        // up to forty points each heart is two of them; beyond that, a tenth of the whole and the number below
        boolean many = mob.getMaxHealth() > 40;
        float unit = many ? mob.getMaxHealth() / IN_ROW / 2 : 1;
        int hearts = many ? IN_ROW : Math.max(1, Mth.ceil(mob.getMaxHealth() / 2)), rows = Mth.positiveCeilDiv(hearts, IN_ROW);
        int halves = Mth.ceil(shown.health / unit - 0.01F), halvesBefore = sinceHurt < LOSING ? Mth.ceil(shown.before / unit - 0.01F) : 0;
        DragonElement element = DragonElement.of(mob);
        int kind = element == null ? 0 : 1 + element.ordinal(), color = Math.round(alpha * 255) << 24 | 0xFFFFFF;
        float fade = Math.clamp(1 - sinceHurt / LOSING, 0F, 1F);
        collector.submitCustomGeometry(pose, RenderTypes.text(SHEET), (p, buffer) -> {
            for (int i = 0; i < hearts; i++) {
                int row = i / IN_ROW, inThis = Math.min(IN_ROW, hearts - row * IN_ROW);
                float x = (i % IN_ROW - inThis / 2F) * 9, y = -CELL * (row + 1) + 1;
                // a wave runs through them with every blow
                y -= Mth.sin(sinceHurt * 0.9F - i % IN_ROW * 0.8F) * 2.2F * fade;
                quad(p, buffer, x, y, EMPTY, kind, color, 0);
                if (halves > i * 2) quad(p, buffer, x, y, halves == i * 2 + 1 ? HALF : FULL, kind, color, 0.02F);
                if (halvesBefore > Math.max(halves, i * 2) && halves < i * 2 + 2 && fade > 0)
                    quad(p, buffer, x, y, halves == i * 2 + 1 ? HALF_LOST : LOST, kind, Math.round(alpha * fade * 255) << 24 | 0xFFFFFF, 0.04F);
            }
        });
        Component told = before.apply(mob);
        if (told != null) {
            pose.pushPose();
            pose.translate(-Math.min(hearts, IN_ROW) * 4.5F - mc.font.width(told) - 4, -CELL * rows + 2, 0);
            collector.submitText(pose, 0, 0, told.getVisualOrderText(), true, Font.DisplayMode.NORMAL, LIGHT, color, 0, 0);
            pose.popPose();
        }
        if (!many) return;
        var text = Component.literal(Mth.ceil(shown.health) + " / " + Mth.ceil(mob.getMaxHealth())).getVisualOrderText();
        pose.pushPose();
        pose.translate(0, -CELL * rows - 8, 0);
        collector.submitText(pose, -mc.font.width(text) / 2F, 0, text, true, Font.DisplayMode.NORMAL, LIGHT, color, 0, 0);
        pose.popPose();
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, int column, int row, int color, float z) {
        float u = column * CELL / (float) WIDTH, v = row * CELL / (float) HEIGHT, u1 = u + CELL / (float) WIDTH, v1 = v + CELL / (float) HEIGHT;
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setLight(LIGHT);
        buffer.addVertex(pose, x, y + CELL, z).setColor(color).setUv(u, v1).setLight(LIGHT);
        buffer.addVertex(pose, x + CELL, y + CELL, z).setColor(color).setUv(u1, v1).setLight(LIGHT);
        buffer.addVertex(pose, x + CELL, y, z).setColor(color).setUv(u1, v).setLight(LIGHT);
    }
}
