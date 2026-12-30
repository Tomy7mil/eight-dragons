package dragonmotion.client;

import dragonmotion.DragonMotion;
import dragonmotion.Settings;
import dragonmotion.anim.Ease;
import dragonmotion.anim.WeaponKind;
import dragonmotion.combat.Dual;
import dragonmotion.combat.Kinds;
import dragonmotion.combat.Net;
import dragonmotion.mixin.ClickAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Turns clicks into strikes: the next one of the chain, and with two weapons the hands take turns, whatever the rhythm of the clicks. One that comes before
 * the arms are ready waits for its turn instead of becoming a weak blow of the main hand.
 */
@EventBusSubscriber(modid = DragonMotion.ID, value = Dist.CLIENT)
public final class Combat {
    private static long lastClick = -10;
    /** Two weapons: whether the other hand is next, and what is in the hands. */
    private static boolean offNext;
    private static final Item[] HELD = new Item[2];
    /** A click that waits, in ticks, and whether it is its turn now. */
    private static int waiting;
    private static boolean itsTurn;
    /** Ticks until the second blow of a strike with both hands, and since the first one. */
    private static int second, since;
    private static Entity struck;
    private static boolean missed;

    private Combat() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!event.isAttack() || player == null || mc.level == null || mc.hitResult == null || player.isUsingItem()) return;
        // the game asks again every tick while a block is being broken
        long tick = player.tickCount;
        boolean block = mc.hitResult.getType() == HitResult.Type.BLOCK, held = !itsTurn && tick - lastClick <= 1 && tick >= lastClick && block;
        lastClick = tick;
        if (held) return;
        WeaponKind kind = Kinds.of(player.getMainHandItem());
        boolean dual = Kinds.dual(player);
        if (dual && (!block || itsTurn)) {
            two(event, mc, player, block);
            return;
        }
        waiting = 0;
        // tools and bare hands work on blocks, weapons strike at them
        if (block && (!kind.weapon() || kind == WeaponKind.TOOL || kind == WeaponKind.AXE)) return;
        Motion motion = Motion.of(player);
        if (motion.busy()) return;
        int step = motion.nextStep(), at = block ? Motion.BLOCK : mc.hitResult.getType() == HitResult.Type.ENTITY ? Motion.SOMEBODY : Motion.NOTHING;
        float delay = player.getCurrentItemAttackStrengthDelay();
        if (Settings.COMBAT.get()) motion.strike(step, false, false, delay, at);
        else motion.count(step);
        ClientPacketDistributor.sendToServer(new Net.Strike(0, step, false, false, delay, at));
    }

    /** A strike with two weapons. The one of the main hand goes the way of the game, the other one its own. */
    private static void two(InputEvent.InteractionKeyMappingTriggered event, Minecraft mc, LocalPlayer player, boolean block) {
        if (!ready(player)) {
            waiting = 1;
            stop(event);
            return;
        }
        waiting = 0;
        Motion motion = Motion.of(player);
        int step = WeaponKind.turn(motion.nextStep(), offNext);
        boolean both = WeaponKind.both(step), off = offNext;
        Entity target = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity() : null;
        int at = target == null ? Motion.NOTHING : Motion.SOMEBODY;
        Dual.rhythm(player, off, both);
        float delay = player.getCurrentItemAttackStrengthDelay();
        ClientPacketDistributor.sendToServer(new Net.Strike(0, step, off, true, delay, at));
        if (off) {
            stop(event);
            other(player, target);
        } else if (block) {      // who waited for a creature that is gone does not dig into the wall behind it
            stop(event);
            player.resetAttackStrengthTicker();
        }
        if (Settings.COMBAT.get()) motion.strike(step, off, true, delay, at);
        else {
            if (off) player.swing(InteractionHand.OFF_HAND, player.getOffhandItem().getAttackAnimation(), false);
            motion.count(step);
        }
        offNext = !off && !both;
        second = both ? 3 : 0;
        since = 0;
        struck = target;
        missed = !off && target == null;
    }

    private static void stop(InputEvent.InteractionKeyMappingTriggered event) {
        event.setCanceled(true);
        event.setSwingHand(false);
    }

    /** The arms are back from the last strike. */
    private static boolean ready(LocalPlayer player) {
        return second == 0 && player.getAttackStrengthScale(0.5F) >= 1;
    }

    /** Whether the next strike is one of the hand on the right of the view. */
    static boolean rightNext(LocalPlayer player) {
        return offNext == (player.getMainArm() == HumanoidArm.LEFT);
    }

    private static void other(LocalPlayer player, Entity target) {
        ClientPacketDistributor.sendToServer(new Net.OffAttack(target == null ? -1 : target.getId()));
        if (target != null) Dual.strike(player, target);
        player.resetAttackStrengthTicker();
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused()) return;
        Item main = player.getMainHandItem().getItem(), off = player.getOffhandItem().getItem();
        boolean dual = Kinds.dual(player);
        if (!dual || main != HELD[0] || off != HELD[1]) {
            HELD[0] = main;
            HELD[1] = off;
            offNext = false;
            waiting = second = 0;
            struck = null;
        }
        if (!dual) return;
        since++;
        boolean can = mc.gui.screen() == null && player.isAlive() && !player.isUsingItem() && !player.isHandsBusy() && !player.isSpectator();
        if (second > 0 && --second == 0 && can) {
            Entity target = mc.hitResult instanceof EntityHitResult hit ? hit.getEntity() : struck != null && struck.isAlive() && struck.distanceToSqr(player) < 25 ? struck : null;
            struck = null;
            int first = since;
            if (!Settings.COMBAT.get()) player.swing(InteractionHand.OFF_HAND, player.getOffhandItem().getAttackAnimation(), false);
            other(player, target);
            Dual.since(player, first);
        }
        ClickAccessor click = (ClickAccessor) mc;
        // the pause after a miss is the one of the arms here, and the next click must not be lost
        if (missed) click.dragonMotion$miss(0);
        missed = false;
        if (waiting == 0) return;
        if (!can || ++waiting > 40) waiting = 0;
        else if (mc.hitResult != null && ready(player)) {
            itsTurn = true;
            try {
                click.dragonMotion$attack();
            } finally {
                itsTurn = false;
                waiting = 0;
            }
        }
    }

    public static void receive(Net.Strike strike) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && Settings.COMBAT.get() && mc.level.getEntity(strike.entity()) instanceof Avatar avatar && avatar != mc.player)
            Motion.of(avatar).strike(strike.step(), strike.off(), strike.dual(), strike.delay(), strike.at());
    }

    /** Somebody strikes unseen from behind: other mods know when. */
    public static void silent(Avatar avatar) {
        if (Settings.COMBAT.get()) Motion.of(avatar).play(dragonmotion.anim.Move.SILENT, 22);
    }

    /** The view goes a little with the blow. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || !Settings.HANDS.get()) return;
        Motion motion = Motion.of(mc.player);
        float power = Settings.of(Settings.KICK), t = motion.ctx.moveTime;
        if (power > 0 && motion.strike != null) {
            float pull = Ease.bump(t, 0, 0.9F, 1.4F), blow = Ease.bump(t, 1, 1.75F, 3), side = motion.strike.off() != motion.ctx.leftHanded ? -1 : 1, weight = motion.strike.move().weight;
            var key = motion.strike.move().sample(Math.min(t, 2), KEY).v;
            float turn = Math.clamp(key[dragonmotion.anim.Pose.CYAW] / 40, -1, 1) * side, down = Math.clamp(key[dragonmotion.anim.Pose.CPITCH] / 30, -0.6F, 1.2F);
            event.setRoll(event.getRoll() + turn * 1.5F * weight * power * Math.max(pull * 0.5F, blow));
            event.setPitch(event.getPitch() + down * 1.3F * weight * power * blow);
            event.setYaw(event.getYaw() + turn * 0.8F * weight * power * blow);
        }
        if (motion.ctx.squash > 0) event.setPitch(event.getPitch() + motion.ctx.squash * 2.4F * power);
    }

    private static final dragonmotion.anim.Pose KEY = new dragonmotion.anim.Pose();
}
