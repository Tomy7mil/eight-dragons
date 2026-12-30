package dragonheroes.client;

import dragonheroes.Content;
import dragonheroes.Crafts;
import dragonheroes.Gestas;
import dragonheroes.Hero;
import dragonheroes.Nemesis;
import dragonheroes.Payloads;
import dragonheroes.Stat;
import dragonheroes.Talent;
import dragonheroes.Talents;
import dragonheroes.Vocation;
import dragonheroes.Weapon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The tabs of the sheet that came with the ability of every trade: trade, talents, weapons and quests. */
final class Pages {
    private Pages() {
    }

    static void register() {
        HeroScreen.page(Ui.text("tab.craft"), new CraftPage());
        HeroScreen.page(Ui.text("tab.talents"), new TalentPage());
        HeroScreen.page(Ui.text("tab.mastery"), new MasteryPage());
        HeroScreen.page(Ui.text("tab.gestas"), new GestaPage());
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    /** A part of the page that can be pressed. */
    private record Spot(int x, int y, int w, int h, Runnable press) {
        boolean has(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }
    }

    private abstract static class Pressed implements HeroScreen.Page {
        final List<Spot> spots = new ArrayList<>();

        @Override
        public boolean click(double x, double y, int button) {
            for (Spot spot : List.copyOf(this.spots)) if (spot.has(x, y)) {
                Ui.click(1.1F);
                spot.press.run();
                return true;
            }
            return false;
        }
    }

    // ---- the trade

    private static final class CraftPage extends Pressed {
        @Override
        public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
            this.spots.clear();
            Hero hero = Hero.of(player());
            Vocation vocation = Vocation.byId(hero.vocation());
            if (vocation == null) return;
            String key = "craft.dragon_heroes." + vocation.id();
            int rank = Crafts.rank(hero), next = Crafts.next(hero), way = player().getData(Content.CRAFT).way(), top = y;
            Ui.title(g, Component.translatable(key), lx + w / 2F, y - 1, 1, 0xFF000000 | Ui.mix(vocation.color, 0xFFFFFF, 0.3F));
            Ui.divider(g, lx, y + 12, w);
            Ui.picture(g, craft(vocation), lx + (w - 40) / 2, y + 20, 40, 40, 0xFFFFFFFF);
            for (int i = 0; i < 6; i++) g.fill(lx + w / 2 - 17 + i * 6, y + 62, lx + w / 2 - 13 + i * 6, y + 66, i < rank ? 0xFFFFD25A : 0xFF4A4036);
            y += 71;
            y = Ui.wrapped(g, Component.translatable(key + ".desc"), lx, y, w, Ui.PALE) + 3;
            y = Ui.wrapped(g, Ui.text("craft.key", ClientHeroes.CRAFT.getTranslatedKeyMessage(), Crafts.wait(vocation, hero)), lx, y, w, Ui.GOLD) + 3;
            y = Ui.wrapped(g, Component.literal("▲ ").append(Component.translatable(key + ".passive")), lx, y, w, Ui.GOOD) + 3;
            if (next > 0) Ui.wrapped(g, Ui.text("craft.next", rank + 1, next), lx, y, w, Ui.DIM);
            else Ui.wrapped(g, Ui.text("craft.best"), lx, y, w, Ui.DIM);
            // the two ways
            boolean can = Stat.level(hero) >= Crafts.BRANCH;
            Ui.title(g, Ui.text("craft.ways"), rx + w / 2F, top - 1, 1, can ? Ui.GOLD : 0xFF9A9082);
            Ui.divider(g, rx, top + 12, w);
            y = Ui.wrapped(g, !can ? Ui.text("craft.ways.low", Crafts.BRANCH) : way == 0 ? Ui.text("craft.ways.choose") : Ui.text("craft.ways.change", Crafts.CHANGE), rx, top + 21, w, way == 0 && can ? 0xFFFFC83C : Ui.DIM) + 4;
            for (int i = 1; i <= 2; i++) {
                int height = 72, to = i;
                boolean on = way == i, hover = can && !on && g.mouseX() >= rx && g.mouseX() < rx + w && g.mouseY() >= y && g.mouseY() < y + height;
                Ui.panel(g, rx - 2, y, w + 4, height, on || hover);
                Ui.fitted(g, Component.translatable(key + "." + i), rx + w / 2F, y + 7, w - 10, on ? 0xFFFFF0C8 : can ? Ui.GOLD : 0xFF7A7064);
                Ui.wrapped(g, Component.translatable(key + "." + i + ".desc"), rx + 6, y + 19, w - 12, on ? 0xFFFFFFFF : can ? Ui.PALE : 0xFF7A7064);
                if (on) Ui.smallCentered(g, Component.literal("✔"), rx + w - 9, y + 6, Ui.GOOD);
                if (can && !on) this.spots.add(new Spot(rx, y, w, height, () -> ClientPacketDistributor.sendToServer(new Payloads.Pick("way", String.valueOf(to)))));
                y += height + 4;
            }
        }
    }

    static Identifier craft(Vocation vocation) {
        return Ui.texture("craft/" + vocation.id());
    }

    // ---- talents

    static final class TalentPage extends Pressed {
        private int scroll;

        @Override
        public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
            this.spots.clear();
            Hero hero = Hero.of(player());
            Talents.Chosen chosen = player().getData(Content.TALENTS);
            int allowed = Talents.allowed(hero), top = y;
            Ui.title(g, Ui.text("tab.talents"), lx + w / 2F, y - 1, 1, Ui.GOLD);
            Ui.divider(g, lx, y + 12, w);
            y += 21;
            List<String> owned = chosen.owned();
            int rows = Math.max(1, (bottom - y - 8) / 27);
            this.scroll = Math.clamp(this.scroll, 0, Math.max(0, owned.size() - rows));
            if (owned.isEmpty()) Ui.wrapped(g, Ui.text("talents.none"), lx, y, w, Ui.DIM);
            for (int i = this.scroll; i < Math.min(owned.size(), this.scroll + rows); i++) {
                Talent talent = Talent.byId(owned.get(i));
                if (talent == null) continue;
                boolean awake = i < allowed;
                Ui.picture(g, talent.icon(), lx - 1, y, 22, 22, awake ? 0xFFFFFFFF : 0xFF5A544E);
                Ui.fittedLeft(g, talent.title(), lx + 24, y + 2, w - 24, awake ? 0xFF000000 | Ui.mix(talent.color, 0xFFFFFF, 0.35F) : 0xFF7A7064);
                Ui.wrapped(g, awake ? Component.translatable("talent.dragon_heroes." + talent.id() + ".short") : Ui.text("talents.asleep", (i + 1) * Talents.EVERY), lx + 24, y + 11, w - 24, Ui.DIM);
                y += 27;
            }
            if (owned.size() > rows) Ui.smallCentered(g, Component.literal((this.scroll + 1) + "–" + Math.min(owned.size(), this.scroll + rows) + " / " + owned.size()), lx + w / 2F, bottom - 6, Ui.DIM);
            // what is offered
            Ui.title(g, Ui.text(chosen.offer().isEmpty() ? "talents.later" : "talents.offer"), rx + w / 2F, top - 1, 1, chosen.offer().isEmpty() ? 0xFF9A9082 : 0xFFFFD25A);
            Ui.divider(g, rx, top + 12, w);
            y = top + 21;
            if (chosen.offer().isEmpty()) {
                Ui.wrapped(g, owned.size() >= Talents.MOST ? Ui.text("talents.all") : Ui.text("talents.next", (Math.max(allowed, owned.size()) + 1) * Talents.EVERY, Stat.level(hero)), rx, y, w, Ui.DIM);
                return;
            }
            int height = Math.min(60, (bottom + 14 - y) / 3 - 2);
            for (String id : chosen.offer()) {
                Talent talent = Talent.byId(id);
                if (talent == null) continue;
                boolean hover = g.mouseX() >= rx && g.mouseX() < rx + w && g.mouseY() >= y && g.mouseY() < y + height;
                Ui.panel(g, rx - 2, y, w + 4, height, hover);
                Ui.picture(g, talent.icon(), rx + 3, y + (height - 22) / 2, 22, 22, 0xFFFFFFFF);
                Ui.fittedLeft(g, talent.title(), rx + 28, y + 6, w - 34, 0xFF000000 | Ui.mix(talent.color, 0xFFFFFF, 0.35F));
                Ui.wrapped(g, talent.description(), rx + 28, y + 15, w - 31, Ui.PALE);
                this.spots.add(new Spot(rx, y, w, height, () -> ClientPacketDistributor.sendToServer(new Payloads.Pick("talent", id))));
                y += height + 2;
            }
        }

        @Override
        public boolean scroll(double amount) {
            this.scroll = Math.max(0, this.scroll - (int) Math.signum(amount));
            return true;
        }
    }

    // ---- weapons

    private static final class MasteryPage implements HeroScreen.Page {
        private Weapon shown = Weapon.SWORD;

        @Override
        public void open() {
            Weapon held = Weapon.of(player().getMainHandItem());
            if (held != null) this.shown = held;
        }

        @Override
        public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
            int top = y, step = Math.min(23, (bottom - y - 18) / Weapon.values().length);
            Ui.title(g, Ui.text("tab.mastery"), lx + w / 2F, y - 1, 1, Ui.GOLD);
            Ui.divider(g, lx, y + 12, w);
            y += 21;
            for (Weapon weapon : Weapon.values()) {
                int level = weapon.level(player());
                if (g.mouseX() >= lx - 3 && g.mouseX() < lx + w + 3 && g.mouseY() >= y - 1 && g.mouseY() < y + step - 1) this.shown = weapon;
                if (weapon == this.shown) g.fill(lx - 4, y - 2, lx + w + 3, y + step - 2, 0x30FFD890);
                Ui.picture(g, weapon.icon(), lx - 1, y - 1, 18, 18, level > 0 ? 0xFFFFFFFF : 0xFF7A746C);
                Ui.small(g, weapon.title(), lx + 21, y, level > 0 ? Ui.PALE : 0xFF8A8074);
                Ui.smallRight(g, Component.literal(String.valueOf(level)), lx + w, y, level >= Weapon.MOST ? 0xFFFFD25A : 0xFFFFFFFF);
                Ui.bar(g, lx + 20, y + 8, w - 20, 5, Weapon.share(weapon.xp(player())), weapon.color);
                y += step;
            }
            Weapon weapon = this.shown;
            int level = weapon.level(player());
            Ui.title(g, weapon.title(), rx + w / 2F, top - 1, 1, 0xFF000000 | Ui.mix(weapon.color, 0xFFFFFF, 0.3F));
            Ui.divider(g, rx, top + 12, w);
            Ui.picture(g, weapon.icon(), rx + (w - 34) / 2, top + 20, 34, 34, 0xFFFFFFFF);
            y = top + 60;
            y = Ui.wrapped(g, Ui.text("mastery.now", level, Weapon.MOST, Math.round(level * Weapon.EACH * 100)), rx, y, w, Ui.GOOD) + 4;
            y = this.step(g, rx, y, w, level, Weapon.TRUE, Ui.text("mastery.true"));
            y = this.step(g, rx, y, w, level, Weapon.FINAL, Ui.text("mastery.final", weapon.blow().withColor(0xFFD890)).append(weapon.blowText()));
            y = this.step(g, rx, y, w, level, Weapon.BETTER, Ui.text("mastery.better"));
            y = this.step(g, rx, y, w, level, Weapon.MOST, Ui.text("mastery.most"));
            if (y < bottom - 12) Ui.wrapped(g, Ui.text("mastery.how"), rx, y + 2, w, Ui.DIM);
        }

        private int step(GuiGraphicsExtractor g, int x, int y, int w, int level, int at, Component text) {
            boolean on = level >= at;
            Ui.small(g, Component.literal(String.valueOf(at)), x, y, on ? 0xFFFFD25A : 0xFF7A7064);
            return Ui.wrapped(g, text, x + 14, y, w - 14, on ? Ui.PALE : 0xFF8A8074) + 3;
        }
    }

    // ---- quests, and who waits for the hero

    private static final class GestaPage implements HeroScreen.Page {
        private static List<Nemesis.Grudge> feuds = List.of();
        private final Map<String, ItemStack> icons = new HashMap<>();

        GestaPage() {
            Payloads.onFeuds = f -> feuds = f.all();
        }

        @Override
        public void open() {
            ClientPacketDistributor.sendToServer(new Payloads.AskFeuds());
        }

        @Override
        public void draw(GuiGraphicsExtractor g, int lx, int rx, int w, int y, int bottom) {
            Gestas.Log log = player().getData(Content.GESTAS);
            Hero hero = Hero.of(player());
            int top = y;
            Ui.title(g, Ui.text("gestas.day"), lx + w / 2F, y - 1, 1, Ui.GOLD);
            Ui.divider(g, lx, y + 12, w);
            y += 20;
            for (Gestas.Task task : log.daily()) y = this.task(g, task, hero, lx, y, w);
            Ui.wrapped(g, Ui.text("gestas.all"), lx, y + 1, w, log.daily().stream().allMatch(Gestas.Task::done) && !log.daily().isEmpty() ? Ui.GOOD : Ui.DIM);
            Ui.title(g, Ui.text("gestas.week"), rx + w / 2F, top - 1, 1, Ui.GOLD);
            Ui.divider(g, rx, top + 12, w);
            y = top + 20;
            for (Gestas.Task task : log.weekly()) y = this.task(g, task, hero, rx, y, w);
            y = Ui.wrapped(g, Ui.text("gestas.done", log.done()), rx, y, w, Ui.DIM) + 4;
            Ui.title(g, Ui.text("feuds"), rx + w / 2F, y, 0.9F, feuds.isEmpty() ? 0xFF9A9082 : 0xFFE8705A);
            y += 14;
            if (feuds.isEmpty()) Ui.wrapped(g, Ui.text("feuds.none"), rx, y, w, Ui.DIM);
            for (Nemesis.Grudge f : feuds) {
                if (y > bottom - 26) break;
                boolean here = f.dimension().equals(player().level().dimension().identifier().toString());
                y = Ui.wrapped(g, f.full().withColor(0xF0A088), rx, y, w, 0xFFFFFFFF);
                y = Ui.wrapped(g, Ui.text("feuds.of", Component.translatable("entity." + f.kind().replace(':', '.')), f.victim()), rx, y, w, Ui.DIM);
                MutableComponent where = here ? Component.literal(ClientHeroes.arrow(player(), f.pos().getX(), f.pos().getZ()) + " ").append(Ui.text("distance", Math.round(Math.sqrt(f.pos().distToCenterSqr(player().position()))))).append("  (" + f.pos().getX() + ", " + f.pos().getY() + ", " + f.pos().getZ() + ")") : Ui.text("elsewhere");
                y = Ui.wrapped(g, where, rx, y, w, Ui.PALE) + 4;
            }
        }

        private int task(GuiGraphicsExtractor g, Gestas.Task task, Hero hero, int x, int y, int w) {
            Gestas.Gesta gesta = task.gesta();
            if (gesta == null) return y;
            boolean done = task.done();
            Ui.panel(g, x - 2, y, w + 4, 45, done);
            g.fakeItem(this.icons.computeIfAbsent(gesta.icon(), dragonheroes.Growth::thing), x + 4, y + 6);
            Ui.fittedLeft(g, gesta.title(), x + 24, y + 6, w - 30, done ? 0xFFFFF0C8 : Ui.GOLD);
            Ui.fittedLeft(g, gesta.text(), x + 24, y + 15, w - 30, Ui.PALE);
            Ui.bar(g, x + 24, y + 25, w - 30, 6, task.have() / (float) gesta.need(), done ? 0x8AD87A : 0xE0A83A);
            Ui.smallCentered(g, Component.literal(done ? "✔" : task.have() + " / " + gesta.need()), x + 24 + (w - 30) / 2F, y + 25.5F, 0xFFFFFFFF);
            Ui.picture(g, Ui.RUNE, x + 23, y + 33, 8, 8, 0xFFFFFFFF);
            Ui.small(g, Component.literal("+" + Math.round(Gestas.runes(hero, gesta.week()) * dragonheroes.Dealings.wages(player()))), x + 33, y + 34, 0xFFFFE08A);
            if (gesta.week()) {
                Ui.smallRight(g, Component.literal("+"), x + w - 17, y + 34, 0xFFFFE08A);
                g.pose().pushMatrix();
                g.pose().translate(x + w - 15, y + 32);
                g.pose().scale(0.62F, 0.62F);
                g.fakeItem(this.icons.computeIfAbsent("dragon_heroes:golden_rune_3", dragonheroes.Growth::thing), 0, 0);
                g.pose().popMatrix();
            }
            return y + 48;
        }
    }

    // ---- what titles give

    /** "+3 % damage" and the like. */
    static List<Component> boosts(List<dragonheroes.Boost> boosts) {
        List<Component> all = new ArrayList<>();
        java.util.Set<String> told = new java.util.HashSet<>();
        for (dragonheroes.Boost b : boosts) {
            String path = b.attribute().getPath(), name = switch (path) {
                case "max_health" -> "health";
                case "attack_damage" -> "damage";
                case "armor_toughness" -> "toughness";
                case "movement_speed" -> "speed";
                case "knockback_resistance" -> "knockback";
                case "max_mana" -> "mana";
                case "safe_fall_distance" -> "safe_fall";
                case "jump_strength" -> "jump";
                case "burning_time" -> "burning";
                case "swim_speed" -> "swim";
                default -> path.endsWith("_power") ? "spells" : path;
            };
            if (!told.add(name)) continue;
            boolean share = b.operation() != net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE || name.equals("spells") || name.equals("knockback");
            double value = share ? b.amount() * 100 : b.amount();
            String number = (value > 0 ? "+" : "") + (value == Math.rint(value) || share ? String.valueOf(Math.round(value)) : String.valueOf(value)) + (share ? " %" : "");
            all.add(Component.literal(number + "  ").append(Ui.text(name)).withColor(0x8AD87A));
        }
        return all;
    }
}
