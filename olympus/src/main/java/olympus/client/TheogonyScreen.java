package olympus.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import olympus.Olympus;
import olympus.block.AltarBlockEntity;
import olympus.block.Masonry;
import olympus.boss.BossKind;
import olympus.boss.Defeated;
import olympus.item.Gift;
import olympus.item.Treasure;
import olympus.rig.Animator;
import olympus.rig.Rig;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The Theogony, and the Edda for the gods of the North: a cover with the medals of all bosses, and for each of them its living image, its story, how it fights and its song. */
public class TheogonyScreen extends Screen {
    private static final Identifier THEOGONY = Olympus.id("textures/gui/theogony.png"), EDDA = Olympus.id("textures/gui/edda.png");
    private static final int WIDTH = 400, HEIGHT = 236, PAGE = 164, LEFT = 22, RIGHT = 214, INK = 0xFF3A2414, FADED = 0xFF8A6844, RED = 0xFF8E2A1C;
    private static final List<String> QUIET = List.of("idle", "walk", "sleep", "death", "stun", "hurt", "fly");

    private enum Tab {STORY, FIGHT, SONG}

    private static final Map<BossKind, List<ItemStack>> SONGS = new EnumMap<>(BossKind.class);
    private static Tab tab = Tab.STORY;

    private final boolean north;
    private final Identifier book;
    /** the ones that this book tells about */
    private final List<BossKind> told;
    /** nothing for the index */
    @Nullable
    private BossKind kind;
    private Animator animator = new Animator();
    private int age, x, y;
    private float turn = 0.45F, tilt = 0.08F;
    private boolean turning;
    private ItemStack pointed = ItemStack.EMPTY;

    public TheogonyScreen(@Nullable BossKind kind, boolean north) {
        super(Component.translatable("item.olympus_wrath." + (north ? "edda" : "theogony")));
        this.kind = kind;
        this.north = north;
        this.book = north ? EDDA : THEOGONY;
        this.told = java.util.Arrays.stream(BossKind.values()).filter(k -> k.north() == north).toList();
    }

    private static MutableComponent text(String key, Object... values) {
        return Component.translatable("book.olympus_wrath." + key, values);
    }

    @Override
    protected void init() {
        this.x = (this.width - WIDTH) / 2;
        this.y = (this.height - HEIGHT) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        this.age++;
        this.animator.tick(1, 0, 1);
        if (this.kind != null && !this.turning) this.turn += 0.006F;
    }

    private void open(@Nullable BossKind kind) {
        if (this.kind == kind) return;
        this.kind = kind;
        this.animator = new Animator();
        this.turn = 0.45F;
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1, 0.6F));
    }

    private void turnPage(int by) {
        int n = this.told.size() + 1, now = this.kind == null ? 0 : this.told.indexOf(this.kind) + 1, next = Math.floorMod(now + by, n);
        this.open(next == 0 ? null : this.told.get(next - 1));
    }

    // ---- input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int mx = (int) event.x() - this.x, my = (int) event.y() - this.y;
        if (super.mouseClicked(event, twice)) return true;
        if (this.kind == null) {
            for (BossKind k : this.told) if (in(mx, my, medalX(k), medalY(k), 34, 34)) {
                this.open(k);
                return true;
            }
        } else {
            for (Tab t : Tab.values()) if (in(mx, my, 382, 26 + t.ordinal() * 30, 32, 26)) {
                if (tab != t) this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.6F));
                tab = t;
                return true;
            }
            if (in(mx, my, -10, 26, 28, 26)) {
                this.open(null);
                return true;
            }
            if (in(mx, my, LEFT, 40, PAGE, 122)) {
                this.turning = true;
                return true;
            }
        }
        if (in(mx, my, 18, 208, 24, 16)) this.turnPage(-1);
        else if (in(mx, my, 358, 208, 24, 16)) this.turnPage(1);
        else return false;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.turning) return super.mouseDragged(event, dx, dy);
        this.turn += (float) dx * 0.02F;
        this.tilt = Math.clamp(this.tilt + (float) dy * 0.01F, -0.5F, 0.8F);
        return true;
    }

    /** letting go without having moved it asks for one of its attacks */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.turning && this.kind != null && this.animator.move == null) {
            Rig rig = Rig.get(this.kind.id());
            List<Rig.Move> moves = rig.names.stream().filter(n -> !QUIET.contains(n)).map(rig::move).filter(m -> !m.loop && !m.hold).toList();
            if (!moves.isEmpty()) this.animator.play(moves.get(this.minecraft.level.getRandom().nextInt(moves.size())));
        }
        this.turning = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        this.turnPage(sy > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isLeft() || event.isRight()) {
            this.turnPage(event.isLeft() ? -1 : 1);
            return true;
        }
        return super.keyPressed(event);
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** four in a row, or two when they are few */
    private int medalX(BossKind k) {
        int i = this.told.indexOf(k);
        return this.told.size() > 8 ? RIGHT + 6 + i % 4 * 40 : RIGHT + 36 + i % 2 * 58;
    }

    private int medalY(BossKind k) {
        int i = this.told.indexOf(k);
        return this.told.size() > 8 ? 30 + i / 4 * 42 : 52 + i / 2 * 66;
    }

    // ---- drawing

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        super.extractRenderState(g);
        int mouseX = g.mouseX(), mouseY = g.mouseY();
        float partial = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        int mx = mouseX - this.x, my = mouseY - this.y;
        this.pointed = ItemStack.EMPTY;
        if (this.kind != null) for (Tab t : Tab.values()) {
            boolean open = tab == t;
            g.blit(GuiPipeline.TEXTURED, this.book, this.x + (open ? 384 : 379), this.y + 26 + t.ordinal() * 30, 402, 28 + t.ordinal() * 28, 34, 26, 512, 256);
        }
        g.blit(GuiPipeline.TEXTURED, this.book, this.x, this.y, 0, 0, WIDTH, HEIGHT, 512, 256);
        g.blit(GuiPipeline.TEXTURED, this.book, this.x + 18, this.y + 208, 402, in(mx, my, 18, 208, 24, 16) ? 130 : 112, 24, 16, 512, 256);
        g.blit(GuiPipeline.TEXTURED, this.book, this.x + 358, this.y + 208, 428, in(mx, my, 358, 208, 24, 16) ? 130 : 112, 24, 16, 512, 256);
        if (this.kind == null) this.index(g, mx, my);
        else this.page(g, mx, my, partial);
        if (!this.pointed.isEmpty()) g.setTooltipForNextFrame(this.font, this.pointed, mouseX, mouseY);
    }

    private void centered(GuiGraphicsExtractor g, Component text, int cx, int y, int color) {
        g.text(this.font, text, this.x + cx - this.font.width(text) / 2, this.y + y, color, false);
    }

    /** @return the line after the last one */
    private int paragraph(GuiGraphicsExtractor g, Component text, int x, int y, int color) {
        for (FormattedCharSequence line : this.font.split(text, PAGE)) {
            g.text(this.font, line, this.x + x, this.y + y, color, false);
            y += 9;
        }
        return y;
    }

    private void rule(GuiGraphicsExtractor g, int x, int y) {
        g.blit(GuiPipeline.TEXTURED, this.book, this.x + x, this.y + y, 0, 240, PAGE, 9, 512, 256);
    }

    private void item(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int mx, int my) {
        g.item(stack, this.x + x, this.y + y);
        if (stack.getCount() > 1) g.itemDecorations(this.font, stack, this.x + x, this.y + y);
        if (in(mx, my, x, y, 16, 16)) this.pointed = stack;
    }

    private void index(GuiGraphicsExtractor g, int mx, int my) {
        int cx = LEFT + PAGE / 2;
        this.centered(g, this.title.copy().withStyle(ChatFormatting.BOLD), cx, 18, RED);
        this.rule(g, LEFT, 30);
        this.paragraph(g, text(this.north ? "edda.intro" : "intro"), LEFT, 44, INK);
        int beaten = Defeated.total(this.minecraft.player, this.north);
        this.centered(g, text("beaten", beaten, this.told.size()), RIGHT + PAGE / 2, 16, RED);
        for (BossKind k : this.told) {
            int x = medalX(k), y = medalY(k);
            boolean done = Defeated.count(this.minecraft.player, k) > 0, over = in(mx, my, x, y, 34, 34);
            g.blit(GuiPipeline.TEXTURED, this.book, this.x + x, this.y + y, done ? 438 : 402, 150, 34, 34, 512, 256);
            var pose = g.pose();
            pose.pushMatrix();
            float size = over ? 1.7F : 1.45F;
            pose.translate(this.x + x + 17, this.y + y + 16);
            pose.scale(size, size);
            g.item(new ItemStack(Masonry.TROPHIES.get(k)), -8, -8);
            pose.popMatrix();
            if (!done && !over) g.blit(GuiPipeline.TEXTURED, this.book, this.x + x, this.y + y, 474, 150, 34, 34, 512, 256);
            if (over) this.centered(g, k.title(), RIGHT + PAGE / 2, 198, INK);
        }
    }

    private void page(GuiGraphicsExtractor g, int mx, int my, float partial) {
        BossKind k = this.kind;
        g.blit(GuiPipeline.TEXTURED, this.book, this.x - 5, this.y + 26, 438, 28, 28, 26, 512, 256);
        if (in(mx, my, -10, 26, 28, 26)) g.setTooltipForNextFrame(this.font, text("index"), mx + this.x, my + this.y);
        for (Tab t : Tab.values()) if (in(mx, my, 390, 26 + t.ordinal() * 30, 28, 26)) g.setTooltipForNextFrame(this.font, text("tab." + t.name().toLowerCase(java.util.Locale.ROOT)), mx + this.x, my + this.y);
        int cx = LEFT + PAGE / 2;
        this.centered(g, k.title().withStyle(ChatFormatting.BOLD), cx, 16, RED);
        this.centered(g, text(k.id() + ".epithet").withStyle(ChatFormatting.ITALIC), cx, 27, FADED);
        this.portrait(g, partial);
        int times = Defeated.count(this.minecraft.player, k);
        this.rule(g, LEFT, 164);
        g.text(this.font, text("tier." + k.tier), this.x + LEFT, this.y + 176, INK, false);
        Component element = text("element." + (k.theme.element == null ? "divine" : k.theme.element.id()));
        g.text(this.font, element, this.x + LEFT, this.y + 187, 0xFF000000 | Painter.mix(k.theme.color, 0x201008, 0.45F), false);
        Component life = text("health", (int) k.health);
        g.text(this.font, life, this.x + LEFT + PAGE - this.font.width(life), this.y + 176, RED, false);
        Component done = times > 0 ? text("times", times) : text("unbeaten");
        g.text(this.font, done, this.x + LEFT + PAGE - this.font.width(done), this.y + 187, times > 0 ? 0xFF4A7A1E : FADED, false);
        this.centered(g, Component.literal(String.valueOf(this.told.indexOf(k) + 1)), cx, 212, FADED);
        switch (tab) {
            case STORY -> {
                this.heading(g, "tab.story");
                int y = this.paragraph(g, text(k.id() + ".story"), RIGHT, 40, INK);
                g.text(this.font, text("where").withStyle(ChatFormatting.BOLD), this.x + RIGHT, this.y + y + 6, RED, false);
                this.paragraph(g, text(k.id() + ".where"), RIGHT, y + 17, INK);
            }
            case FIGHT -> {
                this.heading(g, "tab.fight");
                this.paragraph(g, text(k.id() + ".fight"), RIGHT, 40, INK);
            }
            default -> this.song(g, mx, my);
        }
    }

    private void heading(GuiGraphicsExtractor g, String key) {
        this.centered(g, text(key).withStyle(ChatFormatting.BOLD), RIGHT + PAGE / 2, 16, RED);
        this.rule(g, RIGHT, 27);
    }

    private void portrait(GuiGraphicsExtractor g, float partial) {
        BossKind k = this.kind;
        g.blit(GuiPipeline.TEXTURED, this.book, this.x + LEFT + 32, this.y + 142, 402, 188, 100, 24, 512, 256, 0xFF000000 | Painter.mix(k.theme.color, 0xFFFFFF, 0.3F));
        RigModel.State state = new RigModel.State();
        state.rig = Rig.get(k.id());
        state.entityType = k.type.get();
        state.ageInTicks = this.age + partial;
        state.boundingBoxHeight = k.height;
        state.boundingBoxWidth = k.width;
        state.yaw = 180;
        state.pose = RigModel.pose(state.rig, this.animator, this.age + partial, partial, 0, 0, 0);
        Quaternionf tilt = new Quaternionf().rotateX(this.tilt), look = new Quaternionf().rotateZ(Mth.PI).mul(tilt).mul(new Quaternionf().rotateY(this.turn));
        g.entity(state, 88 / Math.max(k.height * 1.12F, k.width * 1.35F), new Vector3f(0, k.height * 0.52F, 0), look, tilt, this.x + LEFT - 4, this.y + 38, this.x + LEFT + PAGE + 4, this.y + 164);
    }

    private void song(GuiGraphicsExtractor g, int mx, int my) {
        BossKind k = this.kind;
        this.heading(g, "tab.song");
        List<ItemStack> grid = SONGS.computeIfAbsent(k, TheogonyScreen::recipe);
        for (int i = 0; i < 9; i++) {
            int x = RIGHT + 8 + i % 3 * 19, y = 42 + i / 3 * 19;
            g.blit(GuiPipeline.TEXTURED, this.book, this.x + x - 1, this.y + y - 1, 402, 214, 18, 18, 512, 256);
            if (!grid.get(i).isEmpty()) this.item(g, grid.get(i), x, y, mx, my);
        }
        g.blit(GuiPipeline.TEXTURED, this.book, this.x + RIGHT + 72, this.y + 63, 422, 216, 24, 14, 512, 256);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(this.x + RIGHT + 106, this.y + 53);
        pose.scale(2, 2);
        ItemStack tome = new ItemStack(Treasure.TOMES.get(k).get());
        g.item(tome, 0, 0);
        pose.popMatrix();
        if (in(mx, my, RIGHT + 106, 53, 32, 32)) this.pointed = tome;
        int y = this.paragraph(g, text("ritual", k.title()), RIGHT, 104, INK) + 4;
        this.item(g, new ItemStack(Masonry.get("altar_of_the_gods")), RIGHT, y, mx, my);
        this.item(g, tome, RIGHT + 20, y, mx, my);
        this.item(g, new ItemStack(Treasure.OBOL.get(), AltarBlockEntity.price(k)), RIGHT + 40, y, mx, my);
        y += 22;
        g.text(this.font, text("gifts").withStyle(ChatFormatting.BOLD), this.x + RIGHT, this.y + y, RED, false);
        List<ItemStack> gifts = new ArrayList<>();
        for (Gift gift : Gift.values()) if (gift.boss == k) gifts.add(new ItemStack(Treasure.GIFTS.get(gift).get()));
        gifts.add(new ItemStack(Masonry.TROPHIES.get(k)));
        if (k.tier > 1) gifts.add(new ItemStack(Treasure.ICHOR.get()));
        for (int i = 0; i < gifts.size(); i++) this.item(g, gifts.get(i), RIGHT + i * 20, y + 11, mx, my);
    }

    /** The recipe is read from the mod itself, because a server does not send its recipes. */
    private static List<ItemStack> recipe(BossKind kind) {
        List<ItemStack> grid = new ArrayList<>();
        try (InputStream in = Olympus.class.getResourceAsStream("/data/olympus_wrath/recipe/song_of_" + kind.id() + ".json")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), key = json.getAsJsonObject("key");
            for (var row : json.getAsJsonArray("pattern")) for (char c : row.getAsString().toCharArray())
                grid.add(c == ' ' ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(key.get(String.valueOf(c)).getAsString())).orElse(Items.BARRIER)));
        } catch (Exception e) {
            while (grid.size() < 9) grid.add(ItemStack.EMPTY);
        }
        return grid;
    }
}
