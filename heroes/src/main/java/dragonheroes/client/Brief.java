package dragonheroes.client;

import com.mojang.datafixers.util.Either;
import dragonheroes.DragonHeroes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Things say in a few lines what they are, and everything else while Shift is held. Whatever our mods write goes through here right before it is drawn, so that a search still finds all of it.
 * What the game itself says, and what somebody has written on a thing, stays as it is.
 */
@EventBusSubscriber(modid = DragonHeroes.ID, value = Dist.CLIENT)
public final class Brief {
    /** how broad it may get, one step after the other, until it fits */
    private static final int[] WIDE = {180, 240, 300, 380};
    /** where our own lines come from: only those are put away */
    private static final Pattern OURS = Pattern.compile("(iceandfire|spartan|dragon_|olympus_wrath|silvertools|dragonscales|bestiary\\.)");
    /** the lines of ours that are always told: how good it is, what it is called, which set it belongs to, how full it is */
    private static final Pattern SHORT = Pattern.compile("tier\\.dragon_relics\\..*|legend\\.dragon_relics\\..*|relic\\.dragon_relics\\..*|element\\.iceandfire\\.set|tooltip\\.dragon_relics\\.(set|house|wait|ready)|set\\.[a-z_]+\\.[a-z_]+"
            + "|tooltip\\.dragon_arsenal\\.(light|set|archer|archer_set|tower|buckler|ward)|tooltip\\.dragon_grimoires\\.(set|set\\.apprentice|set\\.sorcerer|set\\.archmage|scroll_tier\\..*|numbers|pages|gems)|tooltip\\.dragon_packs\\.(slots|on|off|hidden)|tooltip\\.olympus_wrath\\.(fury|thread\\.knot)|tooltip\\.dragon_skills\\.forged_by|tooltip\\.dragon_deep\\.tuned"
            + "|tooltip\\.spartan_weaponry_unofficial\\.(throwable\\.ammo|heavy_crossbow\\.loaded_bolt|weapon_oil\\.(uses|uses_remaining)|quiver_(capacity|collect_status|contains|ammo|none)|oiled.*)|item\\.dragon_dungeons\\.treasure_map\\.worth|item\\.[a-z_]+\\.smithing_template\\..*|entity\\..*|jukebox_song\\..*");
    private static final Pattern ELEMENT = Pattern.compile("element\\.iceandfire\\.(?!set|dragon_bonus)[a-z]+"), TRAIT = Pattern.compile("tooltip\\.spartan[a-z_]*\\.trait\\..*");
    private static final Pattern TRAITS = Pattern.compile("tooltip\\.spartan_weaponry_unofficial\\.(traits|description)"), PLAIN_ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_/.-]+");
    private static final Set<String> MAIN = Set.of("attribute.name.attack_damage", "attribute.name.attack_speed", "attribute.name.armor", "attribute.name.armor_toughness");
    private static final String MORE = "tooltip." + DragonHeroes.ID + ".more";
    private static Set<String> mods;

    private Brief() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTooltip(RenderTooltipEvent.GatherComponents event) {
        if (event.getItemStack().isEmpty() || event.getTooltipElements().size() < 2) return;
        Minecraft mc = Minecraft.getInstance();
        List<Either<FormattedText, TooltipComponent>> now = shapeAll(event.getItemStack(), event.getTooltipElements(), mc.hasShiftDown());
        event.getTooltipElements().clear();
        event.getTooltipElements().addAll(now);
        int wide = width(mc, null, now.stream().map(e -> (Component) (e.left().orElse(null) instanceof Component c ? c : Component.empty())).toList());
        if (event.getMaxWidth() <= 0 || event.getMaxWidth() > wide) event.setMaxWidth(wide);
    }

    /** The narrowest of a few widths with which all of it stays on the screen. */
    public static int width(Minecraft mc, @Nullable Component title, List<Component> lines) {
        int room = mc.getWindow().getGuiScaledHeight() - 14, most = mc.getWindow().getGuiScaledWidth() - 24;
        for (int wide : WIDE) {
            if (wide >= most) return most;
            int rows = title == null ? 0 : mc.font.split(title, wide).size();
            for (Component line : lines) rows += Math.max(1, mc.font.split(line, wide).size());
            if (rows * 10 <= room) return wide;
        }
        return Math.min(most, WIDE[WIDE.length - 1]);
    }

    public static List<Component> shape(ItemStack stack, List<Component> lines, boolean full) {
        if (stack.isEmpty() || lines.size() < 2) return lines;
        List<Component> out = new ArrayList<>();
        for (Either<FormattedText, TooltipComponent> e : shapeAll(stack, lines.stream().map(Either::<FormattedText, TooltipComponent>left).toList(), full)) out.add((Component) e.left().orElseThrow());
        return out;
    }

    private static List<Either<FormattedText, TooltipComponent>> shapeAll(ItemStack stack, List<Either<FormattedText, TooltipComponent>> all, boolean full) {
        Set<String> written = new HashSet<>();
        if (stack.get(DataComponents.LORE) instanceof net.minecraft.world.item.component.ItemLore lore) lore.styledLines().forEach(l -> written.add(l.getString()));
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) lines.add(i > 0 && all.get(i).left().orElse(null) instanceof Component c ? Line.of(stack, c, written) : new Line(all.get(i), Kind.KEEP, List.of()));
        // it has been here already
        if (lines.stream().anyMatch(l -> l.keys.contains(MORE) || l.kind == Kind.ENCHANTMENT && l.keys.stream().anyMatch(k -> k.endsWith(".desc")))) return all;
        if (!full) return brief(lines);
        List<Either<FormattedText, TooltipComponent>> out = full(lines, true, true);
        // a small screen: without the headings, and at last without what the enchantments do
        if (!fits(out)) out = full(lines, false, true);
        return fits(out) ? out : full(lines, false, false);
    }

    private static boolean fits(List<Either<FormattedText, TooltipComponent>> lines) {
        Minecraft mc = Minecraft.getInstance();
        int wide = Math.min(mc.getWindow().getGuiScaledWidth() - 24, WIDE[WIDE.length - 1]), rows = 0;
        for (Either<FormattedText, TooltipComponent> l : lines) rows += l.left().map(t -> Math.max(1, mc.font.split(t, wide).size())).orElse(2);
        return rows * 10 <= mc.getWindow().getGuiScaledHeight() - 14;
    }

    enum Kind {KEEP, TELL, BLANK, ENCHANTMENT, HEADER, ATTRIBUTE, MAIN, ELEMENT, TRAIT, HINT}

    private record Line(Either<FormattedText, TooltipComponent> what, Kind kind, List<String> keys) {
        static Line of(ItemStack stack, Component c, Set<String> written) {
            String text = c.getString();
            Set<String> keys = new LinkedHashSet<>();
            Brief.keys(c, keys);
            return new Line(Either.left(c), kind(stack, text, keys, written), List.copyOf(keys));
        }

        private static Kind kind(ItemStack stack, String text, Set<String> keys, Set<String> written) {
            if (written.contains(text)) return Kind.KEEP;
            if (text.isBlank()) return Kind.BLANK;
            if (keys.isEmpty()) return PLAIN_ID.matcher(text).matches() || mods().contains(text) || !ours(stack) ? Kind.KEEP : Kind.TELL;
            String key = keys.iterator().next();
            if (keys.stream().anyMatch(k -> k.startsWith("attribute.name.") || k.startsWith("attribute.modifier.") || k.startsWith("neoforge.modifier."))) return keys.stream().anyMatch(MAIN::contains) ? Kind.MAIN : Kind.ATTRIBUTE;
            if (key.startsWith("item.modifiers.") || key.startsWith("curios.modifiers.")) return Kind.HEADER;
            if (key.startsWith("enchantment.") && !key.endsWith(".desc")) return Kind.ENCHANTMENT;
            if (TRAITS.matcher(key).matches()) return Kind.HINT;
            if (TRAIT.matcher(key).matches()) return text.startsWith("-") ? Kind.TRAIT : Kind.TELL;
            if (ELEMENT.matcher(key).matches()) return Kind.ELEMENT;
            return !OURS.matcher(key).find() || SHORT.matcher(key).matches() ? Kind.KEEP : Kind.TELL;
        }

        private Component text() {
            return (Component) this.what.left().orElseThrow();
        }
    }

    /** Without keys there is nothing to go by but the thing itself: ours, or one that has got something of ours. */
    private static boolean ours(ItemStack stack) {
        return OURS.matcher(String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()))).find() || stack.getComponents().stream().anyMatch(c -> OURS.matcher(String.valueOf(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(c.type()))).find());
    }

    private static Set<String> mods() {
        if (mods == null) {
            mods = new HashSet<>();
            ModList.get().getMods().forEach(m -> mods.add(m.getDisplayName()));
            mods.add("Minecraft");
        }
        return mods;
    }

    private static void keys(Component c, Set<String> to) {
        if (c.getContents() instanceof TranslatableContents t) {
            to.add(t.getKey());
            for (Object o : t.getArgs()) if (o instanceof Component a) keys(a, to);
        }
        for (Component s : c.getSiblings()) keys(s, to);
    }

    private static List<Either<FormattedText, TooltipComponent>> brief(List<Line> lines) {
        List<Line> told = lines.stream().filter(l -> l.kind == Kind.TELL).toList();
        boolean traits = lines.stream().anyMatch(l -> l.kind == Kind.HINT), main = lines.stream().anyMatch(l -> l.kind == Kind.MAIN);
        long enchantments = lines.stream().filter(l -> l.kind == Kind.ENCHANTMENT).count();
        // a single short line takes no more room than the hint would
        boolean one = told.size() == 1 && told.getFirst().text().getString().length() <= 34 && !traits && enchantments == 0;
        boolean less = !told.isEmpty() && !one || traits, hint = less || enchantments > 0;
        List<Either<FormattedText, TooltipComponent>> out = new ArrayList<>();
        MutableComponent row = null, properties = null;
        int others = 0;
        for (Line l : lines) {
            switch (l.kind) {
                case KEEP, MAIN -> out.add(l.what);
                case TELL -> {
                    if (one) out.add(l.what);
                }
                case BLANK, HEADER -> {
                    if (!less) out.add(l.what);
                }
                case ATTRIBUTE -> {
                    if (!less || !main && others++ < 3) out.add(l.what);
                }
                case ELEMENT -> out.add(less ? Either.left(l.text().plainCopy().withStyle(l.text().getStyle())) : l.what);
                case ENCHANTMENT -> {
                    if (enchantments < 3) out.add(l.what);
                    else if (row == null) {
                        row = Component.empty().append(l.text());
                        out.add(Either.left(row));
                    } else row.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY)).append(l.text());
                }
                case TRAIT -> {
                    Component name = Component.literal(l.text().getString().replaceFirst("^-\\s*", "")).withStyle(ChatFormatting.GRAY);
                    if (properties == null) {
                        properties = Component.empty().append(name);
                        out.add(Either.left(properties));
                    } else properties.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY)).append(name);
                }
                case HINT -> {
                }
            }
        }
        if (hint) out.add(Either.left(Component.translatable(MORE, Component.literal("Shift").withStyle(ChatFormatting.GRAY)).withStyle(ChatFormatting.DARK_GRAY)));
        return out;
    }

    private static List<Either<FormattedText, TooltipComponent>> full(List<Line> lines, boolean headings, boolean explain) {
        List<Either<FormattedText, TooltipComponent>> out = new ArrayList<>();
        MutableComponent row = null, story = null, trait = null;
        Component last = null;
        for (Line l : lines) {
            // a sentence that was cut into narrow lines flows again
            if (l.kind == Kind.TELL && l.keys.isEmpty()) {
                if (story != null && last.getStyle().equals(l.text().getStyle())) story.append(" ").append(l.text().getString().strip());
                else {
                    story = Component.literal(l.text().getString()).withStyle(l.text().getStyle());
                    out.add(Either.left(story));
                }
                last = l.text();
                continue;
            }
            story = null;
            // what a property does stands behind its name; for which kind of blow it counts goes without saying
            if (l.kind == Kind.TELL && trait != null && TRAIT.matcher(l.keys.getFirst()).matches()) {
                String text = l.text().getString().strip();
                if (!text.startsWith("[")) trait.append(Component.literal((trait.getString().contains(":") ? " " : ": ") + text).withStyle(ChatFormatting.DARK_GRAY));
                continue;
            }
            trait = null;
            switch (l.kind) {
                case TRAIT -> out.add(Either.left(trait = Component.empty().append(l.text())));
                case HINT -> out.add(Either.left(Component.translatable(l.keys.getFirst(), "").withStyle(l.text().getStyle())));
                case BLANK, HEADER -> {
                    if (headings) out.add(l.what);
                }
                case ENCHANTMENT -> {
                    String about = l.keys.getFirst() + ".desc";
                    if (explain) {
                        out.add(!Language.getInstance().has(about) ? l.what : Either.left(Component.empty().append(l.text()).append(Component.literal(": ").withStyle(ChatFormatting.DARK_GRAY)).append(Component.translatable(about).withStyle(ChatFormatting.DARK_GRAY))));
                    } else if (row == null) out.add(Either.left(row = Component.empty().append(l.text())));
                    else row.append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY)).append(l.text());
                }
                default -> out.add(l.what);
            }
        }
        return out;
    }
}
