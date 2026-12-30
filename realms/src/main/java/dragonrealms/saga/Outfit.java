package dragonrealms.saga;

import dragonheroes.Growth;
import dragonheroes.Race;
import dragonrealms.bond.Arms;
import dragonrealms.bond.Soul;
import dragonrealms.faith.FaithContent;
import dragonrealms.faith.Regalia;
import dragonrealms.people.Guise;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Livelihood;
import dragonrealms.realm.Realm;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jspecify.annotations.Nullable;

/** What people wear and carry: out of their craft, their lineage, their level and what the place where they live is good at. Always the same for the same person. */
public final class Outfit {
    private static final boolean RELICS = ModList.get().isLoaded("dragon_relics");
    private static final String SPARTAN = "spartan_weaponry_unofficial:";
    /** the seven breaths, in the order of {@link #SCALES} */
    static final String[] ELEMENTS = {"fire", "ice", "lightning", "water", "plant", "earth", "wind"};
    private static final String[] SCALES = {"red", "blue", "electric", "abyssal", "verdant", "granite", "cirrus"}, PIECES = {"helmet", "chestplate", "leggings", "boots"}, ROBES = {"hat", "robe", "leggings", "boots"};
    /** browns, greys and dull greens: what people wear who walk a lot */
    private static final int[] LEATHERS = {0x6B4A2E, 0x4E3B2A, 0x7A5C3A, 0x3E4636, 0x54524C, 0x5E2F28, 0x2F3A4A, 0x8A7350, 0x443028, 0x586048};

    /** What things are made of, the better the higher. */
    enum Matter {
        WOOD("wooden", "wooden"), COPPER("copper", "copper"), IRON("iron", "iron"), STEEL("steel", "iron"), DIAMOND("diamond", "diamond"), NETHERITE("netherite", "netherite"), BONE("dragon_bone", "netherite"), DRAGONSTEEL("dragonsteel", "netherite");

        final String id, plain;

        Matter(String id, String plain) {
            this.id = id;
            this.plain = plain;
        }
    }

    private Outfit() {
    }

    // ---- how rich

    /** What they can afford, on the scale of the levels: arms are better where they are made. */
    private static int means(Saga s) {
        Guise g = s.guise;
        int e = s.level + Math.max(0, g.kind().rank()) - 1 + g.dice(130) % 7 - 3;
        if (g.race() == Race.DWARF || g.race() == Race.DRAGONBORN) e += 3;
        if (g.job().fights) e += 2;
        if (s.living != null) e += switch (s.living) {
            case ARMS -> 5;
            case CRAFT, MINING -> 3;
            case TRADE -> 2;
            default -> 0;
        };
        // the last ones have to be earned: no birth place makes up for it
        return Math.min(e, s.level + 6);
    }

    static Matter matter(int e) {
        return e < 5 ? Matter.COPPER : e < 21 ? Matter.IRON : e < 32 ? Matter.STEEL : e < 43 ? Matter.DIAMOND : e < 52 ? Matter.NETHERITE : e < 58 ? Matter.BONE : Matter.DRAGONSTEEL;
    }

    /** From 0 to 7, out of the name: what a weapon is worth in the hands of people. */
    public static float worth(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        String path = Arms.path(stack);
        float v = path.contains("dragonsteel") ? 7 : path.contains("dragon_bone") || path.contains("dragonbone") ? 6 : path.contains("netherite") || path.contains("dread") ? 5 : path.contains("diamond") ? 4 : path.contains("steel") ? 3 : path.contains("silver") ? 2.7F
                : path.contains("copper") || path.contains("bronze") || path.contains("golden") || path.contains("stone") || path.contains("leather") ? 1 : path.contains("wooden") ? 0.4F : 2;
        if (stack.isEnchanted()) v += 0.6F;
        return v;
    }

    /** One of the seven breaths that goes with their blood. */
    static String element(Guise g) {
        int d = g.dice(133) % 3;
        return switch (g.race()) {
            case DRAGONBORN, TIEFLING -> d == 0 ? "lightning" : "fire";
            case ELF, FAE -> d == 0 ? "wind" : "plant";
            case DWARF, STONEKIN, ORC -> d == 0 ? "fire" : "earth";
            case TRITON -> "water";
            case LYCAN -> d == 0 ? "ice" : "wind";
            case REVENANT -> "ice";
            case FELINE -> d == 0 ? "wind" : "lightning";
            case HUMAN -> ELEMENTS[g.dice(134) % ELEMENTS.length];
        };
    }

    // ---- which

    /** With what they fight hand to hand, by how they fight and what their people like. */
    static Arm arm(Guise g, Craft way) {
        Arm[] all = switch (way) {
            case BLADE -> switch (g.race()) {
                case HUMAN -> new Arm[]{Arm.LONGSWORD, Arm.SWORD, Arm.RAPIER, Arm.GREATSWORD, Arm.SABER, Arm.HALBERD};
                case ELF -> new Arm[]{Arm.SABER, Arm.KATANA, Arm.GLAIVE, Arm.LONGSWORD};
                case DWARF -> new Arm[]{Arm.BATTLEAXE, Arm.WARHAMMER, Arm.AXE, Arm.HAMMER};
                case ORC -> new Arm[]{Arm.BATTLEAXE, Arm.GREATSWORD, Arm.MACE, Arm.WARHAMMER};
                case FELINE -> new Arm[]{Arm.KATANA, Arm.SABER, Arm.RAPIER, Arm.DAGGER};
                case TIEFLING -> new Arm[]{Arm.SCYTHE, Arm.SABER, Arm.RAPIER, Arm.KATANA};
                case DRAGONBORN -> new Arm[]{Arm.GREATSWORD, Arm.HALBERD, Arm.LONGSWORD, Arm.PIKE};
                case LYCAN -> new Arm[]{Arm.BATTLEAXE, Arm.SABER, Arm.AXE, Arm.LONGSWORD};
                case FAE -> new Arm[]{Arm.RAPIER, Arm.DAGGER, Arm.GLAIVE};
                case STONEKIN -> new Arm[]{Arm.WARHAMMER, Arm.MACE, Arm.HAMMER};
                case REVENANT -> new Arm[]{Arm.SCYTHE, Arm.LONGSWORD, Arm.HALBERD};
                case TRITON -> new Arm[]{Arm.SPEAR, Arm.PIKE, Arm.SABER};
            };
            case SHIELD -> g.race() == Race.DWARF || g.race() == Race.STONEKIN ? new Arm[]{Arm.HAMMER, Arm.AXE, Arm.MACE} : g.race() == Race.ORC ? new Arm[]{Arm.AXE, Arm.MACE} : new Arm[]{Arm.SWORD, Arm.SPEAR, Arm.MACE, Arm.SWORD, Arm.HAMMER};
            case BOW -> new Arm[]{Arm.DAGGER, Arm.SABER, Arm.SWORD, Arm.AXE};
            case MAGIC -> new Arm[]{Arm.WAND};
            case FAITH -> new Arm[]{Arm.MACE, Arm.STAFF, Arm.HAMMER};
            case SHADOW -> new Arm[]{Arm.DAGGER, Arm.DAGGER, Arm.RAPIER, Arm.KATANA};
            case MINING -> new Arm[]{Arm.HAMMER, Arm.AXE, Arm.MACE};
            case WOOD -> new Arm[]{Arm.AXE, Arm.AXE, Arm.BATTLEAXE};
            case LAND -> new Arm[]{Arm.SPEAR, Arm.STAFF, Arm.SCYTHE, Arm.AXE};
            case FORGE -> new Arm[]{Arm.HAMMER, Arm.WARHAMMER, Arm.MACE};
            case TRADE -> new Arm[]{Arm.RAPIER, Arm.SABER, Arm.DAGGER};
            case ROAD -> new Arm[]{Arm.STAFF, Arm.SPEAR, Arm.SWORD, Arm.SABER};
        };
        return all[g.dice(131) % all.length];
    }

    /** What they have for those who are still far away, or null. */
    @Nullable
    private static Arm distant(Guise g, Craft way) {
        int d = g.dice(132) % 12;
        return switch (way) {
            case BOW -> g.race() == Race.DWARF || g.race() == Race.STONEKIN ? Arm.CROSSBOW : g.race() == Race.TRITON || g.race() == Race.ORC && d < 6 ? Arm.JAVELIN : d < 3 ? Arm.CROSSBOW : d < 8 || g.race() == Race.ELF ? Arm.LONGBOW : Arm.BOW;
            case SHADOW -> d < 7 ? Arm.KNIFE : d < 9 ? Arm.CROSSBOW : null;
            case ROAD, WOOD -> d < 4 ? Arm.BOW : d < 6 ? Arm.TOMAHAWK : null;
            case BLADE -> d < 2 ? g.race() == Race.ORC || g.race() == Race.DWARF || g.race() == Race.LYCAN ? Arm.TOMAHAWK : Arm.JAVELIN : null;
            default -> null;
        };
    }

    // ---- the things themselves

    private static ItemStack thing(String all) {
        return Growth.thing(all);
    }

    /** The first of several names that exists. */
    static ItemStack make(Arm arm, Matter m, String element) {
        String melee = arm.id;
        if (arm == Arm.WAND) return thing(m.ordinal() < Matter.STEEL.ordinal() ? "dragon_grimoires:apprentice_wand|minecraft:stick" : "dragon_grimoires:" + element + "_wand|dragon_grimoires:apprentice_wand|minecraft:stick");
        if (melee == null) return ItemStack.EMPTY;
        switch (arm) {
            case SWORD, AXE -> {
                return thing(m == Matter.DRAGONSTEEL ? "iceandfire:dragonsteel_" + element + "_" + melee : m == Matter.BONE ? "iceandfire:dragonbone_" + melee : m == Matter.STEEL ? "iceandfire:silver_" + melee + "|iron_" + melee : m.plain + "_" + melee);
            }
            case BOW -> {
                return thing(m == Matter.BONE || m == Matter.DRAGONSTEEL ? "iceandfire:dragonbone_bow|bow" : "bow");
            }
            case LONGBOW, CROSSBOW -> {
                String other = arm == Arm.LONGBOW ? "|bow" : "|crossbow";
                if (m == Matter.COPPER || arm == Arm.CROSSBOW && m == Matter.IRON) return thing(other.substring(1));
                return thing((m == Matter.DRAGONSTEEL ? "spartanfire:" + element + "_dragonsteel_" + melee : m == Matter.BONE ? "spartanfire:dragon_bone_" + melee : SPARTAN + melee + "_" + m.id + "_strengthened") + other);
            }
            default -> {
                boolean back = m == Matter.WOOD || arm.thrown();
                String of = m == Matter.DRAGONSTEEL ? "spartanfire:" + element + "_dragonsteel_" + melee : m == Matter.BONE ? "spartanfire:dragon_bone_" + melee : SPARTAN + (back ? melee + "_" + m.id : m.id + "_" + melee);
                return thing(arm.thrown() ? of : of + "|" + m.plain + (arm == Arm.BATTLEAXE ? "_axe" : arm == Arm.SPEAR || arm == Arm.PIKE ? "_spear" : "_sword"));
            }
        }
    }

    /** One of iron, of which nobody would ask where it comes from. */
    public static ItemStack common(Arm arm) {
        return make(arm, Matter.IRON, "fire");
    }

    /** What one learns with, and nobody gets hurt by. */
    public static ItemStack wooden(Arm arm) {
        return switch (arm) {
            case BOW, LONGBOW, CROSSBOW, KNIFE, TOMAHAWK, JAVELIN, WAND, HOLY, FISTS, TOOL -> thing("wooden_sword");
            case SWORD, AXE -> thing("wooden_" + arm.id);
            default -> make(arm, Matter.WOOD, "fire");
        };
    }

    /** The tool of a craft: pickaxe, axe, hoe or hammer, of what they can afford. */
    public static ItemStack tool(Saga s, Craft craft) {
        Matter m = matter(means(s));
        String kind = switch (craft) {
            case MINING -> "pickaxe";
            case WOOD -> "axe";
            case LAND -> "hoe";
            default -> "";
        };
        if (kind.isEmpty()) return craft == Craft.FORGE ? thing("dragon_realms:smith_hammer") : ItemStack.EMPTY;
        return thing(m == Matter.DRAGONSTEEL ? "iceandfire:dragonsteel_" + element(s.guise) + "_" + kind : m == Matter.BONE ? "iceandfire:dragonbone_" + kind : m == Matter.COPPER ? "stone_" + kind : m.plain + "_" + kind);
    }

    public static ItemStack tool(Soul soul, Craft craft) {
        var server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? ItemStack.EMPTY : tool(Sagas.of(server, soul), craft);
    }

    /** What somebody of this level, craft and lineage has in that place of the gear. */
    static ItemStack usual(Saga s, int place) {
        Guise g = s.guise;
        if (g.age().child()) return ItemStack.EMPTY;
        int e = means(s);
        Matter m = matter(e);
        Craft way = s.arms();
        ItemStack stack = switch (place) {
            case Soul.WEAPON -> make(arm(g, way), m, element(g));
            case Soul.SIDE -> side(s, way, m);
            case Soul.BOW -> {
                Arm far = distant(g, way);
                yield far == null ? ItemStack.EMPTY : make(far, m, element(g));
            }
            case Soul.HEAD, Soul.CHEST, Soul.LEGS, Soul.FEET -> armour(s, way, place, e);
            default -> ItemStack.EMPTY;
        };
        return finish(s, stack, place, e);
    }

    private static ItemStack side(Saga s, Craft way, Matter m) {
        Guise g = s.guise;
        Arm arm = arm(g, way);
        if (way == Craft.MAGIC) return thing(m.ordinal() < Matter.STEEL.ordinal() ? "dragon_grimoires:novice_grimoire|book" : "dragon_grimoires:" + element(g) + "_grimoire|book");
        // only those who live for it heal with it; the others are just people who pray
        if (way == Craft.FAITH) return s.calling() == Craft.FAITH ? new ItemStack(FaithContent.SYMBOLS.get(g.faith()).get()) : ItemStack.EMPTY;
        if (arm.two()) return ItemStack.EMPTY;
        if (arm == Arm.DAGGER && way != Craft.BOW) return thing(SPARTAN + (m.ordinal() >= Matter.BONE.ordinal() ? "netherite" : m.id) + "_parrying_dagger");
        // whoever works under falling rocks knows what a shield is good for
        if (way != Craft.SHIELD && way != Craft.MINING && !(way == Craft.BLADE && g.dice(135) % 2 == 0)) return ItemStack.EMPTY;
        // a duellist has a small one, whoever stands in front of the others one like a door
        String ours = m == Matter.WOOD ? null : (m == Matter.DRAGONSTEEL ? element(g) + "_dragonsteel_" : m == Matter.BONE ? element(g) + "_scale_" : m.plain + "_") + (way == Craft.BLADE ? "buckler" : "tower");
        if (ours != null && g.dice(142) % 4 > 0 && thing("dragon_arsenal:" + ours + "|shield") instanceof ItemStack one && !one.is(Items.SHIELD)) return one;
        ItemStack shield = new ItemStack(Items.SHIELD);
        shield.set(DataComponents.BASE_COLOR, DyeColor.values()[new int[]{12, 13, 14, 15, 7, 11, 9, 1}[g.dice(136) % 8]]);
        return shield;
    }

    private static ItemStack armour(Saga s, Craft way, int place, int e) {
        Guise g = s.guise;
        String piece = PIECES[place];
        ArmorType type = switch (place) {
            case Soul.HEAD -> ArmorType.HELMET;
            case Soul.CHEST -> ArmorType.CHESTPLATE;
            case Soul.LEGS -> ArmorType.LEGGINGS;
            default -> ArmorType.BOOTS;
        };
        if (g.job() == Job.PRIEST && place <= Soul.CHEST) return Regalia.piece(g.faith(), type);
        if (g.job() == Job.KNIGHT && g.faith() != Faith.OLD) return Regalia.plate(g.faith(), type);
        // one piece after the other; and many like to show their face
        if (e < new int[]{12, 2, 9, 5}[place] || place == Soul.HEAD && g.dice(137) % 5 < 3) return ItemStack.EMPTY;
        if (way == Craft.MAGIC) {
            String robe = e < 14 ? "dragon_grimoires:apprentice_" + ROBES[place] : e < 24 ? "dragon_arsenal:sorcerer_" + piece : e < 56 ? "dragon_grimoires:" + element(g) + "_" + ROBES[place] : "dragon_arsenal:" + element(g) + "_archmage_" + piece;
            return thing(robe + "|dragon_grimoires:apprentice_" + ROBES[place] + "|leather_" + piece);
        }
        boolean light = !way.fights || way == Craft.BOW || way == Craft.SHADOW || way == Craft.FAITH;
        int at = light ? e - 6 : e;
        int i = java.util.Arrays.asList(ELEMENTS).indexOf(element(g));
        if (at >= 56 && !light) return thing("iceandfire:dragonsteel_" + ELEMENTS[i] + "_" + piece + "|netherite_" + piece);
        // whoever lives from being quick does not put on plates
        if (way == Craft.SHADOW || way == Craft.BOW) {
            boolean bow = way == Craft.BOW;
            String ours = at >= 48 ? ELEMENTS[i] + (bow ? "_archer_mail_" : "_mail_") : at >= 34 ? ELEMENTS[i] + (bow ? "_archer_hide_" : "_hide_") : at >= 24 ? bow ? "diamond_archer_" : "shade_" : at >= 14 ? bow ? "iron_archer_" : "scout_"
                    : (new String[]{"leather", "copper", "leather", "gold"}[g.dice(139) % (at < 6 ? 3 : 4)]) + (bow ? "_archer_" : "_light_");
            return thing("dragon_arsenal:" + ours + piece + (at >= 48 ? "|netherite_" : at >= 34 ? "|diamond_" : at >= 14 ? "|chainmail_" : "|leather_") + piece);
        }
        if (at >= 48) return thing((g.race() == Race.TRITON ? "iceandfire:tide_deepblue_" : "iceandfire:armor_" + SCALES[i] + "_") + piece + "|netherite_" + piece);
        if (light && at >= 24) return thing("iceandfire:" + new String[]{"forest", "frost", "mountain"}[g.dice(138) % 3] + "_troll_leather_" + piece + "|chainmail_" + piece);
        if (at >= 42) return thing("netherite_" + piece);
        if (at >= 32) return thing("diamond_" + piece);
        if (at >= 19) return thing(g.dice(139) % 3 == 0 ? "iceandfire:armor_silver_metal_" + piece + "|iron_" + piece : "iron_" + piece);
        if (at >= 11) return thing((g.dice(139) % 4 == 0 ? "copper_" : "chainmail_") + piece);
        ItemStack leather = thing("leather_" + piece);
        int dye = LEATHERS[g.dice(140 + (g.dice(141) % 3 == 0 ? place : 0)) % LEATHERS.length];
        leather.set(DataComponents.DYED_COLOR, new DyedItemColor(dye));
        return leather;
    }

    /** What the experienced ones have had done to their things. */
    private static ItemStack finish(Saga s, ItemStack stack, int place, int e) {
        if (stack.isEmpty() || e < 24) return stack;
        Guise g = s.guise;
        if (RELICS && s.level >= 52 && place <= Soul.BOW && g.dice(150 + place) % 3 > 0) Temper.on(stack, s.level >= 58, g.dice(170 + place));
        if (g.dice(160 + place) % 3 == 0 && e < 45) return stack;
        int much = Math.min(4, 1 + (e - 24) / 11);
        Arm arm = Arm.of(stack);
        if (place <= Soul.FEET) enchant(stack, Enchantments.PROTECTION, Math.max(1, much - 1));
        else if (place == Soul.BOW && arm.shoots()) enchant(stack, arm == Arm.CROSSBOW ? Enchantments.PIERCING : Enchantments.POWER, much);
        else if (place == Soul.WEAPON && !arm.casts()) enchant(stack, Enchantments.SHARPNESS, much);
        return stack;
    }

    static void enchant(ItemStack stack, ResourceKey<Enchantment> what, int level) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) stack.enchant(server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(what), level);
    }

    /** Only loaded together with Dragon Relics. */
    private static final class Temper {
        static void on(ItemStack stack, boolean legend, int seed) {
            if (dragonrelics.gear.Gear.flags(stack) == 0) return;
            ItemStack done = dragonrelics.gear.Gear.temper(stack.copy(), legend ? dragonrelics.Tier.EPIC : dragonrelics.Tier.RARE, RandomSource.create(seed));
            if (dragonrelics.gear.Gear.of(done) != null) dragonrelics.gear.Gear.put(stack, dragonrelics.gear.Gear.of(done));
        }
    }

    /** What a smith of that skill makes for somebody who has outgrown what they carry: of the next better thing, or nothing if there is no need. */
    public static ItemStack better(Saga s, int smith) {
        ItemStack now = s.gear(Soul.WEAPON);
        if (s.gift(Soul.WEAPON) || Arm.of(now).casts() || now.isEmpty()) return ItemStack.EMPTY;
        int[] skill = {0, 0, 0, 10, 24, 38}, level = {0, 0, 5, 13, 24, 35};
        for (int i = Matter.NETHERITE.ordinal(); i >= Matter.IRON.ordinal(); i--) {
            if (smith < skill[i] || s.level < level[i]) continue;
            ItemStack made = make(arm(s.guise, s.arms()), Matter.values()[i], element(s.guise));
            if (made.isEmpty() || worth(made) <= worth(now) + 0.3F) return ItemStack.EMPTY;
            if (now.isEnchanted()) made.set(DataComponents.ENCHANTMENTS, now.getEnchantments());
            return made;
        }
        return ItemStack.EMPTY;
    }

    /** Puts a spell on a weapon that has none. @return whether it was possible */
    public static boolean bewitch(ItemStack stack, int level) {
        Arm arm = Arm.of(stack);
        if (stack.isEmpty() || stack.isEnchanted() || arm.casts() || arm == Arm.FISTS || arm == Arm.TOOL) return false;
        enchant(stack, arm == Arm.CROSSBOW ? Enchantments.PIERCING : arm.shoots() ? Enchantments.POWER : Enchantments.SHARPNESS, Math.clamp(level, 1, 4));
        return true;
    }

    // ---- for bodies

    /**
     * Fills the gear of somebody who goes out into the world from what they own; nothing is changed if they have something already.
     *
     * @param realm where they come from, or null for those who belong nowhere
     */
    public static void outfit(ServerLevel level, Soul soul, @Nullable Realm realm) {
        if (soul.realm == null && realm != null) soul.realm = realm;
        if (!soul.gear.isEmpty()) return;
        Saga s = Sagas.of(level.getServer(), soul);
        for (int i = 0; i < Saga.GEAR; i++) {
            ItemStack stack = s.gear(i);
            if (!stack.isEmpty() && Arms.fits(i, stack)) soul.gear.setItem(i, stack.copy());
        }
    }

    /** For this one meeting they are worth as much as somebody of that level, whatever they are; 0 for what they really are. To be called before the body is made. */
    public static void fit(Soul soul, int level) {
        soul.fit = Math.clamp(level, 0, Saga.MOST);
    }

    /** What a common blow of somebody of that level is worth, with a sword of iron. */
    public static double blow(int level) {
        return 2.5 + level * 0.15;
    }
}
