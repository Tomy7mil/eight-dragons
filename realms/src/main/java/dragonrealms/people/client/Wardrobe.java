package dragonrealms.people.client;

import dragonheroes.Look;
import dragonheroes.Race;
import dragonrealms.people.Guise;
import dragonrealms.realm.Faith;
import dragonrealms.realm.Job;
import dragonrealms.realm.Kind;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Chooses body, face, hair and clothes for everybody: the same person always gets the same ones. */
final class Wardrobe {
    private static final int[] SKINS = {0xF2CDA8, 0xE8B88E, 0xDCA67A, 0xC89068, 0xB07A50, 0x8C5A3A, 0x6A4028, 0xF6D8BC, 0xE4B490, 0xD49C74, 0x9C6A46, 0x553220},
            HAIRS = {0x2A2220, 0x3A2A20, 0x4A3020, 0x6A4428, 0x7A5030, 0xA87840, 0xC89C58, 0xD8B878, 0x9A4422, 0x5A2A1C, 0x1E1C20}, GREY = {0x9A948C, 0xC8C4BC, 0xE0DCD4, 0x7A746C},
            EYES = {0x5A3A20, 0x6A4A28, 0x3A7AB8, 0x4A8A4A, 0x7A7A80, 0x4A90A0, 0x8A6A30}, LEATHERS = {0x6A4428, 0x4A3222, 0x8A6A48, 0x3A2E28, 0x7A5638};
    /** what plain people can pay for, and what the rich wear */
    private static final int[] PLAIN = {0x7A4A36, 0x5E6E44, 0x4E6478, 0x8A7048, 0xA89870, 0x6E5A6A, 0x5A5650, 0x9A6A42, 0x6A7A6A, 0xB0A486, 0x84523E, 0x4A5A4A}, RICH = {0x8A2430, 0x2A4A8A, 0x2E6A4A, 0x5E2E6E, 0xA8641E, 0x1E5A66, 0x6A1E3A, 0x3A3A4A},
            LINEN = {0xE4DAC4, 0xD8C8A4, 0xC8BCA8, 0xEEE8DA, 0xBCAE90}, LIVERY = {0x8A2430, 0x244A8A, 0x2E6A3A, 0x6A3A8A, 0xB07A24, 0x3A3A44, 0x1E6A74, 0x7A3A20}, TRIM = {0xE8C868, 0xE8E4DC, 0xD8A850, 0xC8D0DC};
    private static final int GOLD = 0xD0A048, STEEL = 0xB4BAC4;
    private static final String[] HAIR_M = {"crop", "part", "bowl", "curly", "bald", "shaven", "long", "tied", "swept"}, HAIR_F = {"loose", "braid", "bun", "bob", "curls", "crown", "tied"}, BEARDS = {"", "", "stubble", "stubble", "short", "short", "moustache", "goatee", "long", "chops", "full"};
    /** they hide the hair above, so what is under them must be short */
    private static final List<String> CLOSED = List.of("hood", "cowl", "rag", "headscarf", "coif", "sallet", "nasal", "kettle");
    private static final List<String> SOFT = List.of("hood", "cowl", "rag", "headscarf", "bandana", "coif", "wreath", "circlet", "band", "crown", "zucchetto", "");

    private Wardrobe() {
    }

    private static int any(Random dice, int... all) {
        return all[dice.nextInt(all.length)];
    }

    private static String any(Random dice, String... all) {
        return all[dice.nextInt(all.length)];
    }

    static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 0; s <= 16; s += 8) r |= Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        return r;
    }

    /** What an outfit asks for: its name, the cloths, and the hats that go with it. */
    private record Wear(String outfit, int a, int b, int metal, String... hats) {
    }

    private static Wear wear(Guise g, Random dice) {
        int plain = any(dice, PLAIN), other = any(dice, PLAIN), linen = any(dice, LINEN), rich = any(dice, RICH);
        // every lineage has colours that it likes
        if (dice.nextInt(5) < 2) plain = mix(g.race().color, 0x4A4038, 0.45F + dice.nextFloat() * 0.2F);
        if (g.faith() == Faith.SATANIC && dice.nextInt(3) == 0) plain = mix(plain, 0x1E1A20, 0.55F);
        String scarf = g.woman() ? "headscarf" : "cap";
        return switch (g.job()) {
            case FARMER -> new Wear("farmer_" + dice.nextInt(3), plain, dice.nextBoolean() ? linen : other, STEEL, "straw", "straw", "felt", scarf, "");
            case COOK -> new Wear("cook_" + dice.nextInt(3), plain, linen, STEEL, "coif", "coif", scarf, "");
            case MERCHANT -> new Wear("merchant_" + dice.nextInt(3), rich, dice.nextBoolean() ? linen : plain, GOLD, "beret", "felt", "turban", "beret", "");
            case SMITH -> new Wear("smith_" + dice.nextInt(2), plain, other, STEEL, "bandana", "cap", "", "");
            case MINER -> new Wear("miner_" + dice.nextInt(2), plain, other, STEEL, "helmet_lamp", "helmet_lamp", "cap");
            case MAGE -> new Wear("mage_" + dice.nextInt(3), rich, dice.nextBoolean() ? linen : any(dice, RICH), dice.nextInt(3) == 0 ? STEEL : GOLD, "wizard", "wizard", "hood", "");
            case TAMER -> new Wear("tamer_" + dice.nextInt(2), plain, other, GOLD, "bandana", "furcap", "band", "");
            case HUNTER -> new Wear("hunter_" + dice.nextInt(2), mix(plain, 0x4A5E34, 0.5F), other, STEEL, "hood", "hood", "felt", "");
            case PRIEST -> switch (g.faith()) {
                case CATHOLIC -> dice.nextInt(5) < 3 ? new Wear("priest_catholic_0", 0x26242A, 0x3A3840, GOLD, g.woman() ? "headscarf" : "zucchetto") : new Wear("priest_catholic_1", 0xF0ECE0, 0xF0ECE0, GOLD, g.woman() ? "headscarf" : "zucchetto");
                case SATANIC -> new Wear("priest_satanic_" + dice.nextInt(2), 0x241E24, 0xA01E28, dice.nextBoolean() ? GOLD : STEEL, "cowl", "cowl", "");
                case OLD -> new Wear("priest_old_0", mix(0x4E6A3C, g.race().color, 0.25F), 0x8A6A3A, GOLD, "wreath", "wreath", "hood");
            };
            case LORD -> new Wear("lord_" + dice.nextInt(2), rich, any(dice, RICH), GOLD, "crown", "circlet");
            case BEGGAR -> new Wear("beggar_" + dice.nextInt(2), mix(plain, 0x5A4E42, 0.5F), mix(other, 0x4A4038, 0.5F), STEEL, "rag", "rag", "");
            case GUARD, KNIGHT -> guard(g);
        };
    }

    private static Wear guard(Guise g) {
        String sign = switch (g.faith()) {
            case CATHOLIC -> "cross";
            case SATANIC -> "star";
            case OLD -> switch (g.race()) {
                case HUMAN -> "crown";
                case ELF -> "tree";
                case DWARF, STONEKIN -> "hill";
                case ORC -> "axe";
                case DRAGONBORN, TIEFLING -> "flame";
                case FELINE -> "paw";
                case LYCAN -> "moon";
                case TRITON -> "wave";
                case FAE -> "rose";
                case REVENANT -> "skull";
            };
        };
        int a = LIVERY[g.livery() % LIVERY.length], b = TRIM[(g.livery() / LIVERY.length * 2 + g.livery()) % TRIM.length];
        if (g.faith() == Faith.CATHOLIC) {
            a = g.livery() % 2 == 0 ? 0xECE6D8 : 0x8A2430;
            b = g.livery() % 2 == 0 ? 0xA8242E : 0xE8C868;
        } else if (g.faith() == Faith.SATANIC) {
            a = 0x231D22;
            b = 0xB8222C;
        }
        int metal = g.faith() == Faith.SATANIC ? 0x6A6670 : g.race() == Race.ELF ? 0xC8C89A : g.race() == Race.DRAGONBORN || g.race() == Race.FELINE ? 0xC09048 : g.race() == Race.ORC || g.race() == Race.REVENANT ? 0x7E7C78 : STEEL;
        String[] hats = switch (g.race()) {
            case HUMAN -> g.kind().walled() ? new String[]{"sallet", "nasal", "sallet"} : new String[]{"kettle", "nasal"};
            case DWARF -> new String[]{"nasal", "nasal", "kettle"};
            case ELF -> new String[]{"leafhelm"};
            default -> new String[]{"band", "band", ""};
        };
        return new Wear(g.job() != Job.KNIGHT ? "guard_" + sign : g.faith() == Faith.CATHOLIC ? "knight" : "knight_" + sign, a, b, metal, hats);
    }

    /** The same clothes in good and in bad times: faded and grey where there is nothing, in fuller colours and with some gold where all goes well. @param means 0 ruined to 4 rich */
    static Recipe of(Guise g, int means) {
        Recipe r = of(g);
        if (means == 2 || g.job().fights || g.age().child()) return r;
        List<Integer> colors = new java.util.ArrayList<>(r.colors());
        Random dice = new Random(g.seed() ^ 0x3EA5);
        if (means < 2) {
            float worn = means == 0 ? 0.62F : 0.38F;
            colors.set(3, mix(colors.get(3), 0x7A6E60, worn));
            colors.set(4, mix(colors.get(4), 0x8A7E6C, worn));
            colors.set(5, mix(colors.get(5), 0x5A5048, worn * 0.7F));
            if (g.job() != Job.LORD) colors.set(7, mix(colors.get(7), 0x6A625A, worn));
        } else if (g.job() != Job.BEGGAR) {
            // not everybody buys a new coat at once
            if (dice.nextInt(5) < (means == 4 ? 4 : 2)) colors.set(3, mix(colors.get(3), any(dice, RICH), means == 4 ? 0.7F : 0.5F));
            colors.set(4, mix(colors.get(4), 0xF4ECD8, 0.25F));
            if (means == 4) colors.set(7, GOLD);
        }
        return new Recipe(r.look(), r.slim(), r.layers(), List.copyOf(colors), r.wide(), r.figure(), r.beardless());
    }

    /** Those of the story always look the same. */
    @org.jspecify.annotations.Nullable
    private static Recipe told(Guise g) {
        long soul = g.seed();
        if (soul == dragonrealms.tale.Teller.CASILDA) return new Recipe(null, true, List.of("body/skin_f_slim", "face/f8", "hair/bun", "outfit/mage_2_f_slim"), List.of(0, 0xE4B490, 0xD8D4CC, 0x2C3658, 0xE4DAC4, 0x4A3426, 0x4A6A8A, GOLD, 0xC47A6A), 0.95F, Builds.of(g), true);
        if (soul == dragonrealms.tale.Teller.LOPE) return new Recipe(null, false, List.of("body/skin_m", "face/m2", "hair/curly", "beard/stubble", "outfit/hunter_1_m", "hat/felt"), List.of(0, 0xDCA67A, 0x7A4420, 0x5E6E3A, 0xD8B878, 0x6A4628, 0x5A3A22, STEEL, 0xB87A62), 0.98F, Builds.of(g), false);
        if (soul == dragonrealms.tale.Teller.CLOCK) return new Recipe(null, false, List.of("body/skin_m", "face/m8", "hair/part", "beard/moustache", "outfit/merchant_1_m"), List.of(0, 0xE8B88E, 0xB8B4AC, 0x26242E, 0x6A1E2A, 0x2A221E, 0x5A6470, GOLD, 0xB47868), 0.94F, Builds.of(g), false);
        return null;
    }

    static Recipe of(Guise g) {
        Recipe told = told(g);
        if (told != null) return told;
        return dress(g, g.age().child() ? small(g, new Random(g.seed() ^ 0x51ED)) : wear(g, new Random(g.seed() ^ 0x51ED)));
    }

    /** Children wear what others have outgrown. */
    private static Wear small(Guise g, Random dice) {
        if (g.age() == dragonrealms.people.Age.BABY) return new Wear("swaddle", any(dice, 0xE0D4BC, 0xC4D2E0, 0xE0C4C0, 0xCCD8BC), 0xF4EEE2, GOLD, "coif");
        int cloth = dice.nextInt(3) == 0 ? mix(any(dice, RICH), 0xE4DAC4, 0.25F) : any(dice, PLAIN), other = dice.nextBoolean() ? any(dice, LINEN) : any(dice, PLAIN);
        if (dice.nextInt(5) < 2) cloth = mix(g.race().color, 0x6A6058, 0.35F);
        return new Wear("farmer_" + dice.nextInt(3), cloth, other, STEEL, "", "", "", "", g.woman() ? "headscarf" : "cap", "straw");
    }

    private static Recipe dress(Guise g, Wear wear) {
        Random dice = new Random(g.seed() * 31 + 5);
        Look look = g.look();
        boolean chimera = g.race() != g.other(), child = g.age().child(), woman = g.woman();
        // the hide of a chimera is that of one of the two, in a colour between both
        Race race = chimera ? g.blood().parts().get(dragonheroes.Mix.Trait.HIDE) : g.race();
        String sex = woman ? "f" : "m";
        int main = chimera ? look.mainColor() : race.mains[g.main()], accent = race == g.race() ? race.accents[g.accent()] : g.blood().second().accentColor(), n = dice.nextInt(10);
        if (child) n = 0;
        // rulers and priests are seldom young, guards seldom old
        if (g.job() == Job.LORD || g.job() == Job.PRIEST) n = Math.max(n, dice.nextInt(10));
        if (g.job().fights && n > 7) n -= 5;
        boolean old = n >= 8 || (n == 4 || n == 7) && dice.nextInt(5) < 2;
        int skin = any(dice, SKINS), hair = old ? any(dice, GREY) : any(dice, HAIRS), eyes = any(dice, EYES);
        String hide = "skin";
        boolean hairy = true;
        switch (race) {
            case ELF -> {
                skin = main;
                hair = old ? 0xE0DCD4 : any(dice, 0xD8B878, 0xC89C58, 0x4A3020, 0xB0B8C8, 0x9A4422, 0x2A2220, 0xE8E0D0);
                eyes = mix(accent, 0x3A7AB8, 0.3F);
            }
            case DWARF -> hair = woman || chimera ? any(dice, 0xB8441C, 0x7A4420, 0xD8A850, 0x3A2A22) : main;
            case ORC -> {
                skin = main;
                hair = any(dice, 0x1E1A18, 0x2A2220, 0x3A2A20, 0x5A5652);
                eyes = any(dice, 0xC8A030, 0xB04020, 0x6A4A28);
            }
            case TIEFLING -> {
                skin = main;
                hair = any(dice, 0x1A1618, 0x2A1A2A, 0x5A1A24, 0xD8D0D8, 0x3A2A5A);
                eyes = any(dice, 0xF0C030, 0xF06A2A, 0xE8E0D0);
            }
            case TRITON -> {
                hide = "gills";
                skin = main;
                hair = mix(accent, 0x103040, 0.35F);
                eyes = accent;
            }
            case FAE -> {
                skin = mix(any(dice, 0xF6D8BC, 0xF2CDA8, 0xDCA67A, 0xB07A50), main, 0.22F);
                hair = mix(main, 0xFFFFFF, 0.1F);
                eyes = accent;
            }
            case DRAGONBORN -> {
                hide = "scales";
                skin = main;
                eyes = any(dice, 0xF0C030, 0xF08A2A, 0x8AE06A);
                hairy = false;
            }
            case FELINE, LYCAN -> {
                hide = "fur";
                skin = main;
                eyes = any(dice, 0xF0C840, 0x8AD84A, 0x5AC8E8, 0xE8903A);
                hairy = false;
            }
            case REVENANT -> {
                hide = "bone";
                skin = main;
                eyes = accent;
                hairy = dice.nextInt(3) == 0;
                hair = any(dice, 0xD8D4CC, 0x8A8478, 0x2A2624);
            }
            case STONEKIN -> {
                hide = "stone";
                skin = main;
                eyes = accent;
                hairy = false;
            }
            default -> {
            }
        }
        // who has a little of another hide shows it in the skin
        if (chimera && hide.equals("skin") && race != Race.ELF && race != Race.ORC && race != Race.TIEFLING) skin = mix(skin, look.mainColor(), 0.14F);
        boolean slim = woman || child || race == Race.ELF || race == Race.FAE || race == Race.REVENANT;
        String hat = wear.hats[dice.nextInt(wear.hats.length)];
        // horns, feelers and crests come through cloth, but not through a brim or a helmet
        if ((chimera || race != Race.HUMAN && race != Race.ELF && race != Race.DWARF) && !SOFT.contains(hat))
            hat = g.job().fights ? "band" : g.job() == Job.MAGE ? "hood" : g.job() == Job.LORD ? "circlet" : dice.nextBoolean() ? "bandana" : "";
        if (!hairy && (hat.equals("coif") || hat.equals("headscarf") || hat.equals("crown"))) hat = hat.equals("crown") ? "circlet" : "bandana";
        List<String> layers = new ArrayList<>();
        layers.add("body/" + hide + "_" + sex + (slim ? "_slim" : ""));
        layers.add(!hide.equals("skin") ? "face/" + hide + "_" + sex + n % 3 : child ? "face/kid_" + sex + dice.nextInt(4) : "face/" + sex + n);
        if (hairy) {
            String style = woman ? any(dice, HAIR_F) : any(dice, HAIR_M);
            if (!child && g.job() == Job.PRIEST && !woman && g.faith() == Faith.CATHOLIC && dice.nextInt(3) == 0) style = "tonsure";
            if (CLOSED.contains(hat)) style = woman ? "veiled" : style.equals("bald") ? "bald" : "crop";
            else if (child && (style.equals("bald") || style.equals("shaven"))) style = "bowl";
            else if (!hat.isEmpty() && (style.equals("bun") || style.equals("crown"))) style = "bob";
            layers.add("hair/" + style);
            // the beards of dwarves come with their lineage; elves, the small folk and others have none
            boolean beards = !woman && !child && (race == Race.HUMAN || race == Race.TIEFLING);
            String beard = beards ? any(dice, BEARDS) : "";
            if (beards && old && dice.nextBoolean()) beard = any(dice, "full", "long");
            if (beards && g.job() == Job.MAGE && dice.nextInt(3) > 0) beard = "long";
            if (hat.equals("sallet") && !beard.isEmpty()) beard = "short";
            if (!beard.isEmpty()) layers.add("beard/" + beard);
        }
        layers.add("outfit/" + wear.outfit + "_" + sex + (slim ? "_slim" : ""));
        if (!hat.isEmpty()) layers.add("hat/" + hat);
        int lips = mix(skin, 0xB03A3A, race == Race.HUMAN || race == Race.ELF || race == Race.DWARF || race == Race.FAE ? 0.45F : 0.18F);
        float wide = (woman ? 0.93F : 0.965F) * (0.97F + dice.nextFloat() * 0.07F);
        if (race == Race.ELF) wide *= 0.96F;
        else if (race == Race.ORC || race == Race.STONEKIN || race == Race.DWARF) wide *= 1.05F;
        return new Recipe(look, slim, layers, List.of(0, skin, hair, wear.a, wear.b, any(dice, LEATHERS), eyes, wear.metal, lips), wide, Builds.of(g), woman || child);
    }

    // ---- the villagers of the game

    static Recipe villager(String trade, String land, long seed) {
        Random dice = new Random(seed * 17 + 3);
        Job job = switch (trade) {
            case "armorer", "toolsmith", "weaponsmith" -> Job.SMITH;
            case "butcher" -> Job.COOK;
            case "cartographer", "trader" -> Job.MERCHANT;
            case "cleric" -> Job.PRIEST;
            case "fletcher" -> Job.HUNTER;
            case "leatherworker" -> Job.TAMER;
            case "librarian" -> Job.MAGE;
            case "mason" -> Job.MINER;
            default -> Job.FARMER;
        };
        Guise g = new Guise(job, Race.HUMAN, Faith.OLD, Kind.HAMLET, dice.nextBoolean(), 0, 0, 0, 0, seed);
        int[] dyes = switch (land) {
            case "desert" -> new int[]{0xD8C090, 0xC89A5A, 0xE4D8B8, 0xA85A34, 0x6A8A8A};
            case "savanna" -> new int[]{0xB8582E, 0xD8963A, 0x8A3A2A, 0xC8A86A, 0x5A6A3A};
            case "snow" -> new int[]{0x4A6A8A, 0x8A9AA8, 0x6A3A3A, 0xC8CCD0, 0x3A4A5E};
            case "taiga" -> new int[]{0x5A4A6A, 0x6A4A34, 0x4A5E4A, 0x7A3A34, 0x8A7A5A};
            case "jungle" -> new int[]{0x4A8A4A, 0xC8A83A, 0x3A6A5A, 0xA86A3A, 0xD8C88A};
            case "swamp" -> new int[]{0x5A6A4A, 0x6A5A6A, 0x4A5650, 0x7A6A4A, 0x3E4E3E};
            default -> PLAIN;
        };
        int a = any(dice, dyes), b = dice.nextBoolean() ? any(dice, LINEN) : any(dice, dyes);
        String warm = switch (land) {
            case "snow", "taiga" -> "furcap";
            case "desert" -> "turban";
            default -> "";
        };
        Wear wear = switch (trade) {
            case "farmer" -> new Wear("farmer_" + dice.nextInt(3), a, b, STEEL, "straw");
            case "fisherman" -> new Wear("farmer_" + (1 + dice.nextInt(2)), mix(a, 0x3A5A7A, 0.5F), b, STEEL, "felt", "bandana");
            case "shepherd" -> new Wear("farmer_2", a, b, STEEL, "felt", "cap");
            case "butcher" -> new Wear("cook_0", mix(a, 0x8A2A2A, 0.4F), 0xE8DCCB, STEEL, "bandana", "");
            case "armorer", "weaponsmith" -> new Wear("smith_1", a, b, STEEL, "bandana", "");
            case "toolsmith" -> new Wear("smith_0", a, b, STEEL, "cap", "");
            case "cartographer" -> new Wear("merchant_1", a, b, GOLD, "beret", "felt");
            case "trader" -> new Wear("merchant_" + dice.nextInt(2), 0x2A4A8A, 0xA8641E, GOLD, "hood", "turban");
            case "cleric" -> new Wear("priest_old_0", 0x6A3A8A, 0xD0A048, GOLD, "hood", "");
            case "fletcher" -> new Wear("hunter_1", a, b, STEEL, "felt", "hood");
            case "leatherworker" -> new Wear("tamer_0", a, b, STEEL, "cap", "");
            case "librarian" -> new Wear("mage_2", mix(a, 0xE4DAC4, 0.2F), b, GOLD, "beret", "");
            case "mason" -> new Wear("miner_1", a, b, STEEL, "cap", "bandana");
            case "nitwit" -> new Wear("cook_1", 0x4A8A4A, 0xD8C88A, STEEL, "");
            default -> new Wear("farmer_" + dice.nextInt(3), a, b, STEEL, warm);
        };
        if (!warm.isEmpty() && !trade.equals("farmer") && dice.nextInt(2) == 0) wear = new Wear(wear.outfit, wear.a, wear.b, wear.metal, warm);
        return dress(g, wear);
    }
}
