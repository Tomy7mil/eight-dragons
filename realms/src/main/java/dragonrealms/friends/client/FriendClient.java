package dragonrealms.friends.client;

import dragonheroes.client.TaleHud;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.bond.client.BondClient;
import dragonrealms.friends.FriendNet;
import dragonrealms.roam.RoamNet;
import dragonrealms.roam.client.RoamClient;
import dragonrealms.roam.client.Signs;
import dragonrealms.roam.client.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** The side of it that one sees: what another player asks, how a duel stands, where somebody waits, and the one line that says how to begin. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
public final class FriendClient {
    private static final int WIDE = 126, SEEN = 25, READS = 160;
    private static FriendNet.@Nullable Question question;
    private static int asked;
    private static FriendNet.Bout bout = new FriendNet.Bout(-1, 0, 0, 0);
    private static float mine = 1, theirs = 1;
    private static FriendNet.Lead lead = new FriendNet.Lead(-1, "", BlockPos.ZERO);
    /** how long one has looked at somebody, and for how much longer the line is to be read */
    private static int looked, reads;
    private static boolean quiet;

    private FriendClient() {
    }

    @Mod(value = DragonRealms.ID, dist = Dist.CLIENT)
    public static final class Setup {
        public Setup(IEventBus bus) {
            dragonheroes.client.Options.add(dragonheroes.client.Options.toggle(text("option.quiet"), text("option.quiet.tip"), View.QUIET, View.SPEC::save));
            FriendNet.onQuestion = q -> {
                question = q;
                asked = 0;
            };
            FriendNet.onSettled = s -> {
                if (question != null && question.id() == s.id()) question = null;
            };
            FriendNet.onTable = table -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.gui.screen() instanceof BarterScreen open && open.id == table.id()) open.take(table);
                else mc.gui.setScreen(new BarterScreen(table));
            };
            FriendNet.onCleared = c -> {
                if (Minecraft.getInstance().gui.screen() instanceof BarterScreen open && open.id == c.id()) open.over();
            };
            FriendNet.onBout = b -> {
                if (bout.who() != b.who()) mine = theirs = 1;
                bout = b;
            };
            FriendNet.onLead = l -> lead = l;
        }
    }

    static Component text(String key, Object... with) {
        return Component.translatable("friend.dragon_realms." + key, with);
    }

    static FriendNet.@Nullable Question question() {
        return question;
    }

    static int seconds() {
        return question == null ? 0 : Math.max(0, (question.ticks() - asked) / 20);
    }

    static void say(boolean yes) {
        if (question == null) return;
        ClientPacketDistributor.sendToServer(new FriendNet.Reply(question.id(), yes));
        question = null;
    }

    /** The key of orders, while somebody waits for an answer. */
    public static boolean answers() {
        if (question == null) return false;
        Minecraft.getInstance().gui.setScreen(new AnswerScreen());
        return true;
    }

    // ---- the clock

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        question = null;
        bout = new FriendNet.Bout(-1, 0, 0, 0);
        lead = new FriendNet.Lead(-1, "", BlockPos.ZERO);
        looked = reads = 0;
        quiet = false;
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        if (question != null && ++asked > question.ticks()) question = null;
        // whoever does not want to be asked says so once, also when it is changed in the settings
        if (View.QUIET.get() != quiet && mc.player.tickCount > 10) {
            quiet = View.QUIET.get();
            ClientPacketDistributor.sendToServer(new FriendNet.Quiet(quiet));
        }
        mine += (bout.mine() - mine) * 0.3F;
        theirs += (bout.theirs() - theirs) * 0.3F;
        if (!lead.name().isEmpty() && mc.player.tickCount % 10 == 0 && mc.level.getEntity(lead.who()) instanceof Player to && to.distanceToSqr(mc.player) > 81) Signs.flash(RoamNet.Sort.LEADER, to.getId(), to.blockPosition(), 14);
        hint(mc);
    }

    /** Once, ever: how one begins, small and under the cross. */
    private static void hint(Minecraft mc) {
        if (reads > 0) {
            // nobody reads it behind a window
            if (mc.gui.screen() == null && --reads == 0) {
                View.MET.set(true);
                View.SPEC.save();
            }
            return;
        }
        if (View.MET.get()) return;
        boolean sees = mc.gui.screen() == null && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof Player other && !other.isInvisible() && other.distanceToSqr(mc.player) < 25 && !dragonrealms.friends.Friends.fights(mc.player);
        looked = sees ? looked + 1 : 0;
        if (looked >= SEEN) reads = READS;
    }

    // ---- on the screen

    /** Two who are seen from the side need no names over their heads. */
    @SubscribeEvent
    static void onName(net.neoforged.neoforge.client.event.RenderNameTagEvent.CanRender event) {
        if (event.getEntity() instanceof Player && dragonrealms.date.client.DateClient.watches()) event.setCanRender(net.minecraft.util.TriState.FALSE);
    }

    @SubscribeEvent
    static void layers(RegisterHudLayersEvent event) {
        event.registerAbove(VanillaHudLayers.HOTBAR, DragonRealms.id("friends"), FriendClient::render);
    }

    private static int with(int color, float alpha) {
        return Math.clamp(Math.round(alpha * 255), 5, 255) << 24 | color & 0xFFFFFF;
    }

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        if (reads > 0 && mc.gui.screen() == null) {
            float a = Math.min(1, Math.min(reads / 15F, (READS - reads) / 10F));
            if (a > 0.04F) Ui.smallCentered(g, text("hint", mc.options.keyShift.getTranslatedKeyMessage(), mc.options.keyUse.getTranslatedKeyMessage()), g.guiWidth() / 2F, g.guiHeight() / 2F + 14, with(0xE9E0CE, a));
        }
        if (bout.who() >= 0) duel(g, mc);
        if (question != null && !(mc.gui.screen() instanceof AnswerScreen)) card(g, mc);
        if (!lead.name().isEmpty()) way(g, mc);
    }

    /** The same card as that of a question on the road. */
    private static void card(GuiGraphicsExtractor g, Minecraft mc) {
        int x1 = g.guiWidth() - 5, x0 = x1 - WIDE, inner = WIDE - 14, y0 = Math.max(RoamClient.bottom() + (RoamClient.bottom() > 56 ? 3 : 0), TaleHud.bottom() + 3);
        List<FormattedCharSequence> rows = mc.font.split(question.line(), Math.round(inner / Ui.SMALL));
        int n = Math.min(4, rows.size()), high = 5 + n * 8 + 16;
        y0 = Math.min(y0, g.guiHeight() - 64 - high);
        float a = Math.min(1, asked / 8F);
        x0 += Math.round((1 - a) * 20);
        g.fillGradient(x0, y0, x1, y0 + high, with(0x101820, 0.78F * a), with(0x101820, 0.6F * a));
        g.fill(x0, y0, x0 + 1, y0 + high, with(0x8AC8F0, 0.9F * a));
        for (int i = 0; i < n; i++) Ui.scaled(g, rows.get(i), x0 + 7, y0 + 5 + i * 8, Ui.SMALL, with(0xE9E0CE, a));
        int y = y0 + high - 10;
        Component key = Component.empty().append(Component.literal("[").append(BondClient.key()).append("] ").withColor(0xFFF0C8)).append(text("answer"));
        Ui.fittedLeft(g, key, x0 + 7, y, inner - 18, with(0xA8D8F8, a));
        Ui.smallRight(g, Component.literal(seconds() + " s"), x1 - 6, y, with(seconds() < 10 ? 0xFF9A80 : 0x9A9082, a));
    }

    /** Whether a friendly duel is on. */
    public static boolean fights() {
        return bout.who() >= 0;
    }

    /** Two thin bars above, one's own at the left. */
    private static void duel(GuiGraphicsExtractor g, Minecraft mc) {
        int m = g.guiWidth() / 2, w = 74, y = 8;
        Entity other = mc.level.getEntity(bout.who());
        for (int side = 0; side < 2; side++) {
            float share = side == 0 ? mine : theirs;
            int x = side == 0 ? m - 8 - w : m + 8, fill = Math.round((w - 2) * Math.clamp(share, 0, 1));
            g.fill(x, y + 9, x + w, y + 14, 0xA0100C0C);
            int color = share < 0.3F ? 0xFFE0503A : 0xFFE8C878;
            if (side == 0) g.fill(x + w - 1 - fill, y + 10, x + w - 1, y + 13, color);
            else g.fill(x + 1, y + 10, x + 1 + fill, y + 13, color);
        }
        Ui.smallRight(g, mc.player.getDisplayName(), m - 9, y, Ui.PALE);
        if (other != null) Ui.small(g, other.getDisplayName(), m + 9, y, Ui.PALE);
        Ui.smallCentered(g, Component.literal("⚔"), m, y + 6, Ui.GOLD);
    }

    /** To whom one goes: only from some way off, and small. */
    private static void way(GuiGraphicsExtractor g, Minecraft mc) {
        Component line;
        if (lead.who() < 0) line = text("way.elsewhere", lead.name());
        else {
            double x = lead.at().getX() + 0.5, z = lead.at().getZ() + 0.5;
            if (mc.level.getEntity(lead.who()) instanceof Player to) {
                x = to.getX();
                z = to.getZ();
            }
            double far = Math.hypot(x - mc.player.getX(), z - mc.player.getZ());
            if (far < 9) return;
            double angle = Math.toDegrees(Math.atan2(z - mc.player.getZ(), x - mc.player.getX())) - 90 - mc.player.getYRot();
            line = Component.literal(new String[]{"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"}[Math.floorMod((int) Math.round(angle / 45), 8)] + " " + lead.name() + "  " + Math.round(far) + " m");
        }
        Ui.smallCentered(g, line, g.guiWidth() / 2F, g.guiHeight() / 2F + 24, 0xE0F8E6B0);
    }

    // ---- faces

    /** Head and shoulders of another player, or of anybody. @param size pixels that a block takes */
    public static void bust(GuiGraphicsExtractor g, LivingEntity who, int x0, int y0, int x1, int y1, float size, float high) {
        Minecraft mc = Minecraft.getInstance();
        @SuppressWarnings("unchecked") var renderer = (net.minecraft.client.renderer.entity.EntityRenderer<LivingEntity, ?>) mc.getEntityRenderDispatcher().getRenderer(who);
        if (renderer == null || !(renderer.createRenderState(who, mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)) instanceof LivingEntityRenderState s)) return;
        s.shadowPieces.clear();
        s.outlineColor = 0;
        s.nameTag = null;
        s.lightCoords = 0xF000F0;
        s.boundingBoxHeight /= s.scale;
        s.scale = 1;
        s.bodyRot = 180 - 18;
        s.yRot = 8;
        s.xRot = 2;
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI), tilt = new Quaternionf().rotateX(0.04F);
        rotation.mul(tilt);
        g.entity(s, size, new Vector3f(0, high, 0), rotation, tilt, x0, y0, x1, y1);
    }
}
