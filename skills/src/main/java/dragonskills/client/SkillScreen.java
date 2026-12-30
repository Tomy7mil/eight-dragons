package dragonskills.client;

import dragonskills.Branch;
import dragonskills.DragonSkills;
import dragonskills.Lesson;
import dragonskills.Payloads;
import dragonskills.Skill;
import dragonskills.SkillData;
import dragonskills.effect.Ways;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;

/** The tree: drag to move, wheel to zoom, click to learn. Golden is learnt, shining can be, grey is out of reach. What is written in the box, or what can be learnt now, is all that stays lit. */
public class SkillScreen extends Screen implements com.iafenvoy.iceandfire.client.HubPage {
    private static final Identifier SKY = texture("sky"), RING = texture("ring"), GLOW = texture("glow"), LINK = texture("link"), HUB = texture("hub"), PANEL = texture("panel"), BURST = texture("burst"), PIP = texture("pip");
    private static final int UNIT = 44, SKY_SIZE = 256, SIDE = 112, ROW = 15;
    private static final float MIN_ZOOM = 0.18F, MAX_ZOOM = 2.5F, TAU = Mth.TWO_PI, REACH = 11.3F;
    private static final int FIND = 104;

    /** How a node looks. */
    private enum Look {
        LOCKED, REACHED, READY, LEARNT;

        private final Identifier frame = texture("node_" + this.name().toLowerCase(java.util.Locale.ROOT)), capstone = texture("capstone_" + this.name().toLowerCase(java.util.Locale.ROOT));
    }

    private record Node(Skill skill, float x, float y, int size) {
        boolean contains(double px, double py) {
            return (px - this.x) * (px - this.x) + (py - this.y) * (py - this.y) <= this.size * this.size / 3.6;
        }
    }

    /** where the player left the tree */
    private static float panX, panY, zoom;
    private float goalX = panX, goalY = panY, goalZoom = zoom;

    private final List<Branch> branches = Branch.existing();
    private final Map<Skill, Node> nodes = new HashMap<>();
    private final Map<Skill, Integer> bursts = new HashMap<>();
    private SkillData data = SkillData.EMPTY;
    private int age, shake;
    private boolean dragged;
    @Nullable
    private Skill hovered, pressed, refused;
    private Press forget, only;
    private EditBox find;
    /** what the player looks for, and whether only what can be learnt now is lit: kept while the game runs */
    private static String wanted = "";
    private static boolean learnable;
    private final Map<Skill, String> words = new HashMap<>();
    private final Map<Branch, Integer> open = new EnumMap<>(Branch.class);
    private int next;

    /** A button in the colours of this screen. */
    private final class Press extends AbstractWidget {
        private final Runnable action;
        private final BooleanSupplier on;

        Press(int x, int y, int w, int h, Component text, Runnable action, BooleanSupplier on) {
            super(x, y, w, h, text);
            this.action = action;
            this.on = on;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
            boolean lit = this.on.getAsBoolean(), over = this.active && this.isHovered();
            int x = this.getX(), y = this.getY(), r = x + this.getWidth(), b = y + this.getHeight();
            g.fill(x, y, r, b, !this.active ? 0xFF3A3250 : lit ? 0xFFFFD25A : over ? 0xFFE2B04C : 0xFF7A4C1C);
            g.fill(x + 1, y + 1, r - 1, b - 1, lit ? 0xF04A3416 : over ? 0xF0342A4C : 0xF01C142C);
            fitted(g, this.getMessage(), x + this.getWidth() / 2, y + this.getHeight() / 2 - 4, this.getWidth() - 6, !this.active ? 0xFF7C7292 : lit || over ? 0xFFFFE9B8 : 0xFFE8DCF4);
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            this.action.run();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    /** In the middle, and smaller if it does not fit. */
    private void fitted(GuiGraphicsExtractor g, Component text, int x, int y, int width, int color) {
        float scale = Math.min(1, width / (float) this.font.width(text));
        g.pose().pushMatrix();
        g.pose().translate(x, y + 4 - 4 * scale);
        g.pose().scale(scale, scale);
        g.centeredText(this.font, text, 0, 0, color);
        g.pose().popMatrix();
    }

    public SkillScreen() {
        super(Component.translatable("gui." + DragonSkills.ID + ".title"));
        for (Skill skill : Skill.ALL) {
            if (!this.branches.contains(skill.branch)) continue;
            double angle = this.angle(skill.branch);
            float along = skill.place().along() * UNIT, side = skill.place().side() * UNIT;
            this.nodes.put(skill, new Node(skill, (float) (Math.cos(angle) * along - Math.sin(angle) * side), (float) (Math.sin(angle) * along + Math.cos(angle) * side), skill.isGreat() ? 48 : 32));
        }
    }

    private static Identifier texture(String name) {
        return DragonSkills.id("textures/gui/" + name + ".png");
    }

    static MutableComponent text(String key, Object... values) {
        return Component.translatable("gui." + DragonSkills.ID + "." + key, values);
    }

    private double angle(Branch branch) {
        return this.branches.indexOf(branch) * TAU / this.branches.size() - Math.PI / 2;
    }

    @Override
    public String hub() {
        return "path";
    }

    @Override
    protected void init() {
        if (zoom == 0) {
            zoom = this.goalZoom = Math.max(this.fit(), 0.75F); // the first skills of every path, large enough to be read
            panX = panY = this.goalX = this.goalY = 0;
        }
        this.forget = this.addRenderableWidget(new Press(7, this.height - 24, SIDE - 14, 16, text("forget"), this::askForget, () -> false));
        this.find = this.addRenderableWidget(new EditBox(this.font, this.width - FIND - 6, 6, FIND, 14, text("find")));
        this.find.setHint(text("find").withStyle(ChatFormatting.DARK_GRAY));
        this.find.setMaxLength(40);
        this.find.setValue(wanted);
        this.find.setResponder(now -> {
            wanted = now;
            this.next = 0;
        });
        this.only = this.addRenderableWidget(new Press(this.width - FIND - 6, 22, FIND, 13, text("only", 0), () -> {
            learnable = !learnable;
            this.next = 0;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F, 0.25F));
        }, () -> learnable));
        this.take(this.minecraft.player.getData(DragonSkills.DATA));
    }

    private void take(SkillData data) {
        this.data = data;
        this.open.clear();
        for (Skill skill : this.nodes.keySet()) if (data.canBuy(skill)) this.open.merge(skill.branch, 1, Integer::sum);
        this.forget.active = data.spent() > 0;
        this.only.setMessage(text("only", this.open.values().stream().mapToInt(Integer::intValue).sum()));
    }

    // ---- looking for something

    /** Without accents nor capitals: nobody writes them in a box. */
    private static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).strip();
    }

    private boolean searching() {
        return learnable || !wanted.isBlank();
    }

    private boolean lit(Skill skill) {
        if (learnable && !this.data.canBuy(skill)) return false;
        if (wanted.isBlank()) return true;
        String all = this.words.computeIfAbsent(skill, s -> plain(s.title().getString() + " " + s.describe(1).getString() + " " + s.branch.title().getString() + (s.side() == 0 ? "" : " " + s.branch.way(s.side()).getString())));
        for (String word : plain(wanted).split("\\s+")) if (!all.contains(word)) return false;
        return true;
    }

    /** To the next one of those that are lit. */
    private void onward() {
        List<Skill> found = Skill.ALL.stream().filter(s -> this.nodes.containsKey(s) && this.lit(s)).toList();
        if (found.isEmpty()) return;
        Node node = this.nodes.get(found.get(this.next++ % found.size()));
        this.goalZoom = Math.max(this.goalZoom, 1);
        this.goalX = -node.x;
        this.goalY = -node.y;
    }

    /** The whole tree at a glance. */
    private float fit() {
        return Math.clamp(Math.min(this.height, this.width - SIDE) / (2 * REACH * UNIT), MIN_ZOOM, 1);
    }

    private float centerX() {
        return SIDE + (this.width - SIDE) / 2F;
    }

    private void askForget() {
        int cost = this.data.forgetCost();
        this.minecraft.gui.setScreen(new ConfirmScreen(yes -> {
            if (yes) ClientPacketDistributor.sendToServer(new Payloads.Forget());
            this.minecraft.gui.setScreen(this);
        }, text("forget.title"), text("forget.text", this.data.spent(), cost, this.minecraft.player.experienceLevel)));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.age++;
        if (this.shake > 0) this.shake--;
        this.bursts.replaceAll((skill, since) -> since + 1);
        this.bursts.values().removeIf(since -> since > 16);
        SkillData now = this.minecraft.player.getData(DragonSkills.DATA);
        if (now != this.data) {
            for (Skill skill : this.nodes.keySet()) if (now.rank(skill) > this.data.rank(skill)) this.bursts.put(skill, 0);
            this.take(now);
        }
    }

    @Nullable
    private Skill at(double x, double y) {
        double mx = (x - this.centerX()) / zoom - panX, my = (y - this.height / 2F) / zoom - panY;
        if (x >= SIDE + 4) for (Node node : this.nodes.values()) if (node.contains(mx, my)) return node.skill;
        return null;
    }

    private Look look(Skill skill) {
        return this.data.rank(skill) > 0 ? Look.LEARNT : !this.data.reached(skill) ? Look.LOCKED : this.data.points() >= skill.cost ? Look.READY : Look.REACHED;
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        // the sky moves slower than the tree
        float u = -panX * zoom * 0.25F, v = -panY * zoom * 0.25F;
        g.blit(GuiPipeline.TEXTURED, SKY, 0, 0, u, v, this.width, this.height, SKY_SIZE, SKY_SIZE);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        float partial = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false), time = this.age + partial;
        float step = 1 - (float) Math.pow(0.0006, Math.min(0.1F, this.minecraft.getDeltaTracker().getRealtimeDeltaTicks() / 20));
        panX = Mth.lerp(step, panX, this.goalX);
        panY = Mth.lerp(step, panY, this.goalY);
        zoom = Mth.lerp(step, zoom, this.goalZoom);

        double mx = (g.mouseX() - this.centerX()) / zoom - panX, my = (g.mouseY() - this.height / 2F) / zoom - panY;
        boolean overSide = g.mouseX() < SIDE + 4;
        this.hovered = this.at(g.mouseX(), g.mouseY());

        g.pose().pushMatrix();
        g.pose().translate(this.centerX() + panX * zoom, this.height / 2F + panY * zoom);
        g.pose().scale(zoom, zoom);
        for (Branch branch : this.branches) {
            double angle = this.angle(branch);
            int x = (int) (Math.cos(angle) * 6.4 * UNIT), y = (int) (Math.sin(angle) * 6.4 * UNIT), r = 230;
            g.blit(GuiPipeline.TEXTURED, GLOW, x - r, y - r, 0, 0, 2 * r, 2 * r, 64, 64, 64, 64, 0x3C000000 | branch.color);
        }
        this.ring(g, RING, 500, time * 0.0008F, 0x60FFFFFF);
        this.drawLinks(g, time);
        this.ring(g, HUB, 38, 0, 0xFFFFFFFF);
        for (Node node : this.nodes.values()) this.drawNode(g, node, time);
        g.pose().popMatrix();
        this.drawNames(g);
        this.drawSide(g);
        super.extractRenderState(g);
        Component help = this.searching() ? text("found", Skill.ALL.stream().filter(s -> this.nodes.containsKey(s) && this.lit(s)).count()) : text("help");
        g.centeredText(this.font, help, (int) this.centerX(), this.height - 12, 0xD0E8DCF4);
        if (this.find.isHovered() || this.only.isHovered()) return;
        if (this.hovered != null) g.setTooltipForNextFrame(this.font, this.describe(this.hovered), g.mouseX(), g.mouseY());
        else if (this.row(g.mouseX(), g.mouseY()) >= 0) g.setTooltipForNextFrame(this.font, this.describe(this.branches.get(this.row(g.mouseX(), g.mouseY()))), g.mouseX(), g.mouseY());
        else if (mx * mx + my * my < 34 * 34 && !overSide) g.setTooltipForNextFrame(this.font, this.describeHub(), g.mouseX(), g.mouseY());
    }

    private void ring(GuiGraphicsExtractor g, Identifier texture, int r, float turn, int color) {
        g.pose().pushMatrix();
        g.pose().rotate(turn);
        g.blit(GuiPipeline.TEXTURED, texture, -r, -r, 0, 0, 2 * r, 2 * r, 1, 1, 1, 1, color);
        g.pose().popMatrix();
    }

    private void drawLinks(GuiGraphicsExtractor g, float time) {
        for (Node node : this.nodes.values()) {
            List<Skill> needs = node.skill.needs();
            if (needs.isEmpty()) this.link(g, 0, 0, node.x, node.y, node.skill, true, this.data.rank(node.skill) > 0, time);
            for (Skill need : needs) {
                Node from = this.nodes.get(need);
                // a bridge has drawn both of its ends already
                if (from == null || need.slot == Skill.BRIDGE) continue;
                boolean open = this.data.rank(need) > 0;
                this.link(g, from.x, from.y, node.x, node.y, node.skill, open, open && this.data.rank(node.skill) > 0, time);
            }
        }
    }

    private void link(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, Skill skill, boolean open, boolean learnt, float time) {
        int length = Math.round((float) Math.hypot(x1 - x0, y1 - y0));
        g.pose().pushMatrix();
        g.pose().translate(x0, y0);
        g.pose().rotate((float) Math.atan2(y1 - y0, x1 - x0));
        int color = learnt ? 0xFFFFD25A : open ? 0xC0000000 | skill.branch.color : 0xE07A6E9C;
        if (this.searching()) color = color & 0xFFFFFF | 0x50000000;
        g.blit(GuiPipeline.TEXTURED, LINK, 0, -4, learnt || open ? -time * 0.6F : 0, learnt ? 0 : open ? 8 : 16, length, 8, length, 8, 32, 24, color);
        g.pose().popMatrix();
    }

    private void drawNode(GuiGraphicsExtractor g, Node node, float time) {
        Skill skill = node.skill;
        Look look = this.look(skill);
        boolean over = skill == this.hovered, lit = !this.searching() || this.lit(skill) || over;
        int veil = lit ? 0xFFFFFFFF : 0x38FFFFFF;
        int rank = this.data.rank(skill);
        boolean more = rank < skill.ranks && this.data.canBuy(skill);
        g.pose().pushMatrix();
        g.pose().translate(node.x, node.y);
        if (this.refused == skill && this.shake > 0) g.pose().translate((float) Math.sin(time * 3) * this.shake * 0.4F, 0);
        float scale = over ? 1.15F : 1;
        g.pose().scale(scale, scale);
        if (more && lit) {
            // breathing light of what can be learnt now
            int r = Math.round(node.size * (0.86F + 0.1F * Mth.sin(time * 0.16F))), alpha = Math.round(150 + 60 * Mth.sin(time * 0.16F));
            g.blit(GuiPipeline.TEXTURED, GLOW, -r, -r, 0, 0, 2 * r, 2 * r, 64, 64, 64, 64, alpha << 24 | skill.branch.color);
        }
        int half = node.size / 2;
        g.blit(GuiPipeline.TEXTURED, skill.isGreat() ? look.capstone : look.frame, -half, -half, 0, 0, node.size, node.size, 1, 1, 1, 1, veil);
        int icon = skill.isGreat() ? 24 : 16;
        g.blit(GuiPipeline.TEXTURED, skill.icon(), -icon / 2, -icon / 2, 0, 0, icon, icon, 16, 16, 16, 16, !lit ? 0x38808098 : look == Look.LOCKED ? this.searching() ? 0xF0C8C8D8 : 0xB0808098 : look == Look.REACHED ? 0xE0B8B4C8 : 0xFFFFFFFF);
        if (skill.ranks > 1 && lit) this.pips(g, skill, rank, half);
        Integer since = this.bursts.get(skill);
        if (since != null) {
            float t = (since + this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 17, grown = 1 - (1 - t) * (1 - t);
            int r = Math.round(node.size * (0.5F + 1.6F * grown));
            this.ring(g, BURST, r, t, Math.round(255 * (1 - t)) << 24 | 0xFFE9A8);
        }
        g.pose().popMatrix();
    }

    /** One gem for each rank, hanging in an arc below the node: those that are learnt shine. */
    private void pips(GuiGraphicsExtractor g, Skill skill, int rank, int half) {
        float r = half - (skill.isGreat() ? 3 : 0.5F), step = 6.6F / r;
        for (int i = 0; i < skill.ranks; i++) {
            double a = Math.PI / 2 - (i - (skill.ranks - 1) / 2F) * step;
            g.pose().pushMatrix();
            g.pose().translate((float) Math.cos(a) * r, (float) Math.sin(a) * r);
            g.blit(GuiPipeline.TEXTURED, PIP, -4, -4, i < rank ? 0 : 16, 0, 8, 8, 16, 16, 32, 16, 0xFFFFFFFF);
            g.pose().popMatrix();
        }
    }

    /** Between the last skills of the two ways, or at the edge of the window in its direction while the tree is centred. */
    private void drawNames(GuiGraphicsExtractor g) {
        float away = Math.clamp((float) Math.hypot(panX, panY) / (2 * UNIT), 0, 1);
        for (Branch branch : this.branches) {
            double angle = this.angle(branch);
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle), distance = 10.35F * UNIT * zoom;
            float wide = (this.width - SIDE) / 2F - this.font.width(branch.title()) / 2F - 8, high = this.height / 2F - (sin > 0 ? 26 : 32);
            float inside = Math.min(distance, Math.min(wide / Math.max(0.01F, Math.abs(cos)), high / Math.max(0.01F, Math.abs(sin))));
            float at = Mth.lerp(away, inside, distance);
            int x = Math.round(this.centerX() + panX * zoom + cos * at), y = Math.round(this.height / 2F + panY * zoom + sin * at) - 4, half = this.font.width(branch.title()) / 2 + 4;
            // not below the box and its button
            if (y < 40 && x + half > this.width - FIND - 10) x = this.width - FIND - 10 - half;
            g.fill(x - half, y - 3, x + half, y + 11, 0xD0140D20);
            g.fill(x - half, y + 10, x + half, y + 11, 0xFF000000 | branch.color);
            g.centeredText(this.font, branch.title(), x, y, 0xFF000000 | branch.color);
            if (zoom >= 0.45F) for (int side = -1; side <= 1; side += 2) this.wayName(g, branch, side, cos, sin);
        }
    }

    /** Small, right behind the last skill of the way. */
    private void wayName(GuiGraphicsExtractor g, Branch branch, int side, float cos, float sin) {
        Component name = branch.way(side);
        Skill.Slot last = branch.skills().get(side < 0 ? Skill.LEFT_LAST : Skill.RIGHT_LAST).place();
        float scale = Math.clamp(zoom, 0.6F, 0.85F), half = this.font.width(name) * scale / 2 + 3, along = (last.along() + 0.62F) * UNIT * zoom + Math.abs(cos) * half + Math.abs(sin) * 6, aside = last.side() * UNIT * zoom;
        float x = this.centerX() + panX * zoom + cos * along - sin * aside, y = this.height / 2F + panY * zoom + sin * along + cos * aside;
        if (x < SIDE - half || y < -10 || y > this.height + 10) return;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        int w = this.font.width(name) / 2 + 3;
        g.fill(-w, -6, w, 6, 0xB0140D20);
        g.centeredText(this.font, name, 0, -4, 0xFF000000 | mix(branch.color, 0xFFFFFF, 0.45F));
        g.pose().popMatrix();
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int k = 0; k < 24; k += 8) out |= Math.round(Mth.lerp(t, a >> k & 255, b >> k & 255)) << k;
        return out;
    }

    /** Something can be learnt here. */
    private static void dot(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y + 1, x + 5, y + 4, 0xFF3A2408);
        g.fill(x + 1, y, x + 4, y + 5, 0xFF3A2408);
        g.fill(x + 1, y + 1, x + 4, y + 4, 0xFFFFC83C);
        g.fill(x + 1, y + 1, x + 2, y + 2, 0xFFFFF4C8);
    }

    private void drawSide(GuiGraphicsExtractor g) {
        this.panel(g, 0, 0, SIDE, this.height);
        g.blit(GuiPipeline.TEXTURED, ClientSkills.EMBLEM, 7, 7, 0, 0, 24, 24, 32, 32, 32, 32);
        g.text(this.font, text("level", this.data.level()), 35, 9, 0xFFFFE9B8);
        int points = this.data.points();
        g.text(this.font, text(points == 1 ? "point" : "points", points), 35, 20, points > 0 ? 0xFFFFC83C : 0xFFA79CBC);
        ClientSkills.drawBar(g, 7, 34, SIDE - 14, this.data, 0xFF000000);
        String xp = this.data.level() >= SkillData.maxLevel() ? text("max").getString() : Mth.floor(this.data.xp()) + " / " + SkillData.xpFor(this.data.level());
        g.centeredText(this.font, xp, SIDE / 2, 43, 0xFFC9BEDC);
        for (int i = 0; i < this.branches.size(); i++) {
            Branch branch = this.branches.get(i);
            int y = this.rowY(i);
            if (this.row(g.mouseX(), g.mouseY()) == i) g.fill(5, y - 1, SIDE - 5, y + ROW - 2, 0x50000000 | branch.color);
            g.blit(GuiPipeline.TEXTURED, texture("branch_" + branch.id()), 7, y - 1, 0, 0, 12, 12, 16, 16, 16, 16);
            g.text(this.font, branch.title(), 22, y + 1, 0xFF000000 | branch.color);
            if (this.open.containsKey(branch)) dot(g, 24 + this.font.width(branch.title()), y + 1);
            String spent = String.valueOf(this.data.spent(branch));
            g.text(this.font, spent, SIDE - 8 - this.font.width(spent), y + 1, this.data.spent(branch) > 0 ? 0xFFFFE9B8 : 0xFF7C7292);
        }
    }

    private void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        // 48x48 with borders of 8: corners as they are, the rest stretched
        int[] dx = {x, x + 8, x + w - 8, x + w}, dy = {y, y + 8, y + h - 8, y + h}, s = {0, 8, 40, 48};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++)
            g.blit(GuiPipeline.TEXTURED, PANEL, dx[i], dy[j], s[i], s[j], dx[i + 1] - dx[i], dy[j + 1] - dy[j], s[i + 1] - s[i], s[j + 1] - s[j], 48, 48);
    }

    private int rowY(int row) {
        return 58 + row * Math.min(ROW + 2, (this.height - 86) / this.branches.size());
    }

    private int row(double x, double y) {
        if (x >= SIDE) return -1;
        for (int i = 0; i < this.branches.size(); i++) if (y >= this.rowY(i) - 1 && y < this.rowY(i) + ROW - 2) return i;
        return -1;
    }

    // ---- texts

    private List<FormattedCharSequence> describe(Skill skill) {
        List<Component> lines = new ArrayList<>();
        int rank = this.data.rank(skill);
        MutableComponent title = skill.title().withStyle(s -> s.withColor(skill.branch.color).withBold(true));
        lines.add(skill.ranks > 1 ? title.append(Component.literal("  " + rank + "/" + skill.ranks).withStyle(s -> s.withBold(false).withColor(0xA79CBC))) : title);
        MutableComponent where = skill.side() != 0 ? skill.branch.way(skill.side()).copy() : skill.slot == Skill.BRIDGE ? text("bridge", skill.branch.title(), skill.branch.next(1).title()) : skill.slot == Skill.BEYOND ? text("beyond") : null;
        if (where != null) lines.add(where.withStyle(s -> s.withColor(mix(skill.branch.color, 0x8C84A0, 0.45F)).withItalic(true)));
        if (rank > 0) lines.add(text("now").withStyle(ChatFormatting.GOLD).append(skill.describe(rank).withStyle(ChatFormatting.WHITE)));
        if (rank < skill.ranks) lines.add((rank > 0 ? text("next").withStyle(ChatFormatting.GREEN) : Component.empty()).append(skill.describe(rank + 1).withStyle(rank > 0 ? ChatFormatting.GRAY : ChatFormatting.WHITE)));
        if (rank == skill.ranks) lines.add(text("complete").withStyle(ChatFormatting.GOLD));
        else if (!this.data.reached(skill)) {
            if (skill.isCapstone() && this.data.spent(skill.branch) < Skill.CAPSTONE_POINTS)
                lines.add(text("needs_points", Skill.CAPSTONE_POINTS, skill.branch.title(), this.data.spent(skill.branch)).withStyle(ChatFormatting.RED));
            if (skill.needs().stream().noneMatch(s -> this.data.rank(s) > 0)) {
                MutableComponent names = Component.empty();
                for (Skill need : skill.needs()) names.append(names.getSiblings().isEmpty() ? Component.empty() : text("or")).append(need.title());
                lines.add(text("needs", names).withStyle(ChatFormatting.RED));
            }
        } else lines.add(text(skill.cost == 1 ? "cost_one" : "cost", skill.cost).withStyle(this.data.points() >= skill.cost ? ChatFormatting.GREEN : ChatFormatting.RED)
                .append(this.data.points() >= skill.cost ? text("click").withStyle(ChatFormatting.DARK_GREEN) : text("poor").withStyle(ChatFormatting.DARK_RED)));
        return this.wrap(lines);
    }

    /** How a branch learns: what to do, and what it is worth. */
    private List<FormattedCharSequence> describe(Branch branch) {
        List<Component> lines = new ArrayList<>();
        lines.add(branch.title().copy().withStyle(s -> s.withColor(branch.color).withBold(true)).append(Component.literal("  " + this.data.spent(branch) + "/" + branch.cost()).withStyle(s -> s.withBold(false).withColor(0xA79CBC))));
        lines.add(text("branch." + branch.id()).withStyle(ChatFormatting.WHITE));
        lines.add(text("ways", branch.way(-1), branch.way(1)).withStyle(s -> s.withColor(mix(branch.color, 0xFFFFFF, 0.4F))));
        if (this.open.containsKey(branch)) lines.add(text("open", this.open.get(branch)).withStyle(ChatFormatting.GREEN));
        // one after the other: a line for each would not fit in a small window
        MutableComponent learns = text("learns").withStyle(ChatFormatting.GOLD);
        for (Lesson lesson : Lesson.of(branch)) learns.append(Component.literal(" · ").withColor(branch.color)).append(lesson.hint().withStyle(ChatFormatting.GRAY));
        lines.add(learns);
        return this.wrap(lines, 290);
    }

    private List<FormattedCharSequence> describeHub() {
        return this.wrap(List.of(this.title.copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), text("how").withStyle(ChatFormatting.WHITE), text("how.sources").withStyle(ChatFormatting.GRAY),
                text("how.limit", Math.round(Ways.MOST_GIVEN * 100), Math.round(Ways.MOST_TAKEN * 100)).withStyle(ChatFormatting.DARK_AQUA)));
    }

    private List<FormattedCharSequence> wrap(List<Component> lines) {
        return this.wrap(lines, 220);
    }

    private List<FormattedCharSequence> wrap(List<Component> lines, int width) {
        List<FormattedCharSequence> wrapped = new ArrayList<>();
        for (Component line : lines) wrapped.addAll(this.font.split(line, Math.min(width, this.width - 40)));
        return wrapped;
    }

    // ---- mouse and keys

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        this.dragged = false;
        if (this.find.isMouseOver(event.x(), event.y()) || this.only.isMouseOver(event.x(), event.y())) return super.mouseClicked(event, doubleClick);
        this.setFocused(null);
        this.pressed = event.isLeftMouse() ? this.at(event.x(), event.y()) : null;
        int row = this.row(event.x(), event.y());
        if (event.x() < SIDE && event.y() < 32) {
            // the emblem: the whole tree
            this.goalZoom = this.fit();
            this.goalX = this.goalY = 0;
            return true;
        }
        if (row >= 0) {
            double angle = this.angle(this.branches.get(row));
            // all of the branch, as large as it fits: it is as long as twelve units and as wide as eight
            double cos = Math.abs(Math.cos(angle)), sin = Math.abs(Math.sin(angle));
            this.goalZoom = (float) Math.clamp(Math.min((this.width - SIDE) / (cos * 13.4 + sin * 8), this.height / (sin * 12.2 + cos * 8)) / UNIT, Math.max(this.fit(), 0.42), 1.25);
            this.goalX = (float) (-Math.cos(angle) * 5.9 * UNIT);
            this.goalY = (float) (-Math.sin(angle) * 5.9 * UNIT);
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F, 0.25F));
            return true;
        }
        return super.mouseClicked(event, doubleClick) || event.x() >= SIDE;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (event.x() < SIDE && !this.dragged || this.find.isFocused()) return super.mouseDragged(event, dx, dy);
        this.dragged |= Math.abs(dx) + Math.abs(dy) > 0.5;
        float edge = REACH * UNIT;
        panX = this.goalX = Math.clamp(panX + (float) dx / zoom, -edge, edge);
        panY = this.goalY = Math.clamp(panY + (float) dy / zoom, -edge, edge);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (!this.dragged && this.pressed != null && event.isLeftMouse()) this.choose(this.pressed);
        this.pressed = null;
        this.dragged = false;
        return super.mouseReleased(event);
    }

    private void choose(Skill skill) {
        if (this.data.canBuy(skill)) ClientPacketDistributor.sendToServer(new Payloads.Buy(skill.id));
        else if (this.data.rank(skill) < skill.ranks) {
            this.refused = skill;
            this.shake = 8;
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASS, 0.7F, 0.35F));
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        float before = this.goalZoom;
        this.goalZoom = Math.clamp(before * (float) Math.pow(1.25, scrollY), MIN_ZOOM, MAX_ZOOM);
        // what is under the mouse stays there
        float px = (float) x - this.centerX(), py = (float) y - this.height / 2F;
        this.goalX += px / this.goalZoom - px / before;
        this.goalY += py / this.goalZoom - py / before;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.find.isFocused()) {
            if (event.isConfirmation()) this.onward();
            else if (event.isEscape()) {
                this.find.setValue("");
                this.setFocused(null);
            } else super.keyPressed(event);
            // letters belong to the box, also those that would close the screen
            return true;
        }
        if (event.isConfirmation() && this.searching()) {
            this.onward();
            return true;
        }
        if (ClientSkills.OPEN.matches(event) || this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
