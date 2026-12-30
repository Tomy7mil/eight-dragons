package dragonheroes.client;

import com.iafenvoy.iceandfire.element.DragonElement;
import com.iafenvoy.iceandfire.element.ElementEvents;
import com.iafenvoy.iceandfire.entity.DragonBaseEntity;
import com.iafenvoy.iceandfire.entity.HydraEntity;
import com.iafenvoy.iceandfire.entity.SeaSerpentEntity;
import dragonheroes.Chronicle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The Chronicle: chapters at the left, what each one has, and the page. */
public final class ChronicleScreen extends Screen implements com.iafenvoy.iceandfire.client.HubPage {
    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();
    private static final int ROW = 13, LIST = 122;
    /** each one beats the next */
    private static final List<String> WHEEL = List.of("wind", "ice", "water", "fire", "plant", "earth", "lightning");
    /** what those carry who are never seen without it */
    private static final Map<String, String> ARMED = Map.of("foe.skeleton", "minecraft:bow", "foe.stray", "minecraft:bow", "foe.bogged", "minecraft:bow", "foe.pillager", "minecraft:crossbow", "foe.wither_skeleton", "minecraft:stone_sword", "foe.piglin_brute", "minecraft:golden_axe",
            "foe.drowned", "minecraft:trident");
    private static String chapter = "path", shown = "";
    private static int scroll;
    /** the same creature stays while the page is open */
    private final Map<String, LivingEntity> creatures = new HashMap<>();
    private final java.util.Set<String> broken = new java.util.HashSet<>();
    private final Map<String, ItemStack> icons = new HashMap<>();
    @Nullable
    private final Screen back;
    private Chronicle.Book book = new Chronicle.Book(List.of(), Map.of());
    private int left, top, wide, high, age;
    private final TalePage tale = new TalePage(this::rebuildWidgets);

    public ChronicleScreen(@Nullable Screen back) {
        super(Ui.text("chronicle"));
        this.back = back;
        TalePage.open();
    }

    @Override
    public String hub() {
        return "chronicle";
    }

    private static final String DIARY = "diary";

    /** The page with all that has been told. */
    private static boolean diary() {
        return chapter.equals(DIARY);
    }

    private static boolean story() {
        return chapter.equals(Chronicle.STORY);
    }

    /** Something new has come in. */
    void again() {
        this.rebuildWidgets();
    }

    private Chronicle.Chapter now() {
        return Chronicle.chapters().stream().filter(c -> c.id().equals(chapter)).findFirst().orElse(Chronicle.chapters().getFirst());
    }

    private Chronicle.Entry page() {
        List<Chronicle.Entry> all = this.now().entries();
        return all.stream().filter(e -> e.id().equals(shown)).findFirst().orElse(all.getFirst());
    }

    private ItemStack icon(String id) {
        return this.icons.computeIfAbsent(id, i -> dragonheroes.Growth.thing(i));
    }

    private void go(Chronicle.Entry entry) {
        chapter = entry.chapter();
        shown = entry.id();
        int at = this.now().entries().indexOf(entry), rows = this.rows();
        if (at < scroll || at >= scroll + rows) scroll = Math.max(0, Math.min(at - rows / 2, this.now().entries().size() - rows));
        this.rebuildWidgets();
    }

    private int rows() {
        return (this.high - 52) / ROW;
    }

    @Override
    protected void init() {
        this.book = Chronicle.of(this.minecraft.player);
        this.wide = Math.min(this.width - 10, 460);
        this.high = Math.min(this.height - Hub.HIGH - 5, 290);
        this.left = (this.width - this.wide) / 2;
        this.top = Math.max(Hub.HIGH + 2, (this.height - this.high) / 2);
        List<Chronicle.Chapter> chapters = Chronicle.chapters();
        int step = Math.min(24, (this.high - 24) / (chapters.size() + 1));
        for (int i = 0; i < chapters.size(); i++) {
            Chronicle.Chapter c = chapters.get(i);
            this.addRenderableWidget(new Press(this.left + 11, this.top + 14 + i * step, 21, Math.min(21, step), c.title(), () -> {
                chapter = c.id();
                shown = "";
                scroll = 0;
                this.rebuildWidgets();
            }, (g, self, hover) -> {
                boolean on = !diary() && c.id().equals(this.now().id());
                Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), on || hover);
                g.fakeItem(this.icon(c.icon()), self.getX() + 3, self.getY() + (self.getHeight() - 16) / 2);
                if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(c.title().withColor(Ui.GOLD & 0xFFFFFF), c.id().equals(Chronicle.STORY) ? dragonheroes.tale.Story.gui("question").withColor(0x9A9082) : Ui.text("chronicle.count", this.known(c), c.entries().size()).withColor(0x9A9082)), g.mouseX(), g.mouseY());
            }));
        }
        this.addRenderableWidget(new Press(this.left + 11, this.top + 14 + chapters.size() * step, 21, Math.min(21, step), Ui.text("diary"), () -> {
            chapter = DIARY;
            scroll = 0;
            this.rebuildWidgets();
        }, (g, self, hover) -> {
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), diary() || hover);
            g.fakeItem(this.icon("minecraft:paper"), self.getX() + 3, self.getY() + (self.getHeight() - 16) / 2);
            if (hover) g.setTooltipForNextFrame(this.font, Ui.tooltip(Ui.text("diary").withColor(Ui.GOLD & 0xFFFFFF), Ui.text("diary.what").withColor(0x9A9082)), g.mouseX(), g.mouseY());
        }));
        if (diary()) return;
        if (story()) {
            this.tale.init(this.left, this.top, this.wide, this.high, this::addRenderableWidget);
            return;
        }
        List<Chronicle.Entry> all = this.now().entries();
        int rows = this.rows();
        scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - rows));
        Chronicle.Entry page = this.page();
        for (int i = scroll; i < Math.min(all.size(), scroll + rows); i++) {
            Chronicle.Entry e = all.get(i);
            this.addRenderableWidget(new Press(this.left + 38, this.top + 38 + (i - scroll) * ROW, LIST, ROW, e.title(), () -> this.go(e), (g, self, hover) -> {
                boolean known = this.book.knows(e), on = e == page;
                if (on || hover) g.fill(self.getX(), self.getY(), self.getX() + LIST, self.getY() + ROW, on ? 0x50FFC848 : 0x28FFD890);
                g.pose().pushMatrix();
                g.pose().translate(self.getX() + 2, self.getY() + 1.5F);
                g.pose().scale(0.62F, 0.62F);
                if (known) g.fakeItem(this.icon(e.icon()), 0, 0);
                g.pose().popMatrix();
                float scale = Math.min(Ui.SMALL, (LIST - 27F) / this.font.width(e.title()));
                Ui.scaled(g, e.title().getVisualOrderText(), self.getX() + 15, self.getY() + 4 + (Ui.SMALL - scale) * 4, scale, known ? on ? 0xFFFFF0C8 : Ui.PALE : 0xFF7A7064);
            }));
        }
        // what it speaks of
        if (this.book.knows(page)) {
            int x = this.pageX(), y = this.top + this.high - 27, w = this.pageW(), n = (int) page.links().stream().filter(l -> Chronicle.entry(l) != null).count();
            int i = 0, each = n == 0 ? 0 : Math.min(84, (w - (n - 1) * 3) / n);
            for (String link : page.links()) {
                Chronicle.Entry to = Chronicle.entry(link);
                if (to == null) continue;
                this.addRenderableWidget(new Press(x + i++ * (each + 3), y, each, 15, to.title(), () -> this.go(to)));
            }
        }
    }

    private int known(Chronicle.Chapter c) {
        return (int) c.entries().stream().filter(this.book::knows).count();
    }

    private int pageX() {
        return this.left + 38 + LIST + 12;
    }

    private int pageW() {
        return this.left + this.wide - 15 - this.pageX();
    }

    @Nullable
    private LivingEntity creature(Chronicle.Entry entry) {
        if (entry.entity() == null || this.broken.contains(entry.id())) return null;
        return this.creatures.computeIfAbsent(entry.id(), _ -> {
            try {
                var type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(entry.entity()));
                if (!(type.create(this.minecraft.level, new net.minecraft.world.entity.EntitySpawnRequest(EntitySpawnReason.LOAD, true)) instanceof LivingEntity e)) return null;
                // what it holds is drawn with the number of the creature, that only the world gives
                e.setId(-1000 - this.creatures.size());
                String armed = ARMED.get(entry.id());
                if (armed != null) e.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, this.icon(armed));
                if (e instanceof DragonBaseEntity dragon) dragon.setAgeInTicks(24000 * 80);
                return e;
            } catch (RuntimeException e) {
                LOG.warn("No figure of {}", entry.entity(), e);
                return null;
            }
        });
    }

    @Override
    public void tick() {
        this.age++;
        Chronicle.Book now = Chronicle.of(this.minecraft.player);
        if (now != this.book || story() && this.tale.changed()) this.rebuildWidgets();
        for (LivingEntity e : this.creatures.values()) if (e != null) e.tickCount++;
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.left, this.top, this.wide, this.high, false);
        if (diary()) {
            this.told(g);
            return;
        }
        if (story()) {
            this.tale.draw(g);
            return;
        }
        Chronicle.Chapter c = this.now();
        Ui.title(g, c.title(), this.left + 38 + LIST / 2F, this.top + 12, 1.1F, Ui.GOLD);
        Ui.smallCentered(g, Ui.text("chronicle.count", this.known(c), c.entries().size()), this.left + 38 + LIST / 2F, this.top + 27, Ui.DIM);
        int rows = this.rows(), size = c.entries().size();
        if (size > rows) {
            int x = this.left + 38 + LIST + 3, y = this.top + 38, h = rows * ROW;
            g.fill(x, y, x + 2, y + h, 0xFF2A241C);
            g.fill(x, y + h * scroll / size, x + 2, y + h * (scroll + rows) / size, 0xFFB08A48);
        }
        this.draw(g, this.page());
    }

    private void told(GuiGraphicsExtractor g) {
        int x = this.left + 42, w = this.left + this.wide - 18 - x, y = this.top + 40, bottom = this.top + this.high - 14;
        Ui.title(g, Ui.text("diary"), x + w / 2F, this.top + 12, 1.1F, Ui.GOLD);
        Ui.divider(g, x, this.top + 26, w);
        List<Quiet.Said> all = Quiet.diary();
        if (all.isEmpty()) Ui.smallCentered(g, Ui.text("diary.none"), x + w / 2F, y + 10, Ui.DIM);
        scroll = Math.clamp(scroll, 0, Math.max(0, all.size() - 1));
        for (int i = scroll; i < all.size(); i++) {
            Quiet.Said said = all.get(i);
            int lines = this.font.split(said.text(), Math.round((w - 16) / Ui.SMALL)).size(), tall = 10 + lines * 8 + 5;
            if (y + tall > bottom && i > scroll) break;
            g.pose().pushMatrix();
            g.pose().translate(x, y - 1);
            g.pose().scale(0.62F, 0.62F);
            g.fakeItem(this.icon(said.icon()), 0, 0);
            g.pose().popMatrix();
            if (said.head() != null) Ui.fittedLeft(g, said.head(), x + 14, y + 1, w - 50, Ui.GOLD);
            Ui.smallRight(g, Ui.text("diary.day", said.day()), x + w, y + 1, Ui.DIM);
            Ui.wrapped(g, said.text(), x + 14, y + 10, w - 16, Ui.PALE);
            y += tall;
        }
    }

    private void draw(GuiGraphicsExtractor g, Chronicle.Entry e) {
        int x = this.pageX(), w = this.pageW(), y = this.top + 14, bottom = this.top + this.high - 40;
        boolean known = this.book.knows(e), told = known;
        Ui.title(g, e.title(), x + w / 2F, y, 1.25F, told ? Ui.GOLD : 0xFF7A7064);
        Ui.divider(g, x, y + 14, w);
        y += 25;
        int room = w;
        LivingEntity creature = this.creature(e);
        if (creature != null) {
            int bw = Math.min(96, w * 2 / 5), bh = Math.min(112, bottom - y);
            room = w - bw - 8;
            int bx = x + room + 8;
            g.fill(bx, y, bx + bw, y + bh, 0x60000000);
            Ui.picture(g, Ui.HALO, bx, y + bh / 4, bw, bh * 3 / 4, known ? 0x50FFB850 : 0x30506080);
            g.outline(bx, y, bw, bh, 0xFF4A3A24);
            if (known && creature instanceof HydraEntity) {
                // its heads are drawn in a way that screens do not know
                g.pose().pushMatrix();
                g.pose().translate(bx + bw / 2F - 32, y + bh / 2F - 32);
                g.pose().scale(4, 4);
                g.fakeItem(this.icon(e.icon()), 0, 0);
                g.pose().popMatrix();
            } else if (known) this.show(g, creature, bx + 1, y + 1, bx + bw - 1, y + bh - 1);
            else Ui.title(g, Component.literal("?"), bx + bw / 2F, y + bh / 2F - 14, 3, 0xFF4A4036);
        }
        if (e.id().equals("wheel")) {
            int r = 40, cx = x + w - r - 14, cy = y + r + 14;
            room = w - 2 * r - 36;
            for (int i = 0; i < WHEEL.size(); i++) {
                double a = Math.PI * 2 * i / WHEEL.size() - Math.PI / 2, half = a + Math.PI / WHEEL.size();
                g.fakeItem(this.icon("dragon_grimoires:" + WHEEL.get(i) + "_gem"), (int) Math.round(cx + Math.cos(a) * r) - 8, (int) Math.round(cy + Math.sin(a) * r) - 8);
                g.pose().pushMatrix();
                g.pose().translate((float) (cx + Math.cos(half) * r), (float) (cy + Math.sin(half) * r));
                g.pose().rotate((float) (half + Math.PI / 2));
                Ui.picture(g, Ui.RIGHT, -4, -4, 8, 8, 0xFFFFFFFF);
                g.pose().popMatrix();
            }
            // the neutral one, in the middle
            g.fakeItem(this.icon("dragon_grimoires:arcane_gem"), cx - 8, cy - 14);
            Ui.smallCentered(g, Ui.text("chronicle.beats"), cx, cy + 8, Ui.DIM);
        }
        if (told && e.part("text") != null) y = Ui.wrapped(g, e.part("text"), x, y, room, Ui.PALE) + 5;
        else if (!told) y = Ui.wrapped(g, Ui.text(e.kills().isEmpty() ? "chronicle.hint.find" : "chronicle.hint.kill"), x, y, room, Ui.DIM) + 5;
        if (e.part("where") != null) {
            Ui.small(g, Ui.text("chronicle.where"), x, y, Ui.GOLD);
            y = Ui.wrapped(g, e.part("where"), x, y + 9, room, Ui.PALE) + 5;
        }
        DragonElement element = creature == null ? null : DragonElement.of(creature);
        if (element != null) {
            y = Ui.wrapped(g, Ui.text("chronicle.element", element.displayName()), x, y, room, Ui.DIM);
            y = (element.neutral() ? y : Ui.wrapped(g, Ui.text("chronicle.strong", ElementEvents.join(element.weaknesses())), x, y, room, Ui.DIM)) + 5;
        }
        if (told && e.part("tip") != null && !(e.entity() != null && element != null && !element.neutral())) y = Ui.wrapped(g, Component.literal("» ").append(e.part("tip")), x, y, room, 0xFFFFE08A) + 5;
        int kills = this.book.kills().getOrDefault(e.id(), 0);
        if (kills > 0) y = Ui.wrapped(g, Ui.text("chronicle.killed", kills), x, y, room, Ui.GOOD) + 2;
        if (known && !e.tiers().isEmpty()) {
            int tier = dragonheroes.Bestiary.tier(e, kills);
            for (int i = 0; i < dragonheroes.Bestiary.MOST; i++) Ui.picture(g, Ui.RUNE, x + i * 11, y, 10, 10, i < tier ? 0xFFFFFFFF : 0xFF4A4238);
            y += 13;
            if (tier > 0) y = Ui.wrapped(g, Ui.text("bestiary.now", new String[]{"", "I", "II", "III", "IV"}[tier], Math.round(tier * dragonheroes.Bestiary.GIVEN * 100), Math.round(tier * dragonheroes.Bestiary.TAKEN * 100)), x, y, room, 0xFFFFE08A);
            y = Ui.wrapped(g, tier >= dragonheroes.Bestiary.MOST ? Ui.text("bestiary.best") : Ui.text("bestiary.next", e.tiers().get(tier) - kills), x, y, room, Ui.DIM) + 2;
        }
        if (!known && e.runes() > 0) Ui.small(g, Ui.text("chronicle.reward", e.runes()), x, y, 0xFF9AE0A8);
        if (told && e.links().stream().anyMatch(l -> Chronicle.entry(l) != null)) Ui.small(g, Ui.text("chronicle.see"), x, this.top + this.high - 36, Ui.DIM);
    }

    private void show(GuiGraphicsExtractor g, LivingEntity e, int x0, int y0, int x1, int y1) {
        try {
            // it looks at the reader, and a little to both sides
            float turn = 180 + 22 + net.minecraft.util.Mth.sin((this.age + g.partialTicks()) * 0.03F) * 32;
            e.yBodyRot = e.yBodyRotO = e.yHeadRot = e.yHeadRotO = turn;
            e.setYRot(turn);
            e.yRotO = turn;
            EntityRenderState state = this.minecraft.getEntityRenderDispatcher().getRenderer(e).createRenderState(e, g.partialTicks());
            state.shadowPieces.clear();
            state.outlineColor = 0;
            state.nameTag = null;
            state.lightCoords = 0xF000F0;
            float h = Math.max(0.4F, e.getBbHeight()), w = Math.max(0.4F, e.getBbWidth());
            if (e instanceof DragonBaseEntity dragon) {
                h = dragon.getRenderSize() * 0.36F;
                w = dragon.getRenderSize() * 0.62F;
            }
            // much longer than the box that it takes
            if (e instanceof SeaSerpentEntity) {
                h = 1.3F * serpent(e);
                w = 2.2F * serpent(e);
            }
            float size = Math.min((y1 - y0) * 0.72F / h, (x1 - x0) * 0.62F / w);
            Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI), tilt = new Quaternionf().rotateX(0.16F);
            rotation.mul(tilt);
            g.entity(state, size, new Vector3f(0, h / 2, 0), rotation, tilt, x0, y0, x1, y1);
        } catch (RuntimeException broken) {
            LOG.warn("No figure of {}", this.page().entity(), broken);
            this.broken.add(this.page().id());
        }
    }

    private static float serpent(LivingEntity e) {
        return Math.max(0.5F, ((SeaSerpentEntity) e).getSeaSerpentScale());
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (diary()) {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, Quiet.diary().size() - 1));
            return true;
        }
        if (story()) return this.tale.scrolled(x, y, scrollY);
        int most = Math.max(0, this.now().entries().size() - this.rows()), to = Math.clamp(scroll - (int) Math.signum(scrollY) * 2, 0, most);
        if (to == scroll) return false;
        scroll = to;
        this.rebuildWidgets();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.back);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (ClientHeroes.CHRONICLE.matches(event) || this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
