package dragonrealms.map.client;

import dragonheroes.client.Press;
import dragonheroes.client.TaleHud;
import dragonheroes.client.Ui;
import dragonrealms.DragonRealms;
import dragonrealms.accord.Chart;
import dragonrealms.accord.client.ChartClient;
import dragonrealms.crime.Errand;
import dragonrealms.crime.Errands;
import dragonrealms.crime.client.MapKey;
import dragonrealms.crime.client.Paths;
import dragonrealms.map.MapNet;
import dragonrealms.map.Pins;
import dragonrealms.map.Survey;
import dragonrealms.realm.Kind;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The map of the world: what one has seen of it, drawn by hand, what has been found, and what one marks oneself. */
public final class MapScreen extends Screen implements com.iafenvoy.iceandfire.client.HubPage {
    private static final int INK = 0xFF3A2616, SIDE = 132, OUT = 0xFF8A1E10;
    private static final String OVERWORLD = "minecraft:overworld", NETHER = "minecraft:the_nether", END = "minecraft:the_end";

    private enum Sort {
        GOAL, PIN, PLACE, GATE, STONE, BED, SIGHT
    }

    /** Something on the map. @param pale it is only hearsay, or an echo of another world */
    private record Thing(Sort sort, double x, double y, double z, Identifier icon, int size, Component name, Component about, boolean pale, Pins.@Nullable Pin pin) {
        boolean same(@Nullable Thing o) {
            return o != null && o.sort == this.sort && o.x == this.x && o.z == this.z;
        }
    }

    /** where one looked at last, by world */
    private static final Map<String, Double> SCALES = new HashMap<>();
    private static boolean marks, echoes = true;

    private String world = MapData.here();
    private final Canvas canvas = new Canvas(0.35, 48);
    private int left, top, wide, high, age, scroll, most;
    private boolean placed, moved;
    private List<Thing> things = List.of();
    private List<Thing> rows = List.of();
    private List<Chart.Spot> spots = List.of();
    @Nullable
    private Thing chosen;
    /** the mark that is being written */
    private Pins.@Nullable Pin draft;
    @Nullable
    private EditBox box;
    private boolean here, fresh;

    public MapScreen() {
        super(Tabs.text("title"));
    }

    /** Opens it with a new mark where the player stands. */
    public MapScreen markHere() {
        this.here = true;
        return this;
    }

    private static Identifier art(String name) {
        return DragonRealms.id("textures/gui/map/" + name + ".png");
    }

    public static Identifier house(int kind) {
        return DragonRealms.id("textures/gui/accord/" + Kind.values()[kind % Kind.values().length].id() + ".png");
    }

    // ---- news

    void hear(MapNet.Overview now) {
        if (now.world().equals(this.world)) {
            boolean worlds = this.minecraft != null && this.children().isEmpty();
            this.gather();
            if (worlds || now.worlds().size() > 1 && this.width > 0) this.refresh();
        }
    }

    public void places(Chart chart) {
        this.spots = chart.spots();
        this.gather();
    }

    /** All that has a place on this map. */
    private void gather() {
        if (this.minecraft == null || this.minecraft.player == null) return;
        List<Thing> all = new ArrayList<>();
        boolean over = this.world.equals(OVERWORLD), nether = this.world.equals(NETHER);
        if (over || nether && echoes) for (Chart.Spot s : this.spots) {
            Component kind = Component.translatable("law." + DragonRealms.ID + ".kind." + Kind.values()[s.kind() % Kind.values().length].id());
            double by = nether ? 8 : 1;
            all.add(new Thing(Sort.PLACE, s.x() / by, s.y(), s.z() / by, house(s.kind()), size(s.kind()), Component.literal(s.name()), nether ? Tabs.text("echo", kind) : s.met() ? kind : Tabs.text("hearsay", kind), nether || !s.met(), null));
        }
        MapNet.Overview now = MapData.of(this.world).now;
        if (now != null) {
            for (Survey.Sight s : now.sights()) all.add(new Thing(Sort.SIGHT, s.at().getX(), s.at().getY(), s.at().getZ(), sign(s.what()), 15, name(s.what()), Tabs.text("found"), false, null));
            for (Survey.Gate gate : now.gates()) {
                if (!gate.kind().isEmpty()) {
                    BlockPos out = gate.at();
                    all.add(new Thing(Sort.GATE, out.getX() + 0.5, out.getY(), out.getZ() + 0.5, art("sign/portal_" + gate.kind()), 16, Tabs.text("gate." + gate.kind() + (over ? ".down" : ".up")), gate.to().map(t -> (Component) Tabs.text("gate.to", t.getX(), t.getZ())).orElse(Tabs.text("gate.never")), false, null));
                    continue;
                }
                BlockPos at = gate.at(), to = gate.to().orElse(over ? new BlockPos(Math.floorDiv(at.getX(), 8), 0, Math.floorDiv(at.getZ(), 8)) : new BlockPos(at.getX() * 8, 0, at.getZ() * 8));
                Component where = Tabs.text(gate.to().isPresent() ? "gate.to" : "gate.would", to.getX(), to.getZ());
                // whoever is down there wants to know next to what one comes out
                if (nether) for (Chart.Spot s : this.spots) if (Math.hypot(s.x() - to.getX(), s.z() - to.getZ()) < 260) where = Component.empty().append(where).append(" · ").append(Tabs.text("gate.near", s.name()));
                all.add(new Thing(Sort.GATE, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, art("sign/portal"), 15, Tabs.text(over ? "gate.down" : "gate.up"), where, false, null));
            }
            for (MapNet.Stone s : now.stones()) all.add(new Thing(Sort.STONE, s.at().getX() + 0.5, s.at().getY(), s.at().getZ() + 0.5, art("sign/tomb"), 15, Tabs.text(s.mine() ? "tomb.mine" : "tomb", s.name()), Tabs.text("tomb.about"), false, null));
            now.bed().ifPresent(b -> all.add(new Thing(Sort.BED, b.getX() + 0.5, b.getY(), b.getZ() + 0.5, art("sign/bed"), 14, Tabs.text("bed"), Tabs.text("bed.about"), false, null)));
            for (Pins.Pin p : now.marks()) if (p.world().equals(this.world)) all.add(this.thing(p));
        }
        if (over) {
            for (Errand e : Errands.of(this.minecraft.player).active()) if (!e.over() && !e.where().equals(BlockPos.ZERO)) all.add(new Thing(Sort.GOAL, e.where().getX(), e.where().getY(), e.where().getZ(), art("sign/goal"), 13, e.text(), Tabs.text("errand", e.name()), false, null));
        }
        BlockPos story = TaleHud.goal(this.world);
        if (story != null && !story.equals(BlockPos.ZERO)) all.add(new Thing(Sort.GOAL, story.getX(), story.getY(), story.getZ(), art("sign/goal"), 14, Tabs.text("story"), Tabs.text("story.about"), false, null));
        this.things = all;
        if (this.chosen != null) this.chosen = all.stream().filter(t -> t.same(this.chosen)).findFirst().orElse(null);
        this.sort();
    }

    private Thing thing(Pins.Pin p) {
        boolean mine = p.owner().equals(this.minecraft.player.getUUID());
        return new Thing(Sort.PIN, p.at().getX() + 0.5, p.at().getY(), p.at().getZ() + 0.5, art("pin/" + Pins.ICONS.get(Math.clamp(p.icon(), 0, Pins.ICONS.size() - 1))), 17, p.name().isBlank() ? Tabs.text("pin") : Component.literal(p.name()),
                mine ? Tabs.text(p.shared() ? "pin.shared" : "pin.mine") : Tabs.text("pin.of", p.by()), false, p);
    }

    /** What is written at the side: marks, or all the rest, the closest first. */
    private void sort() {
        double x = this.world.equals(MapData.here()) ? this.minecraft.player.getX() : this.canvas.cx, z = this.world.equals(MapData.here()) ? this.minecraft.player.getZ() : this.canvas.cz;
        this.rows = this.things.stream().filter(t -> marks == (t.sort == Sort.PIN)).sorted(Comparator.comparingDouble(t -> Math.hypot(t.x - x, t.z - z))).toList();
    }

    private static int size(int kind) {
        Kind k = Kind.values()[kind % Kind.values().length];
        return k == Kind.KINGDOM ? 26 : k == Kind.CITY ? 23 : k == Kind.TOWN ? 21 : 17;
    }

    /** The drawing for a structure. */
    static Identifier sign(String what) {
        String mod = what.substring(0, Math.max(0, what.indexOf(':'))), p = what.substring(what.indexOf(':') + 1);
        if (p.endsWith("_dragon_cave")) return art("sign/lair_" + p.replace("_dragon_cave", ""));
        if (p.endsWith("_dragon_roost")) return art("sign/nest_" + p.replace("_dragon_roost", ""));
        if (p.startsWith("village") || p.startsWith("inn")) return DragonRealms.id("textures/gui/accord/" + (p.startsWith("inn") ? "inn" : "hamlet") + ".png");
        String name = switch (p) {
            case "cyclops_cave", "hydra_cave", "nemean_cave", "labyrinth" -> "cave";
            case "graveyard", "mausoleum", "mausoleum_fire", "mausoleum_lightning", "mausoleum_water", "mausoleum_plant", "mausoleum_earth", "mausoleum_wind", "mausoleum_arcane" -> "graves";
            case "pixie_village" -> "pixie";
            case "siren_island" -> "siren";
            case "mage_tower" -> "mage";
            case "wayside_shrine", "greek_shrine", "north_shrine" -> "shrine";
            case "watchtower", "pillager_outpost", "end_city" -> "tower";
            case "bandit_camp" -> "camp";
            case "ruined_chapel" -> "ruin";
            case "igloo", "swamp_hut", "hanging_house" -> "hut";
            case "titan_skull" -> "graves";
            case "crystal_organ" -> "shrine";
            case "silent_lighthouse" -> "tower";
            case "cradle", "observatory" -> "eye";
            case "stronghold" -> "eye";
            case "desert_pyramid", "jungle_pyramid", "gorgon_temple" -> "temple";
            default -> p.startsWith("ruin_") ? "ruin" : mod.equals("olympus_wrath") ? "temple" : "dungeon";
        };
        return art("sign/" + name);
    }

    static Component name(String what) {
        String key = "structure." + what.replace(':', '.'), people = "people.dragon_realms.place." + what.replace(':', '.');
        if (Language.getInstance().has(key)) return Component.translatable(key);
        if (Language.getInstance().has(people)) return Component.translatable(people);
        String own = "map." + DragonRealms.ID + ".sight." + what.substring(what.indexOf(':') + 1);
        return Language.getInstance().has(own) ? Component.translatable(own) : Tabs.text("sight");
    }

    // ---- what can be pressed

    @Override
    public String hub() {
        return "map";
    }

    @Override
    protected void init() {
        this.wide = Math.min(this.width - 6, 680);
        this.high = Math.min(this.height - dragonheroes.client.Hub.HIGH - 4, 420);
        this.left = (this.width - this.wide) / 2;
        this.top = Math.max(dragonheroes.client.Hub.HIGH + 2, (this.height - this.high) / 2);
        this.canvas.place(this.left + 9, this.top + 26, this.wide - SIDE - 24, this.high - 35);
        if (!this.placed) {
            this.placed = true;
            this.canvas.look(this.minecraft.player.getX(), this.minecraft.player.getZ(), 0);
            this.canvas.scale(SCALES.getOrDefault(this.world, this.world.equals(NETHER) ? 1.0 : 2.5));
            MapData.look(this.world);
            ChartClient.ask(this::places);
            if (this.here) this.draft(this.minecraft.player.blockPosition());
            this.gather();
            this.fresh = true;
        }
        for (Press p : Tabs.make(this.left + 10, this.top + 7, Tabs.WORLD)) this.addRenderableWidget(p);
        // the worlds that one knows
        MapNet.Overview now = MapData.of(this.world).now;
        List<String> worlds = now == null ? List.of(this.world) : now.worlds();
        int x = this.left + this.wide - 11;
        if (worlds.size() > 1) for (int i = worlds.size() - 1; i >= 0; i--) {
            String to = worlds.get(i);
            Component name = world(to);
            int w = Math.min(70, this.font.width(name) * 3 / 4 + 16);
            x -= w + 2;
            this.addRenderableWidget(new Press(x, this.top + 7, w, 15, name, () -> this.travel(to)).chosen(() -> this.world.equals(to)));
        }
        int sx = this.left + this.wide - SIDE - 9, sy = this.top + 26, bottom = this.top + this.high - 9;
        this.box = null;
        if (this.draft != null) this.editor(sx, sy, bottom);
        else {
            int half = (SIDE - 2) / 2;
            this.addRenderableWidget(new Press(sx, sy, half, 14, Tabs.text("sites"), () -> this.turn(false)).chosen(() -> !marks));
            this.addRenderableWidget(new Press(sx + half + 2, sy, half, 14, Tabs.text("marks"), () -> this.turn(true)).chosen(() -> marks));
            if (this.chosen != null) {
                this.addRenderableWidget(new Press(sx, bottom - 32, half, 15, Component.translatable("quest." + DragonRealms.ID + ".guide"), () -> this.lead(this.chosen)).chosen(() -> this.chosen != null && Paths.leads(this.chosen.x, this.chosen.z)));
                if (this.chosen.pin != null && this.chosen.pin.owner().equals(this.minecraft.player.getUUID())) this.addRenderableWidget(new Press(sx + half + 2, bottom - 32, half, 15, Tabs.text("edit"), () -> {
                    this.draft = this.chosen.pin;
                    this.refresh();
                }));
            }
            this.addRenderableWidget(new Press(sx, bottom - 15, half, 15, Tabs.text("here"), () -> {
                if (!this.world.equals(MapData.here())) this.travel(MapData.here());
                this.canvas.look(this.minecraft.player.getX(), this.minecraft.player.getZ(), 0);
            }));
            this.addRenderableWidget(new Press(sx + half + 2, bottom - 15, half, 15, Tabs.text("mark"), () -> {
                this.draft(this.world.equals(MapData.here()) && this.canvas.has(this.canvas.px(this.minecraft.player.getX()), this.canvas.py(this.minecraft.player.getZ())) ? this.minecraft.player.blockPosition() : this.ground(this.canvas.cx, this.canvas.cz));
                this.refresh();
            }).tip(Tabs.text("mark.tip")));
            if (this.world.equals(NETHER)) this.addRenderableWidget(new Press(this.canvas.x + this.canvas.w - 84, this.canvas.y + 7, 76, 13, Tabs.text("echoes"), () -> {
                echoes = !echoes;
                this.gather();
            }).chosen(() -> echoes).tip(Tabs.text("echoes.tip")));
        }
    }

    static Component world(String id) {
        return switch (id) {
            case OVERWORLD -> Tabs.text("in.overworld");
            case NETHER -> Tabs.text("in.nether");
            case END -> Tabs.text("in.end");
            default -> Component.translatableWithFallback("dimension." + id.replace(':', '.'), id.substring(id.indexOf(':') + 1).replace('_', ' '));
        };
    }

    /** The widgets anew, and the pen in the line for the name if there is one. */
    private void refresh() {
        this.rebuildWidgets();
        if (this.box != null) {
            this.setFocused(this.box);
            this.box.setFocused(true);
            this.box.moveCursorToEnd(false);
        }
    }

    private void turn(boolean to) {
        marks = to;
        this.scroll = 0;
        this.sort();
    }

    /** Looks at another world, at the point that belongs to the one that one is looking at. */
    private void travel(String to) {
        if (to.equals(this.world)) return;
        SCALES.put(this.world, this.canvas.scale());
        double by = this.world.equals(OVERWORLD) && to.equals(NETHER) ? 1 / 8.0 : this.world.equals(NETHER) && to.equals(OVERWORLD) ? 8 : 1;
        this.canvas.look(to.equals(MapData.here()) ? this.minecraft.player.getX() : this.canvas.cx * by, to.equals(MapData.here()) ? this.minecraft.player.getZ() : this.canvas.cz * by, 0);
        this.canvas.scale(SCALES.getOrDefault(to, to.equals(NETHER) ? 1.0 : 2.5));
        this.world = to;
        this.chosen = null;
        this.draft = null;
        this.scroll = 0;
        MapData.look(to);
        this.gather();
        this.refresh();
    }

    private BlockPos ground(double x, double z) {
        int up = MapData.of(this.world).sheets.height(0, Math.floorDiv(Mth.floor(x), WorldPainter.CELL), Math.floorDiv(Mth.floor(z), WorldPainter.CELL)) * 2;
        return BlockPos.containing(x, this.world.equals(OVERWORLD) ? Math.max(63, up) + 1 : 70, z);
    }

    private void draft(BlockPos at) {
        this.draft = new Pins.Pin(0, this.minecraft.player.getUUID(), "", this.world, at, 0, 0, "", true);
        this.chosen = null;
    }

    private void change(int icon, int color, boolean shared) {
        Pins.Pin d = this.draft;
        this.draft = new Pins.Pin(d.id(), d.owner(), d.by(), d.world(), d.at(), icon, color, this.box == null ? d.name() : this.box.getValue(), shared);
    }

    private void editor(int x, int y, int bottom) {
        this.box = new EditBox(this.font, x + 2, y + 12, SIDE - 4, 16, Tabs.text("name"));
        this.box.setMaxLength(Pins.NAME);
        this.box.setValue(this.draft.name());
        this.box.setHint(Tabs.text("name.hint"));
        this.addRenderableWidget(this.box);
        this.setInitialFocus(this.box);
        int at = y + 34, step = (SIDE - 2) / 8;
        for (int i = 0; i < Pins.ICONS.size(); i++) {
            int icon = i;
            this.addRenderableWidget(new Press(x + 1 + i % 8 * step, at + i / 8 * step, step, step, Component.empty(), () -> this.change(icon, this.draft.color(), this.draft.shared()), (g, self, hover) -> {
                boolean on = this.draft != null && this.draft.icon() == icon;
                g.fill(self.getX(), self.getY(), self.getX() + step - 1, self.getY() + step - 1, on ? 0xFFF0DDA8 : hover ? 0xFFCDB684 : 0xFF9E875C);
                Ui.picture(g, art("pin/" + Pins.ICONS.get(icon)), self.getX() - 1, self.getY() + 1, step + 1, step + 1, 0xFFFFFFFF);
            }));
        }
        at += 2 * step + 4;
        for (int i = 0; i < Pins.COLORS.length; i++) {
            int color = i;
            this.addRenderableWidget(new Press(x + 1 + i * step, at, step, 12, Component.empty(), () -> this.change(this.draft.icon(), color, this.draft.shared()), (g, self, hover) -> {
                boolean on = this.draft != null && this.draft.color() == color;
                g.fill(self.getX(), self.getY(), self.getX() + step - 1, self.getY() + 11, on ? 0xFFFFF0C8 : hover ? 0xFFB09868 : 0xFF3A3024);
                g.fill(self.getX() + 1, self.getY() + 1, self.getX() + step - 2, self.getY() + 10, 0xFF000000 | Pins.COLORS[color]);
            }));
        }
        at += 16;
        this.addRenderableWidget(new Press(x, at, SIDE, 15, Component.empty(), () -> this.change(this.draft.icon(), this.draft.color(), !this.draft.shared()), (g, self, hover) -> {
            Ui.panel(g, self.getX(), self.getY(), self.getWidth(), self.getHeight(), hover);
            Ui.fitted(g, Tabs.text(this.draft != null && this.draft.shared() ? "shared" : "private"), self.getX() + SIDE / 2F, self.getY() + 4.5F, SIDE - 10, hover ? 0xFFFFF0C8 : Ui.GOLD);
        }));
        int half = (SIDE - 2) / 2;
        this.addRenderableWidget(new Press(x, bottom - 15, half, 15, Tabs.text("save"), this::save));
        this.addRenderableWidget(new Press(x + half + 2, bottom - 15, half, 15, Tabs.text("cancel"), () -> {
            this.draft = null;
            this.refresh();
        }));
        if (this.draft.id() != 0) this.addRenderableWidget(new Press(x, bottom - 32, SIDE, 15, Tabs.text("delete"), () -> {
            ClientPacketDistributor.sendToServer(new MapNet.Drop(this.draft.id()));
            this.draft = null;
            this.chosen = null;
            MapData.look(this.world);
            this.refresh();
        }));
    }

    private void save() {
        this.change(this.draft.icon(), this.draft.color(), this.draft.shared());
        ClientPacketDistributor.sendToServer(new MapNet.Put(this.draft));
        Ui.click(1.3F);
        this.draft = null;
        this.turn(true);
        this.refresh();
    }

    private void lead(Thing to) {
        Paths.lead(this.world, to.x, to.y + 1, to.z, to.name, to.sort == Sort.PIN ? art("pin/drop") : to.icon);
        if (Paths.leads(to.x, to.z)) this.onClose();
    }

    private void choose(@Nullable Thing t) {
        this.chosen = t;
        this.refresh();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        SCALES.put(this.world, this.canvas.scale());
        this.canvas.close();
        super.removed();
    }

    @Override
    public void tick() {
        if (this.fresh) {
            this.fresh = false;
            if (this.box != null) this.refresh();
        }
        if (++this.age % 20 == 0) {
            MapData.look(this.world);
            if (this.age % 40 == 0) this.gather();
        }
        if (this.age % 4 == 0) MapData.want(this.world, this.canvas.cx, this.canvas.cz, Math.hypot(this.canvas.w, this.canvas.h) / 2 * this.canvas.scale() + 800, this.age);
    }

    // ---- the hand

    @Nullable
    private Thing over(double mx, double my) {
        if (!this.canvas.has(mx, my)) return null;
        Thing best = null;
        double far = 9;
        for (Thing t : this.things) {
            float x = this.canvas.px(t.x), y = this.canvas.py(t.z) - (t.sort == Sort.PIN ? 8 : 0);
            double d = Math.hypot(x - mx, y - my) - (t.sort == Sort.PIN || t.sort == Sort.GOAL ? 2 : 0);
            if (d < far) {
                far = d;
                best = t;
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        this.moved = false;
        if (super.mouseClicked(event, twice)) return true;
        double mx = event.x(), my = event.y();
        if (this.canvas.has(mx, my)) {
            Thing t = this.over(mx, my);
            if (event.isRightMouse()) {
                if (t != null && t.pin != null && t.pin.owner().equals(this.minecraft.player.getUUID())) this.draft = t.pin;
                else this.draft(this.ground(this.canvas.wx(mx), this.canvas.wz(my)));
                Ui.click(1.1F);
                this.refresh();
                return true;
            }
            if (t != null && this.draft == null) {
                Ui.click(1.2F);
                this.choose(t);
            }
            return true;
        }
        int row = this.row(mx, my);
        if (row >= 0) {
            Thing t = this.rows.get(row);
            Ui.click(1.2F);
            this.canvas.look(t.x, t.z, 0);
            this.choose(t);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        // a mark that is being written goes where one points
        if (event.isLeftMouse() && !this.moved && this.draft != null && this.canvas.has(event.x(), event.y())) {
            this.change(this.draft.icon(), this.draft.color(), this.draft.shared());
            Pins.Pin d = this.draft;
            this.draft = new Pins.Pin(d.id(), d.owner(), d.by(), d.world(), this.ground(this.canvas.wx(event.x()), this.canvas.wz(event.y())), d.icon(), d.color(), d.name(), d.shared());
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.canvas.has(event.x(), event.y()) || !event.isLeftMouse()) return super.mouseDragged(event, dx, dy);
        if (Math.abs(dx) + Math.abs(dy) > 0.6) this.moved = true;
        this.canvas.drag(dx, dy);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double across, double down) {
        if (down == 0) return super.mouseScrolled(x, y, across, down);
        if (this.canvas.has(x, y)) this.canvas.zoom(x, y, Math.signum(down));
        else this.scroll = Math.clamp(this.scroll - (int) Math.signum(down) * 2, 0, Math.max(0, this.most));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.box != null && this.box.isFocused()) {
            if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RETURN) {
                this.save();
                return true;
            }
            if (event.key() != com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) return super.keyPressed(event) || true;
        }
        if (this.draft != null) {
            if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE) {
                this.draft = null;
                this.refresh();
            }
            return true;
        }
        if (MapKey.is(event) || this.minecraft.options.keyInventory.matches(event)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    // ---- drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        Ui.panel(g, this.left, this.top, this.wide, this.high, false);
        this.paper(g);
        this.side(g);
    }

    private void paper(GuiGraphicsExtractor g) {
        Canvas c = this.canvas;
        List<float[]> clear = new ArrayList<>();
        for (Thing t : this.things) if (t.sort == Sort.PLACE && !t.pale) clear.add(new float[]{(float) t.x, (float) t.z, t.size + 4});
        c.show(MapData.land(this.world, clear), MapData.stamp(this.world) * 31 + clear.size());
        c.draw(g);
        g.enableScissor(c.x, c.y, c.x + c.w, c.y + c.h);
        if (MapData.of(this.world).sheets.isEmpty() && this.age > 30) Ui.wrapped(g, Tabs.text("blank"), c.x + 30, c.y + c.h / 2 - 8, c.w - 60, INK);
        Thing hover = this.over(g.mouseX(), g.mouseY());
        Labels labels = new Labels(c.x + 6, c.y + 6, c.x + c.w - 6, c.y + c.h - 6);
        labels.block(c.x + 6, c.y + c.h - 48, 42, 42);
        double s = c.scale();
        List<Thing> seen = new ArrayList<>();
        for (Thing t : this.things) {
            float x = c.px(t.x), y = c.py(t.z);
            if (x < c.x - 12 || y < c.y - 12 || x > c.x + c.w + 12 || y > c.y + c.h + 18) continue;
            seen.add(t);
            float n = this.drawn(t, s);
            if (t.sort == Sort.PIN) labels.block(x - 6, y - 15, 12, 15);
            else labels.block(x - n / 2, y - n / 2, n, n);
        }
        seen.sort(Comparator.comparingInt((Thing t) -> -t.sort.ordinal()).thenComparingInt(t -> t.size).thenComparingDouble(t -> t.z));
        for (Thing t : seen) this.draw(g, t, s, t.same(hover), t.same(this.chosen));
        // names: what one has marked and where people live; the rest when one points at it
        for (int i = seen.size() - 1; i >= 0; i--) {
            Thing t = seen.get(i);
            boolean mine = t.same(this.chosen) || t.same(hover);
            if (!mine && (t.sort == Sort.SIGHT || t.sort == Sort.GATE || t.sort == Sort.BED || t.sort == Sort.GOAL) && s > 1.3 || !mine && t.sort == Sort.PLACE && s > 14 && t.size < 21) continue;
            float x = c.px(t.x), y = c.py(t.z) - (t.sort == Sort.PIN ? 7 : 0), w = this.font.width(t.name) * 0.75F;
            float[] at = labels.place(x, y, t.sort == Sort.PIN ? 14 : this.drawn(t, s) * 0.8F, w, mine);
            if (at != null) ink(g, this.font, t.name, at[0], at[1], 0.75F, mine ? OUT : t.pale ? 0xFF6A5236 : INK);
        }
        if (this.draft != null) this.pin(g, c.px(this.draft.at().getX() + 0.5), c.py(this.draft.at().getZ() + 0.5) - Math.abs(Mth.sin((this.age + g.partialTicks()) * 0.18F)) * 3, art("pin/" + Pins.ICONS.get(this.draft.icon())), this.draft.color(), 1.25F, false);
        this.folk(g);
        g.disableScissor();
        c.rim(g);
        Ui.picture(g, art("rose"), c.x + 7, c.y + c.h - 47, 40, 40, 0xE8FFFFFF);
        this.ruler(g, s);
        if (c.has(g.mouseX(), g.mouseY())) {
            int wx = Mth.floor(c.wx(g.mouseX())), wz = Mth.floor(c.wz(g.mouseY()));
            Component where = Component.literal(wx + ", " + wz);
            float w = this.font.width(where) * 0.75F;
            g.fill(Math.round(c.x + c.w / 2F - w / 2 - 4), c.y + c.h - 15, Math.round(c.x + c.w / 2F + w / 2 + 4), c.y + c.h - 5, 0x90E4D2A4);
            ink(g, this.font, where, c.x + c.w / 2F - w / 2, c.y + c.h - 13, 0.75F, INK);
        }
        if (hover != null) g.setTooltipForNextFrame(this.font, Ui.tooltip(Component.empty().append(hover.name).withColor(Ui.GOLD & 0xFFFFFF), hover.about, Component.empty().append(this.far(hover)).withColor(0x9A9082)), g.mouseX(), g.mouseY());
    }

    /** Smaller from far away, or there would be nothing but drawings. */
    private float drawn(Thing t, double s) {
        float k = s < 4 ? 1 : s < 9 ? 0.86F : s < 20 ? 0.72F : 0.6F;
        return t.sort == Sort.PIN || t.sort == Sort.GOAL ? t.size : t.size * k;
    }

    private void draw(GuiGraphicsExtractor g, Thing t, double s, boolean hover, boolean at) {
        float x = this.canvas.px(t.x), y = this.canvas.py(t.z);
        if (t.sort == Sort.PIN) {
            this.pin(g, x, y, t.icon, t.pin.color(), hover || at ? 1.2F : 1, at);
            return;
        }
        float n = this.drawn(t, s) * (hover ? 1.12F : 1);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        if (at) {
            int r = Math.round(n / 2 + 5);
            Ui.picture(g, DragonRealms.id("textures/gui/accord/ring.png"), -r, -r, 2 * r, 2 * r, 0xFFFFFFFF);
        }
        g.pose().scale(n / 32, n / 32);
        Ui.picture(g, t.icon, -16, -16, 32, 32, t.pale ? 0x90FFFFFF : 0xFFFFFFFF);
        g.pose().popMatrix();
    }

    private void pin(GuiGraphicsExtractor g, float x, float y, Identifier icon, int color, float big, boolean at) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(big * 17 / 32, big * 17 / 32);
        if (at) Ui.picture(g, DragonRealms.id("textures/gui/accord/ring.png"), -20, -36, 40, 40, 0xFFFFFFFF);
        Ui.picture(g, art("pin/drop"), -16, -31, 32, 32, 0xFF000000 | Pins.COLORS[Math.clamp(color, 0, Pins.COLORS.length - 1)]);
        // on dark ones the drawing is light
        Ui.picture(g, icon, -16, -31, 32, 32, 0xFFFFFFFF);
        g.pose().popMatrix();
    }

    /** Ink on paper throws no shadow. */
    public static void ink(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, Component text, float x, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        // a breath of paper around the letters keeps them legible on trees
        int halo = (color >>> 24) * 5 / 8 << 24 | 0xEAD9AE;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.text(font, text.getVisualOrderText(), d[0], d[1], halo, false);
        g.text(font, text.getVisualOrderText(), 0, 0, color, false);
        g.pose().popMatrix();
    }

    /** All who play, oneself above all. */
    private void folk(GuiGraphicsExtractor g) {
        for (MapNet.Mate m : MapData.mates) {
            double by = m.world().equals(this.world) ? 1 : m.world().equals(OVERWORLD) && this.world.equals(NETHER) ? 1 / 8.0 : m.world().equals(NETHER) && this.world.equals(OVERWORLD) ? 8 : 0;
            if (by == 0) continue;
            float x = this.canvas.px(m.x() * by), y = this.canvas.py(m.z() * by);
            arrow(g, this.canvas, x, y, m.turn(), 0xFF3E78E0, by != 1);
            Component name = by == 1 ? Component.literal(dragonrealms.bond.client.FamilyPage.sign(m.name()).getString() + m.name()) : Tabs.text("elsewhere", m.name(), world(m.world()));
            float w = this.font.width(name) * 0.75F;
            ink(g, this.font, name, Math.clamp(x - w / 2, this.canvas.x + 6, this.canvas.x + this.canvas.w - 6 - w), Math.clamp(y + 6, this.canvas.y + 6, this.canvas.y + this.canvas.h - 20), 0.75F, 0xFF1E4A9A);
        }
        var p = this.minecraft.player;
        String here = MapData.here();
        double by = here.equals(this.world) ? 1 : here.equals(OVERWORLD) && this.world.equals(NETHER) ? 1 / 8.0 : here.equals(NETHER) && this.world.equals(OVERWORLD) ? 8 : 0;
        if (by == 0) return;
        float partial = g.partialTicks();
        float x = this.canvas.px(Mth.lerp(partial, p.xo, p.getX()) * by), y = this.canvas.py(Mth.lerp(partial, p.zo, p.getZ()) * by);
        if (by == 1 && this.canvas.on(x, y, 8)) {
            int r = 9 + Math.round(Mth.sin((this.age + partial) * 0.2F) * 1.5F);
            Ui.picture(g, Ui.HALO, Math.round(x) - r, Math.round(y) - r, 2 * r, 2 * r, 0xA0FF5030);
        }
        arrow(g, this.canvas, x, y, p.getYRot(), 0xFFE83020, by != 1);
    }

    /** An arrow that looks where somebody looks. At the rim it only says in which direction they are. */
    public static void arrow(GuiGraphicsExtractor g, Canvas c, float x, float y, float turn, int color, boolean pale) {
        float cx = Math.clamp(x, c.x + 9, c.x + c.w - 9), cy = Math.clamp(y, c.y + 9, c.y + c.h - 9);
        boolean out = cx != x || cy != y;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy);
        g.pose().rotate(out ? (float) Math.atan2(y - cy, x - cx) : (float) Math.toRadians(turn + 90));
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) Ui.picture(g, Ui.RIGHT, -5 + d[0], -5 + d[1], 10, 10, out || pale ? 0x603A1A10 : 0xC03A1A10);
        Ui.picture(g, Ui.RIGHT, -5, -5, 10, 10, out || pale ? color & 0xFFFFFF | 0xA0000000 : color);
        g.pose().popMatrix();
    }

    /** How far things are from each other. */
    private void ruler(GuiGraphicsExtractor g, double s) {
        int blocks = 10;
        for (int[] k = {0}; blocks / s < 34; k[0]++) blocks = k[0] % 3 == 0 ? blocks / 10 * 20 : k[0] % 3 == 1 ? blocks / 2 * 5 : blocks * 2;
        int w = (int) Math.round(blocks / s), x = this.canvas.x + this.canvas.w - 14 - w, y = this.canvas.y + this.canvas.h - 13;
        for (int i = 0; i < 4; i++) g.fill(x + i * w / 4, y, x + (i + 1) * w / 4, y + 3, i % 2 == 0 ? INK : 0xFFEAD9AE);
        g.outline(x - 1, y - 1, w + 2, 5, INK);
        Component text = Tabs.text("blocks", blocks);
        ink(g, this.font, text, x + w / 2F - this.font.width(text) * 0.375F, y - 9, 0.75F, INK);
    }

    private MutableComponent far(Thing t) {
        String here = MapData.here();
        double by = here.equals(this.world) ? 1 : here.equals(OVERWORLD) && this.world.equals(NETHER) ? 1 / 8.0 : here.equals(NETHER) && this.world.equals(OVERWORLD) ? 8 : 0;
        MutableComponent at = Component.literal(Mth.floor(t.x) + ", " + Mth.floor(t.z));
        if (by == 0) return at;
        double dx = t.x - this.minecraft.player.getX() * by, dz = t.z - this.minecraft.player.getZ() * by, far = Math.hypot(dx, dz);
        if (far < 12) return at.append(" · ").append(Tabs.text("very_close"));
        return at.append(" · ").append(Component.translatable("people.dragon_realms.hint.where", Component.translatable("people.dragon_realms.hint.side." + Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8)), far < 200 ? Math.round(far) : Math.round(far / 10) * 10));
    }

    private static final int ROW = 17;

    private int listTop() {
        return this.top + 44;
    }

    private int listBottom() {
        return this.top + this.high - 9 - (this.chosen == null ? 19 : 82);
    }

    private int row(double x, double y) {
        int sx = this.left + this.wide - SIDE - 9;
        if (this.draft != null || x < sx || x >= sx + SIDE || y < this.listTop() || y >= this.listBottom()) return -1;
        int i = this.scroll + (int) ((y - this.listTop()) / ROW);
        return i < this.rows.size() && this.listTop() + (i - this.scroll + 1) * ROW <= this.listBottom() ? i : -1;
    }

    private void side(GuiGraphicsExtractor g) {
        int x = this.left + this.wide - SIDE - 9, y = this.top + 26, bottom = this.top + this.high - 9;
        if (this.draft != null) {
            Ui.fitted(g, Tabs.text(this.draft.id() == 0 ? "new" : "change"), x + SIDE / 2F, y + 1, SIDE, Ui.GOLD);
            int at = y + 34 + 2 * ((SIDE - 2) / 8) + 40;
            Ui.wrapped(g, Tabs.text("editor.tip"), x + 2, at, SIDE - 4, Ui.DIM);
            Ui.smallCentered(g, Component.literal(this.draft.at().getX() + ", " + this.draft.at().getZ()), x + SIDE / 2F, bottom - (this.draft.id() == 0 ? 25 : 42), Ui.PALE);
            return;
        }
        int over = this.row(g.mouseX(), g.mouseY()), shown = 0;
        for (int i = this.scroll; i < this.rows.size() && this.listTop() + (shown + 1) * ROW <= this.listBottom(); i++, shown++) {
            Thing t = this.rows.get(i);
            int at = this.listTop() + shown * ROW;
            if (i == over || t.same(this.chosen)) g.fill(x, at, x + SIDE, at + ROW - 1, t.same(this.chosen) ? 0x50FFC848 : 0x30FFD890);
            if (t.sort == Sort.PIN) this.pin(g, x + 8, at + 15, t.icon, t.pin.color(), 0.85F, false);
            else Ui.picture(g, t.icon, x + 1, at + 1, 14, 14, t.pale ? 0xA0FFFFFF : 0xFFFFFFFF);
            Ui.fittedLeft(g, t.name, x + 19, at + 1, SIDE - 21, t.pale ? 0xFFB8AE98 : Ui.PALE);
            Ui.scaled(g, this.far(t).getVisualOrderText(), x + 19, at + 9, Math.min(0.62F, (SIDE - 21F) / Math.max(1, this.font.width(this.far(t)))), Ui.DIM);
        }
        this.most = Math.max(0, this.rows.size() - shown);
        this.scroll = Math.min(this.scroll, this.most);
        if (this.rows.isEmpty()) Ui.wrapped(g, Tabs.text(marks ? "marks.none" : "sites.none"), x + 3, this.listTop() + 4, SIDE - 6, Ui.DIM);
        else if (this.rows.size() > shown) {
            // how far down the list one is
            int h = this.listBottom() - this.listTop(), len = Math.max(8, h * shown / this.rows.size());
            g.fill(x + SIDE + 1, this.listTop(), x + SIDE + 2, this.listBottom(), 0x40FFFFFF);
            g.fill(x + SIDE + 1, this.listTop() + (h - len) * this.scroll / Math.max(1, this.most), x + SIDE + 2, this.listTop() + (h - len) * this.scroll / Math.max(1, this.most) + len, Ui.GOLD);
        }
        if (this.chosen != null) {
            int at = this.listBottom() + 3;
            Ui.divider(g, x, at - 2, SIDE);
            Ui.fitted(g, this.chosen.name, x + SIDE / 2F, at + 7, SIDE - 4, Ui.GOLD);
            int y1 = Ui.wrapped(g, this.chosen.about, x + 2, at + 17, SIDE - 4, Ui.PALE);
            if (y1 < bottom - 42) Ui.fitted(g, this.far(this.chosen), x + SIDE / 2F, y1 + 1, SIDE - 4, Ui.DIM);
        }
    }
}
