package dragonrealms.bond;

import dragonrealms.people.Act;
import dragonrealms.people.Citizen;
import dragonrealms.people.Folks;
import dragonrealms.people.Minds;
import dragonrealms.people.Said;
import dragonrealms.realm.Realm;
import dragonrealms.realm.Realms;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** People read the chat, as everybody does who plays along: "wait here", "have you got any food?", "thank you". Whoever is meant answers, and does it. */
public final class Hearing {
    /** What somebody may mean. The first one that fits counts: what is longer and clearer comes first. */
    enum Sense {
        NIGHT("buenas noches|a dormir|good night"),
        NAME("como te llamas|quien eres|tu nombre|who are you|your name"),
        VITALS("cuanta vida|que vida|vida te queda|estas herid[oa]|how much health|are you hurt"),
        WHERE("donde estamos|donde estoy|que sitio es|where are we|where am i"),
        HOUR("que hora es|what time"),
        BAG("que llevas|que tienes|tu mochila|que hay en|what have you got|what do you have"),
        HOW("que tal|como estas|como vas|como te va|como andas|todo bien|how are you|how s it going"),
        RACE("una carrera|echamos una carrera|carrera|a que te gano|race"),
        PLAN("que hacemos|que hago|y ahora que|algun plan|me aburro|que aburrimiento|alguna idea|what now|i m bored|any ideas"),
        JOKE("un chiste|chiste|hazme reir|joke"),
        LOVE("te quiero|te amo|i love you"),
        SORRY("lo siento|perdon|perdona|perdoname|sin querer|sorry|my bad"),
        FOOD("comida|hambre|algo de comer|dame pan|tienes pan|food|hungry"),
        DOING("que haces|que haceis|que estas haciendo|que estais haciendo|en que andas|en que andais|what are you doing|what are you up to|whatcha doing"),
        HEAL("pocion|pociones|curame|cura me|me muero|vendas|heal me|potion"),
        DWELL("esta es tu casa|esta es vuestra casa|vive aqui|vivid aqui|quedate a vivir|quedaos a vivir|live here|this is your home"),
        HOME("a casa|vete a casa|vuelve a casa|go home"),
        LIGHT("antorcha|antorchas|enciende|ilumina|torch|torches"),
        COOK("cocina|cocinad|asa la|asa eso|funde|fundir|cook|smelt"),
        LOOT("recoge|recoged|coge eso|coge las cosas|cogelo|cogedlo|pick up|loot"),
        TUNNEL("tunel|tuneles|galeria|escalera|escaleras|tunnel|tunnels|stairs"),
        STONE("roca|rocas|piedra|piedras|cantera|cobble|cobblestone|rock|rocks|stone|stones|quarry"),
        WOOD("madera|lena|tala|talad|arbol|arboles|wood|chop"),
        ORE("pica|picad|picar|cava|cavad|excava|mina|minad|mineral|minerales|ore|mine it|dig"),
        CROPS("cosecha|cosechad|huerto|siega|harvest"),
        HELP("ayuda|ayudame|ayudadme|socorro|auxilio|echame una mano|help|help me"),
        ATTACK("ataca|atacad|atacalo|atacala|matalo|matala|matadlo|a por el|a por ella|a por ellos|pegale|attack|kill it|get him"),
        GUARD("vigila|vigilad|haz guardia|protege|proteged|defiende|defended|guard this|keep watch|defend this"),
        WAIT("espera|esperad|esperame|esperadme|quieto|quieta|quietos|para|parad|quedate|quedaos|no te muevas|no os movais|wait|stay|stop"),
        FOLLOW("ven|venid|vente|veniros|sigueme|seguidme|sigue|seguid|vamos|vamonos|nos vamos|por aqui|come|come here|follow me|follow|let s go"),
        DANCE("baila|bailad|bailamos|bailar|dance"),
        SIT("sientate|sentaos|descansa|descansad|sit down|sit|have a rest"),
        THANKS("gracias|muchas gracias|mil gracias|thanks|thank you|thx"),
        PRAISE("bien hecho|buen trabajo|que crack|crack|genial|muy bien|maquina|eres el mejor|eres la mejor|mola|que guay|good job|well done|awesome"),
        BYE("adios|hasta luego|hasta manana|hasta pronto|chao|nos vemos|bye|see you"),
        HELLO("hola|holi|holaa+|buenas|buenos dias|buenas tardes|hey|ey|eh|hi|hello"),
        LAUGH("(ja)+j?|(je)+j?|(ji)+|xd+|lol|(ha)+h?"),
        YES("si|sii+|vale|ok|okay|oki|venga|claro|por supuesto|de acuerdo|hecho|dale|perfecto|yes|yep|sure"),
        NO("no|noo+|nop|nope|que va|ni hablar|paso|mejor no|ahora no");

        final Pattern words;
        final List<String> single = new ArrayList<>();

        Sense(String words) {
            this.words = Pattern.compile("(^| )(" + words + ")( |$)");
            for (String w : words.split("\\|")) if (w.length() >= 5 && w.matches("[a-z]+")) this.single.add(w);
        }
    }

    private Hearing() {
    }

    // ---- to understand

    /** Small letters, no accents, no signs. */
    static String plain(String raw) {
        return Normalizer.normalize(raw.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^a-z0-9 ]", " ").replaceAll(" +", " ").trim();
    }

    @Nullable
    static Sense sense(String plain) {
        for (Sense s : Sense.values()) if (s.words.matcher(plain).find()) return s;
        // a slip of the finger is no reason not to understand
        for (String token : plain.split(" ")) if (token.length() >= 5) for (Sense s : Sense.values()) for (String w : s.single) if (slip(token, w)) return s;
        return null;
    }

    /** Whether one letter is missing, wrong, too many or has changed places with the next one. */
    static boolean slip(String a, String b) {
        if (a.equals(b)) return true;
        if (Math.abs(a.length() - b.length()) > 1) return false;
        int i = 0;
        while (i < a.length() && i < b.length() && a.charAt(i) == b.charAt(i)) i++;
        String x = a.substring(i), y = b.substring(i);
        if (x.length() > y.length()) return x.substring(1).equals(y);
        if (y.length() > x.length()) return y.substring(1).equals(x);
        return x.substring(1).equals(y.substring(1)) || x.length() > 1 && x.charAt(0) == y.charAt(1) && x.charAt(1) == y.charAt(0) && x.substring(2).equals(y.substring(2));
    }

    // ---- to answer

    static void hear(ServerPlayer p, String raw) {
        if (!BondConfig.HEARS.get() || !p.isAlive() || p.isSpectator() || raw.startsWith("/")) return;
        String said = plain(raw);
        if (said.isEmpty() || said.length() > 120) return;
        List<Companion> band = new ArrayList<>(Band.near(p, 48)), called = new ArrayList<>();
        band.removeIf(c -> c.bond() == null);
        for (String token : said.split(" ")) for (Companion c : band) if (!called.contains(c) && called(token, c)) called.add(c);
        // somebody who goes with another player is called by name: they answer too, but do not change sides
        if (called.isEmpty()) for (Companion c : p.level().getEntitiesOfClass(Companion.class, p.getBoundingBox().inflate(24), c -> c.isAlive() && c.bond() != null && c.lead() != null && c.lead() != p && !c.down()))
            for (String token : said.split(" ")) if (called(token, c)) {
                Sense s = sense((" " + said + " ").replace(" " + token + " ", " ").trim());
                if (s == null) answer(p, c, "hear.yes", 14);
                else switch (s) {
                    case HELLO, NAME, WHERE, DOING, THANKS, SORRY, BYE, NIGHT, HOW, LAUGH, PRAISE, JOKE, HOUR, DANCE -> neighbour(p, c, s);
                    default -> answer(p, c, "hear.with", 14, c.lead().getDisplayName());
                }
                return;
            }
        for (Companion c : called) said = (" " + said + " ").replace(" " + plain(c.bond().shortName()) + " ", " ").trim();
        // what is said at a table for two is not for the others
        if (dragonrealms.date.Dates.in(p) != null) return;
        Sense s = sense(said);
        if (s == Sense.YES || s == Sense.NO) {
            if (Ideas.reply(p, s == Sense.YES)) return;
            if (called.isEmpty()) return;
        }
        if (!band.isEmpty() && (s != null || !called.isEmpty())) {
            // "hello" to somebody else who is looked at is not for them
            Citizen looked = Manners.looked(p);
            boolean other = called.isEmpty() && looked != null && !(looked instanceof Companion m && band.contains(m)) && looked.distanceToSqr(p) < 40;
            if (!other) {
                mates(p, called.isEmpty() ? band : called, !called.isEmpty(), s, raw);
                return;
            }
        }
        if (s == null) return;
        Citizen who = Manners.looked(p);
        if (who == null || who.distanceToSqr(p) > 100 || who.outlaw()) {
            List<Citizen> all = Manners.around(p, 6, 1);
            who = all.isEmpty() ? null : all.getFirst();
        }
        if (who != null && Shows.free(who)) neighbour(p, who, s);
    }

    private static boolean called(String token, Companion c) {
        String name = plain(c.bond().shortName());
        return token.equals(name) || name.length() >= 5 && token.length() >= 5 && slip(token, name);
    }

    /** What somebody says who is not of the band. */
    private static void neighbour(ServerPlayer p, Citizen who, Sense s) {
        int liking = Minds.liking(p, who);
        if (liking < -35) {
            answer(p, who, "hear.cold", 14);
            return;
        }
        switch (s) {
            case HELLO -> {
                Shows.play(who, who.getRandom().nextBoolean() ? Shows.What.WAVE : Shows.What.BOB, 8, p, null);
                answer(p, who, Folks.hour(p.level()) > 12500 && Folks.hour(p.level()) < 23000 ? "hear.hello.night" : "hear.hello", 16);
            }
            case NAME -> answer(p, who, "hear.name", 14, who.getName());
            case WHERE -> where(p, who);
            case THANKS -> answer(p, who, "hear.thanks", 14);
            case SORRY -> answer(p, who, "hear.sorry", 14);
            case BYE, NIGHT -> {
                Shows.play(who, Shows.What.WAVE, 8, p, null);
                answer(p, who, s == Sense.BYE ? "hear.bye" : "hear.night", 14);
            }
            case HOW -> answer(p, who, Minds.mood(who) > 10 ? "hear.how.well" : "hear.how.bad", 18);
            case LAUGH -> Shows.play(who, Shows.What.LAUGH, 8, p, null);
            case PRAISE -> answer(p, who, "hear.praise", 14);
            case JOKE -> answer(p, who, "hear.joke", 24);
            case HOUR -> answer(p, who, hour(p.level()), 14);
            case DOING -> doing(p, who);
            case DANCE -> {
                Folks.poses(who, Act.DANCE, 120);
                answer(p, who, "hear.dance", 12);
            }
            default -> {
                if (who.getRandom().nextBoolean()) answer(p, who, "hear.stranger", 16);
            }
        }
    }

    /** What they are really at, in their own words. */
    private static void doing(ServerPlayer p, Citizen who) {
        who.getLookControl().setLookAt(p, 30, 30);
        Shows.after(16, () -> {
            if (who.isAlive() && !who.isRemoved()) Said.tell(who, dragonrealms.people.Report.answer(who));
        });
    }

    private static String hour(ServerLevel level) {
        int h = Folks.hour(level);
        return h < 1500 || h > 22500 ? "hear.hour.dawn" : h < 5500 ? "hear.hour.morning" : h < 7000 ? "hear.hour.noon" : h < 11500 ? "hear.hour.evening" : h < 13800 ? "hear.hour.dusk" : "hear.hour.night";
    }

    private static void where(ServerPlayer p, Citizen who) {
        Realm realm = Realms.of(p.level()).at(p.position());
        if (realm != null) answer(p, who, "hear.where", 16, realm.name());
        else {
            String biome = p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().toLanguageKey("biome")).orElse("");
            answer(p, who, "hear.where.wild", 16, Component.translatable(biome), p.getBlockX(), p.getBlockZ());
        }
    }

    private static void mates(ServerPlayer p, List<Companion> to, boolean named, @Nullable Sense s, String raw) {
        List<Companion> up = to.stream().filter(c -> !c.down() && !c.isSleeping() && c.drive == null).toList();
        if (up.isEmpty()) return;
        // one answers for all, whoever is nearest; when they are called by name each one does
        Companion c = up.stream().min(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(p))).orElseThrow();
        c.wits.stare(p, 50);
        if (s == null) {
            answer(p, c, raw.contains("?") && raw.trim().contains(" ") ? "hear.what" : "hear.yes", 14);
            return;
        }
        // "dig here": where the player looks, unless it is a vein that they point at
        if (s == Sense.TUNNEL || s == Sense.ORE && (plain(raw).matches(".*\\b(abajo|arriba|down|up|escalera|escaleras|stairs|recto|straight)\\b.*") || Manners.points(p) instanceof net.minecraft.world.phys.BlockHitResult hit && !Rock.ore(p.level().getBlockState(hit.getBlockPos())) && Rock.digs(p.level().getBlockState(hit.getBlockPos())))) {
            pick(p, c, up, named, s, plain(raw));
            return;
        }
        if (s == Sense.STONE || s == Sense.WOOD) {
            work(p, c, up, named, s, plain(raw));
            return;
        }
        int orders = switch (s) {
            case FOLLOW -> Orders.FOLLOW.ordinal();
            case WAIT -> Orders.WAIT.ordinal();
            case GUARD -> Orders.GUARD.ordinal();
            case ATTACK, HELP -> Orders.ATTACK.ordinal();
            case ORE -> Orders.ORE.ordinal();
            case CROPS -> Orders.CROPS.ordinal();
            case LOOT -> Orders.LOOT.ordinal();
            case COOK -> Orders.COOK.ordinal();
            case LIGHT -> Orders.LIGHT.ordinal();
            case HOME -> Orders.HOME.ordinal();
            case DWELL -> Orders.HOUSE.ordinal();
            default -> -1;
        };
        if (orders >= 0) {
            order(p, c, up, named, s, orders);
            return;
        }
        switch (s) {
            case HELLO -> {
                Shows.play(c, Shows.What.BOB, 8, p, null);
                answer(p, c, "hear.hello.mate", 14, p.getGameProfile().name());
            }
            case NAME -> answer(p, c, "hear.name.mate", 16, c.bond().shortName());
            case NIGHT -> answer(p, c, "hear.night", 14);
            case BYE -> answer(p, c, "hear.bye.mate", 14);
            case THANKS -> answer(p, c, "hear.thanks", 14);
            case SORRY -> answer(p, c, "hear.sorry", 14);
            case PRAISE -> {
                Shows.play(c, Shows.What.CHEER, 8, p, null);
                answer(p, c, "hear.praise", 14);
            }
            case LAUGH -> {
                Shows.play(c, Shows.What.LAUGH, 8, p, null);
                if (c.getRandom().nextInt(3) == 0) answer(p, c, "hear.laugh", 20);
            }
            case JOKE -> answer(p, c, "hear.joke", 26);
            case DOING -> doing(p, c);
            case LOVE -> answer(p, c, spouse(p, c) ? "hear.love.pair" : "hear.love", 20);
            case HOW -> answer(p, c, c.getHealth() < c.getMaxHealth() * 0.5F ? "hear.how.hurt" : "hear.how.well", 18);
            case VITALS -> answer(p, c, "hear.vitals", 16, Math.round(c.getHealth() / 2), Math.round(c.getMaxHealth() / 2));
            case HOUR -> answer(p, c, hour(p.level()), 14);
            case WHERE -> where(p, c);
            case BAG -> bag(p, c);
            case DANCE -> {
                c.wits.gesture(Act.DANCE, 140, p);
                answer(p, c, "hear.dance", 10);
            }
            case SIT -> answer(p, c, "hear.sit", 12);
            case FOOD -> gives(p, up, c, st -> Care.food(st), 3, "give.food", "give.food.none");
            case HEAL -> gives(p, up, c, st -> st.is(net.minecraft.world.item.Items.POTION) || st.is(net.minecraft.world.item.Items.SPLASH_POTION), 1, "give.potion", "give.potion.none");
            case RACE -> {
                BlockPos goal = Ideas.goal(p, c);
                if (goal == null) answer(p, c, "race.where", 14);
                else {
                    answer(p, c, "race.yes", 10);
                    Shows.after(24, () -> Ideas.race(p, c, goal));
                }
            }
            case PLAN -> {
                if (!Ideas.propose(p, c, p.level().getGameTime())) {
                    answer(p, c, "hear.plan", 20);
                }
            }
            default -> answer(p, c, "hear.yes", 12);
        }
    }

    // ---- how much of it

    private static final java.util.Map<String, Integer> NUMBERS = new java.util.HashMap<>();

    static {
        String[] es = "un uno|dos|tres|cuatro|cinco|seis|siete|ocho|nueve|diez".split("\\|"), en = "one|two|three|four|five|six|seven|eight|nine|ten".split("\\|"), tens = "veinte twenty|treinta thirty|cuarenta forty|cincuenta fifty|sesenta sixty".split("\\|");
        for (int i = 0; i < 10; i++) for (String w : (es[i] + " " + en[i]).split(" ")) NUMBERS.put(w, i + 1);
        for (int i = 0; i < tens.length; i++) for (String w : tens[i].split(" ")) NUMBERS.put(w, (i + 2) * 10);
    }

    private static final String N = "(\\d{1,3})";
    private static final Pattern HIGH = Pattern.compile(N + " (?:bloques )?(?:de )?(?:alto|altura|high|tall)|(?:alto|altura|height|high)(?: de| of)? " + N), WIDE = Pattern.compile(N + " (?:bloques )?(?:de )?(?:ancho|anchura|wide)|(?:ancho|anchura|width|wide)(?: de| of)? " + N),
            STACKS = Pattern.compile(N + " (?:monton|montones|pila|pilas|stack|stacks)"), ANY = Pattern.compile("(?:^| )" + N + "(?: |$)");

    /** What there is to do, how much of it, how high and how wide: what is not said is as it was the last time. */
    static BondNet.Job understand(Orders what, BondNet.@org.jspecify.annotations.Nullable Job last, String said) {
        StringBuilder words = new StringBuilder();
        // "un tunel" is not a number
        for (String w : said.replaceAll("(^| )(un|una|one|a) (tunel|galeria|tunnel|poco|little|cantera|quarry)", "$1$3").split(" ")) words.append(words.isEmpty() ? "" : " ").append(w.equals("un") ? "1" : NUMBERS.containsKey(w) ? String.valueOf(NUMBERS.get(w)) : w);
        String text = words.toString();
        int much = last != null ? last.much() : what == Orders.STONE ? 1 : 20, high = last != null ? last.high() : 3, wide = last != null ? last.wide() : 0;
        if (what == Orders.TUNNEL) {
            var m = HIGH.matcher(text);
            if (m.find()) {
                high = number(m);
                text = m.replaceFirst(" ");
            }
            m = WIDE.matcher(text);
            if (m.find()) {
                wide = number(m);
                text = m.replaceFirst(" ");
            }
            // "2x3" and the like do not reach here: the signs are gone
        }
        if (what == Orders.STONE) {
            var m = STACKS.matcher(text);
            if (m.find()) return new BondNet.Job(what.ordinal(), 0, BlockPos.ZERO, false, 0, Math.clamp(number(m), 1, 16), high, wide);
            if (text.matches(".*(sin parar|hasta que te|hasta que os|hasta que diga|until i|without stopping|non stop).*")) much = 0;
        }
        var m = ANY.matcher(text.replaceAll(" +", " "));
        if (m.find()) {
            int n = Integer.parseInt(m.group(1));
            much = what == Orders.STONE ? n <= 16 ? n : (n + 63) / 64 : n;
        }
        return new BondNet.Job(what.ordinal(), 0, BlockPos.ZERO, false, 0, what == Orders.WOOD ? Math.clamp(much, 5, 40) : what == Orders.TUNNEL ? Math.clamp(much, 1, 60) : much, Math.clamp(high, 1, 5), wide);
    }

    private static int number(java.util.regex.Matcher m) {
        return Integer.parseInt(m.group(1) != null || m.groupCount() < 2 ? m.group(1) : m.group(2));
    }

    /** "Dig straight down", "a tunnel of 40", "stairs up": which way is said, or else it is that of the eyes. What is not said is as it was the last time. */
    private static void pick(ServerPlayer p, Companion c, List<Companion> up, boolean named, Sense s, String said) {
        if (c.getHealth() < c.getMaxHealth() * 0.3F) {
            answer(p, c, "hear.tired", 14);
            return;
        }
        boolean steps = said.matches(".*\\b(escalera|escaleras|escalones|stairs|steps)\\b.*"), down = said.matches(".*\\b(abajo|baja|bajad|down)\\b.*"), above = said.matches(".*\\b(arriba|sube|subid|up)\\b.*");
        float pitch = p.getXRot();
        int way = s == Sense.TUNNEL && !down && !above ? 0 : down ? steps ? 3 : 1 : above ? steps ? 4 : 2 : steps ? pitch < 0 ? 4 : 3 : pitch > 62 ? 1 : pitch < -62 ? 2 : pitch > 27 ? 3 : pitch < -27 ? 4 : 0;
        BondNet.Mine last = Orders.mined(p);
        boolean same = last != null && last.way() == way;
        BondNet.Job much = understand(Orders.TUNNEL, new BondNet.Job(0, 0, BlockPos.ZERO, false, 0, same ? last.much() : 20, last == null ? 3 : last.high(), last == null ? 0 : last.wide()), said.replaceAll("\\b(diamante|diamantes|diamonds)\\b", "0"));
        int far = said.matches(".*\\b(diamante|diamantes|diamonds|cielo|superficie|surface|sky)\\b.*") ? 0 : much.much();
        var hit = Manners.points(p);
        BlockPos at = hit != null ? hit.getBlockPos() : p.blockPosition().relative(p.getDirection());
        boolean top = hit != null && hit.getDirection() == net.minecraft.core.Direction.UP;
        List<String> wanted = last != null ? last.wanted() : Minerals.all().stream().map(Minerals.Kind::id).toList();
        BondNet.Mine job = new BondNet.Mine(named && up.size() == 1 ? up.getFirst().bond().id : 0, at, top, way, p.getDirection().get2DDataValue(), far, much.high(), much.wide(), wanted, last != null && last.stone());
        Shows.after(8, () -> Orders.mine(p, job));
        echo(p, c, "hear.order", 12);
    }

    private static void work(ServerPlayer p, Companion c, List<Companion> up, boolean named, Sense s, String said) {
        if (c.getHealth() < c.getMaxHealth() * 0.3F) {
            answer(p, c, "hear.tired", 14);
            return;
        }
        Orders what = s == Sense.WOOD ? Orders.WOOD : s == Sense.STONE ? Orders.STONE : Orders.TUNNEL;
        BondNet.Job job = understand(what, Orders.last(p, what), said);
        var hit = Manners.points(p);
        // whoever looks into the air means what is around, or straight ahead
        BlockPos at = hit != null ? hit.getBlockPos() : what == Orders.WOOD ? p.blockPosition() : p.blockPosition().relative(p.getDirection());
        boolean top = hit != null && hit.getDirection() == net.minecraft.core.Direction.UP;
        int dir = p.getDirection().get2DDataValue();
        Shows.after(8, () -> {
            for (Companion m : named && up.size() == 1 ? up : List.of(c)) if (m.bond() != null) Orders.work(p, new BondNet.Job(job.what(), named && up.size() == 1 ? m.bond().id : 0, at, top, dir, job.much(), job.high(), job.wide()));
        });
        echo(p, c, "hear.order", 12);
    }

    private static boolean spouse(ServerPlayer p, Companion c) {
        Soul love = Bonds.of(p).spouse(p.getUUID());
        return love != null && c.bond() != null && love.id == c.bond().id;
    }

    private static void order(ServerPlayer p, Companion c, List<Companion> up, boolean named, Sense s, int order) {
        LivingEntity target = Manners.target(p);
        BlockPos at = Manners.block(p);
        if (s == Sense.ATTACK || s == Sense.HELP) {
            if (target == null || target instanceof Citizen t && !t.outlaw() || !c.battle.allowed(target)) target = threat(p, c);
            if (target == null) {
                answer(p, c, s == Sense.HELP ? "hear.help.none" : "hear.attack.none", 12);
                return;
            }
        }
        if (s == Sense.LIGHT && c.bond().lights) {
            answer(p, c, "hear.light.on", 12);
            return;
        }
        // worn out: a word first, and only then to work
        if ((s == Sense.ORE || s == Sense.CROPS) && c.getHealth() < c.getMaxHealth() * 0.3F) {
            answer(p, c, "hear.tired", 14);
            return;
        }
        int entity = target == null || s != Sense.ATTACK && s != Sense.HELP ? -1 : target.getId();
        BlockPos spot = at == null || at.distToCenterSqr(p.position()) > 24 * 24 || s == Sense.GUARD && at.distToCenterSqr(p.position()) > 64 ? p.blockPosition() : at;
        Shows.after(8, () -> {
            for (Companion m : named ? up : List.of(c)) if (m.bond() != null) Orders.take(p, new BondNet.Order(order, named ? m.bond().id : 0, entity, spot));
        });
        echo(p, c, "hear.order", 12);
    }

    /** Whatever is after the player, the closest first. */
    @Nullable
    private static LivingEntity threat(ServerPlayer p, Companion c) {
        LivingEntity best = null;
        for (net.minecraft.world.entity.Mob m : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(16, 7, 16), m -> m.isAlive() && (m.getTarget() == p || m instanceof net.minecraft.world.entity.monster.Enemy) && c.battle.allowed(m))) {
            if (best == null || m.distanceToSqr(p) - (m.getTarget() == p ? 60 : 0) < best.distanceToSqr(p)) best = m;
        }
        return best;
    }

    private static void gives(ServerPlayer p, List<Companion> up, Companion c, java.util.function.Predicate<net.minecraft.world.item.ItemStack> what, int many, String key, String none) {
        for (Companion m : up) for (int i = 0; i < m.bond().pack.getContainerSize(); i++) {
            var stack = m.bond().pack.getItem(i);
            if (stack.isEmpty() || !what.test(stack) || m.distanceToSqr(p) > 200) continue;
            int slot = i;
            Shows.after(12, () -> {
                if (m.bond() != null && what.test(m.bond().pack.getItem(slot))) Care.toss(m, p, m.bond().pack.getItem(slot).split(many), key);
            });
            return;
        }
        answer(p, c, none, 14);
    }

    /** What is in the bag, the most of it first. */
    private static void bag(ServerPlayer p, Companion c) {
        var pack = c.bond().pack;
        java.util.Map<net.minecraft.world.item.Item, Integer> all = new java.util.LinkedHashMap<>();
        for (int i = 0; i < pack.getContainerSize(); i++) if (!pack.getItem(i).isEmpty()) all.merge(pack.getItem(i).getItem(), pack.getItem(i).getCount(), Integer::sum);
        if (all.isEmpty()) {
            answer(p, c, "hear.bag.none", 16);
            return;
        }
        var list = Component.empty();
        int[] n = {0};
        all.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(4).forEach(e -> list.append(n[0]++ == 0 ? "" : ", ").append(e.getValue() + " × ").append(new net.minecraft.world.item.ItemStack(e.getKey()).getHoverName()));
        answer(p, c, all.size() > 4 ? "hear.bag.more" : "hear.bag", 18, list);
    }

    // ---- with the voice, and in the chat as everybody else

    /** Over the head and in the chat, as if it had been typed. */
    private static void answer(ServerPlayer p, Citizen who, String key, int after, Object... with) {
        if (!Quips.has(key)) return;
        Component line = Quips.line(who, key, with);
        Shows.after(after + who.getRandom().nextInt(10), () -> {
            if (who.isRemoved() || !who.isAlive()) return;
            Said.tell(who, line);
            chat(p, who, line);
        });
        Quips.hush(p, 100);
    }

    /** Only in the chat: the voice answers by itself. */
    private static void echo(ServerPlayer p, Citizen who, String key, int after) {
        if (!Quips.has(key)) return;
        Component line = Quips.line(who, key);
        Shows.after(after + who.getRandom().nextInt(8), () -> {
            if (!who.isRemoved()) chat(p, who, line);
        });
        Quips.hush(p, 60);
    }

    private static void chat(ServerPlayer p, Citizen who, Component line) {
        Component name = who instanceof Companion c && c.bond() != null ? Component.literal(c.bond().shortName()) : who.getName();
        for (ServerPlayer near : p.level().players()) if (near.distanceToSqr(who) < 48 * 48) near.sendSystemMessage(Component.translatable("chat.type.text", name, line).withColor(0xE9DEC4));
    }
}
