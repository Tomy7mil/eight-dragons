package dragonrealms.date.client;

import dragonmotion.anim.Ease;
import dragonmotion.anim.Pose;
import dragonmotion.client.Bodies;
import dragonrealms.date.DateNet;
import dragonrealms.people.Act;
import dragonrealms.people.client.Playing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** What the bodies of players do in an evening, as the server says it. */
final class Postures {
    private static final class Posture {
        Act act = Act.IDLE, before = Act.IDLE;
        int since, until, was;
        float lift, yaw = Float.NaN;
        ItemStack hold = ItemStack.EMPTY;
        boolean ends;
    }

    private static final Map<Integer, Posture> ALL = new HashMap<>();
    private static final Pose STANDS = new Pose();

    private Postures() {
    }

    static void start() {
        Bodies.play = Postures::pose;
        dragonmotion.client.FirstPerson.away = DateClient::watches;
    }

    static void clear() {
        ALL.clear();
    }

    private static int now() {
        return Minecraft.getInstance().level == null ? 0 : (int) Minecraft.getInstance().level.getGameTime();
    }

    static void take(DateNet.Posed p) {
        Act act = Act.of(p.act());
        Posture old = ALL.get(p.who());
        if (p.ticks() <= 0) {
            if (old != null && !old.ends) {
                old.ends = true;
                old.until = now() + 7;
            }
            return;
        }
        Posture one = old == null ? new Posture() : old;
        if (old == null || one.act != act || one.ends) {
            one.before = one.ends ? Act.IDLE : one.act;
            one.was = one.since;
            one.act = act;
            one.since = now();
        }
        one.ends = false;
        one.until = now() + p.ticks();
        one.lift = p.lift();
        one.yaw = p.yaw();
        one.hold = p.hold();
        ALL.put(p.who(), one);
    }

    @Nullable
    private static Posture of(Entity who) {
        return ALL.get(who.getId());
    }

    static boolean on(Entity who) {
        return ALL.containsKey(who.getId());
    }

    static void tick() {
        int now = now();
        ALL.entrySet().removeIf(e -> {
            Posture p = e.getValue();
            if (now <= p.until) return false;
            if (p.ends) return true;
            // what has not been said again fades
            p.ends = true;
            p.until = now + 7;
            return false;
        });
        for (var e : ALL.entrySet()) if (!Float.isNaN(e.getValue().yaw) && Minecraft.getInstance().level.getEntity(e.getKey()) instanceof LivingEntity who) who.yBodyRot = who.yBodyRotO = e.getValue().yaw;
    }

    private static void pose(Avatar who, Pose pose, float age) {
        Posture p = of(who);
        if (p == null) return;
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), now = now() + partial, time = now - p.since;
        float in = Ease.smooth(0, 8, time), out = p.ends ? Ease.smooth(0, 7, p.until - now) : 1;
        int number = who.getUUID().hashCode() & 0xFFFFFF;
        float scale = who.getScale();
        // who is led by something that nobody sees stands on both feet all the same
        boolean led = who.getVehicle() instanceof net.minecraft.world.entity.Display && !p.act.seated() && p.act != Act.IDLE;
        if (led) pose.blend(STANDS.set(pose).root(0, 0.4F, 0).lean(0, 0, 0).foot(0, 0.9F, 0, 0.9F, 9).foot(1, 0.9F, 0, -0.7F, 7), (p.before == Act.IDLE ? in : 1) * out);
        if (p.before != Act.IDLE && in < 1) Playing.pose(pose, p.before, now - p.was, out, age, number, scale, p.hold);
        Playing.pose(pose, p.act, time, (p.before != Act.IDLE && in < 1 ? in : p.before == Act.IDLE ? in : 1) * out, age, number, scale, p.hold);
        if (p.lift != 0) pose.add(Pose.RY, -p.lift * 16 / 0.9375F / scale * out * (p.before == Act.IDLE ? in : 1));
    }

    /** What is seen in the hands meanwhile: a mug instead of a sword. */
    static void modifiers(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                Posture p = of(avatar);
                // what is in the other hand stays there; in the one that is held there is nothing anyway
                if (p == null || p.act == Act.LEFT_HAND || p.act == Act.HOLD_HANDS) return;
                state.leftHandItemState.clear();
                state.leftHandItemStack = ItemStack.EMPTY;
                state.rightHandItemState.clear();
                state.rightHandItemStack = p.hold;
                if (!p.hold.isEmpty() && !p.act.both()) Minecraft.getInstance().getItemModelResolver().updateForLiving(state.rightHandItemState, p.hold, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, avatar);
            }
        });
    }
}
