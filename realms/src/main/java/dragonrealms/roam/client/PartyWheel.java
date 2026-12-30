package dragonrealms.roam.client;

import dragonheroes.client.Ui;
import dragonrealms.bond.client.BondClient;
import dragonrealms.roam.RoamNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** What one can say to those whom one goes along with. Hold the key, point and let go; a short press asks what there is to do now. The last three only change what is seen. */
public final class PartyWheel extends Screen {
    private static final RoamNet.Word[] WORDS = RoamNet.Word.values();
    private static final ItemStack[] ICONS = {new ItemStack(Items.WRITABLE_BOOK), new ItemStack(Items.CLOCK), new ItemStack(Items.IRON_SWORD), new ItemStack(Items.BUNDLE), new ItemStack(Items.LEATHER_BOOTS), new ItemStack(Items.MAP), new ItemStack(Items.SPYGLASS), new ItemStack(Items.NAME_TAG)};
    private static final int R = 72, N = ICONS.length;
    /** whether the key was for them the last time, for those who have companions of their own too */
    static boolean last = true;
    private int age, hovered = -1;
    private final int entity;

    public PartyWheel() {
        super(RoamClient.text("wheel"));
        last = true;
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player.getEyePosition(), end = eye.add(mc.player.getLookAngle().scale(40));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.player, eye, end, mc.player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1), e -> !e.isSpectator() && !(e instanceof dragonrealms.people.Citizen), eye.distanceToSqr(end));
        Entity found = hit == null ? null : hit.getEntity();
        this.entity = found == null ? -1 : found.getId();
    }

    @Override
    public void tick() {
        this.age++;
        if (!RoamClient.out()) this.onClose();
        else if (!BondClient.held()) this.release();
    }

    private void release() {
        if (this.hovered >= 0) this.choose(this.hovered);
        else if (this.age < 7) this.choose(0);
        this.onClose();
    }

    private void choose(int i) {
        if (i < WORDS.length) {
            ClientPacketDistributor.sendToServer(new RoamNet.Say(0, i, this.entity));
            return;
        }
        switch (i - WORDS.length) {
            case 0 -> View.PANEL.set(View.Size.values()[(View.PANEL.get().ordinal() + 1) % View.Size.values().length]);
            case 1 -> View.MARKS.set(!View.MARKS.get());
            default -> {
                View.TAGS.set(!View.TAGS.get());
                RoamClient.tag();
            }
        }
        View.SPEC.save();
        Ui.click(1.2F);
    }

    private static Component title(int i) {
        return i < WORDS.length ? i == RoamNet.Word.WAIT.ordinal() && RoamClient.panel().state().equals(RoamClient.text("state.wait")) ? RoamClient.text("word.wait.on") : WORDS[i].title() : RoamClient.text("see." + (i - WORDS.length));
    }

    private static Component hint(int i) {
        if (i < WORDS.length) return WORDS[i].hint();
        return switch (i - WORDS.length) {
            case 0 -> RoamClient.text("see.0." + View.PANEL.get().name().toLowerCase(java.util.Locale.ROOT));
            case 1 -> RoamClient.text(View.MARKS.get() ? "see.on" : "see.off");
            default -> RoamClient.text(View.TAGS.get() ? "see.on" : "see.off");
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x48080604);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        float open = Math.min(1, (this.age + g.partialTicks()) / 4);
        open = 1 - (1 - open) * (1 - open);
        int cx = this.width / 2, cy = this.height / 2 - 18;
        double mx = g.mouseX() - cx, my = g.mouseY() - cy, far = Math.sqrt(mx * mx + my * my);
        this.hovered = far < 26 ? -1 : Math.floorMod((int) Math.round((Math.atan2(my, mx) + Math.PI / 2) / Mth.TWO_PI * N), N);
        int half = Math.round((R + 34) * open);
        Ui.picture(g, Ui.HALO, cx - half - 30, cy - half - 30, half * 2 + 60, half * 2 + 60, 0x70000000);
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate((this.age + g.partialTicks()) * -0.004F);
        Ui.picture(g, Ui.CIRCLE, -half, -half, half * 2, half * 2, 0xA0FFFFFF);
        g.pose().popMatrix();
        for (int i = 0; i < N; i++) {
            double a = i * Mth.TWO_PI / N - Math.PI / 2;
            boolean on = i == this.hovered;
            int size = on ? 30 : 24, x = cx + (int) Math.round(Math.cos(a) * R * open), y = cy + (int) Math.round(Math.sin(a) * R * open);
            Ui.panel(g, x - size / 2, y - size / 2, size, size, on);
            g.item(ICONS[i], x - 8, y - 8);
        }
        g.nextStratum();
        int shown = Math.max(0, this.hovered);
        Ui.title(g, title(shown), cx, cy - 20, 0.9F, Ui.GOLD);
        int y = cy - 6;
        // with nothing pointed at: what there is to do, at once
        for (var line : this.font.split(this.hovered < 0 ? RoamClient.panel().what() : hint(shown), 140)) {
            Ui.scaled(g, line, cx - this.font.width(line) * Ui.SMALL / 2, y, Ui.SMALL, Ui.PALE);
            y += 8;
        }
        this.names(g, cx, this.height - 34);
    }

    /** Below: them, or one's own companions. */
    private void names(GuiGraphicsExtractor g, int cx, int y) {
        int w = 96;
        boolean both = !BondClient.alone();
        int x = both ? cx - w - 2 : cx - w / 2;
        Ui.panel(g, x, y, w, 20, true);
        Ui.fitted(g, RoamClient.panel().title(), x + w / 2F, y + 7, w - 10, 0xFFFFF0C8);
        if (both) {
            x += w + 4;
            Ui.panel(g, x, y, w, 20, g.mouseX() >= x && g.mouseX() < x + w && g.mouseY() >= y && g.mouseY() < y + 20);
            Ui.fitted(g, RoamClient.text("wheel.mates"), x + w / 2F, y + 7, w - 10, Ui.DIM);
        }
        Ui.smallCentered(g, RoamClient.text("wheel.help"), cx, y + 23, Ui.DIM);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (!BondClient.isKey(event)) return super.keyReleased(event);
        this.release();
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        return this.swap();
    }

    private boolean swap() {
        if (BondClient.alone()) return false;
        last = false;
        BondClient.wheel();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!BondClient.alone() && event.y() >= this.height - 34 && event.y() < this.height - 14 && event.x() > this.width / 2F) return this.swap();
        if (this.hovered >= 0) this.choose(this.hovered);
        this.onClose();
        return true;
    }
}
