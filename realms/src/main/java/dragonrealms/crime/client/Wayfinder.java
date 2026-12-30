package dragonrealms.crime.client;

import dragonheroes.client.Marks;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import org.jspecify.annotations.Nullable;

/** Shows the way to the building that was chosen on the map, until one is there. */
@EventBusSubscriber(modid = DragonRealms.ID, value = Dist.CLIENT)
final class Wayfinder {
    private record Goal(String world, double x, double y, double z, Component name, Identifier icon) {
        /** Where that is for somebody who stands in this world, or null: there is no way that could be shown. Eight steps in ours are one in the Nether. */
        @Nullable
        Vec3 seen(String now) {
            if (now.equals(this.world)) return new Vec3(this.x, this.y, this.z);
            if (now.equals(NETHER) && this.world.equals(OVERWORLD)) return new Vec3(this.x / 8, 70, this.z / 8);
            return now.equals(OVERWORLD) && this.world.equals(NETHER) ? new Vec3(this.x * 8, 70, this.z * 8) : null;
        }
    }

    private static final String OVERWORLD = "minecraft:overworld", NETHER = "minecraft:the_nether";

    @Nullable
    private static Goal goal;

    private Wayfinder() {
    }

    static void to(double x, double y, double z, Component name, Identifier icon) {
        to(world(), x, y, z, name, icon);
    }

    static void to(String world, double x, double y, double z, Component name, Identifier icon) {
        goal = goal != null && goal.x == x && goal.z == z ? null : new Goal(world, x, y, z, name, icon);
    }

    private static String world() {
        return Minecraft.getInstance().level.dimension().identifier().toString();
    }

    static boolean leads(double x, double z) {
        return goal != null && goal.x == x && goal.z == z;
    }

    /** down to where the bars of bosses reach in this frame */
    private static int bars;

    @SubscribeEvent
    public static void onBar(net.neoforged.neoforge.client.event.CustomizeHudOverlayEvent.BossEventProgress event) {
        bars = Math.max(bars, event.getY() + event.getIncrement());
    }

    /** Whether somebody is being led now. */
    static boolean leads() {
        return goal != null;
    }

    /** Above in the middle, large enough to be seen while running, and below the bars of the bosses if there are any. */
    static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        int y = bars > 0 ? bars - 6 : dragonrealms.friends.client.FriendClient.fights() ? 28 : 5, x = g.guiWidth() / 2;
        bars = 0;
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        if (goal != null) {
            Vec3 to = goal.seen(world());
            if (to == null) return;
            boolean other = !goal.world.equals(world());
            double dx = to.x - mc.player.getX(), dz = to.z - mc.player.getZ(), far = Math.hypot(dx, dz);
            if (far < 3.5 && !other) goal = null;
            else arrow(g, mc, x, y, dx, dz, LawHud.text(other ? "plan.far.portal" : "plan.far", goal.name, Math.round(far)), 20);
            return;
        }
        // whoever has chosen nothing on the map is led by the story, if they want to
        dragonheroes.client.TaleHud.Lead lead = dragonheroes.client.TaleHud.lead(mc.player);
        if (lead != null) arrow(g, mc, x, y, lead.x() - mc.player.getX(), lead.z() - mc.player.getZ(), lead.what(), 16);
    }

    private static void arrow(GuiGraphicsExtractor g, Minecraft mc, int x, int y, double dx, double dz, Component line, int size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y + 9);
        g.pose().rotate((float) (Mth.atan2(dz, dx) - Math.toRadians(mc.player.getYRot() + 180)));
        // a shadow first: before the sky the gold alone is lost
        Ui.picture(g, Ui.RIGHT, 1 - size / 2, 1 - size / 2, size, size, 0xA0000000);
        Ui.picture(g, Ui.RIGHT, -size / 2, -size / 2, size, size, 0xFFFFE08A);
        g.pose().popMatrix();
        int half = (int) Math.ceil(mc.font.width(line) * Ui.SMALL / 2) + 3;
        g.fill(x - half, y + 19, x + half, y + 28, 0x78100C0C);
        Ui.smallCentered(g, line, x, y + 20.5F, 0xFFFFE08A);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        goal = null;
    }

    @SubscribeEvent
    public static void onGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (goal == null || mc.level == null || mc.player == null) return;
        var camera = event.getLevelRenderState().cameraRenderState;
        float time = mc.player.tickCount + (mc.isPaused() ? 1 : mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        Vec3 to = goal.seen(world());
        if (to == null) return;
        double ground = to.y, height = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(to.x), Mth.floor(to.z));
        if (Math.abs(height - to.y) < 7) ground = height;
        // in another world nobody knows how high it is
        if (!goal.world.equals(world())) ground = mc.player.getY();
        Vec3 at = new Vec3(to.x, ground + 2.7 + Mth.sin(time * 0.1F) * 0.12, to.z).subtract(camera.pos);
        float far = (float) at.length(), size = 0.42F * Math.max(1, far / 13);
        if (far > 90) {
            at = at.scale(90 / far);
            size *= 90 / far;
        }
        Marks.sprite(event.getPoseStack(), event.getSubmitNodeCollector(), camera.orientation, Ui.HALO, at, size * 2.2F, 0x90FFC848);
        Marks.sprite(event.getPoseStack(), event.getSubmitNodeCollector(), camera.orientation, goal.icon, at, size, 0xFFFFFFFF);
    }
}
