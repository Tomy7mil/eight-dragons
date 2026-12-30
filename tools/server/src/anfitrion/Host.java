package anfitrion;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Starts the two servers, begins a new world when one is over, and sees to it that there is somebody at the door. */
public final class Host {
    static final boolean WINDOWS = System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win");
    static final int DRAGONS_PORT = Integer.getInteger("anfitrion.puerto1", 25571), POKEMON_PORT = Integer.getInteger("anfitrion.puerto2", 25572);
    static final String NEO = "26.4.1.4-beta";
    private static final Path ROOT = Path.of("").toAbsolutePath();
    private static final Deque<String> TYPED = new ArrayDeque<>();
    private static volatile boolean stopAsked;
    private static volatile Process running;

    public static void main(String[] args) throws Exception {
        switch (args.length == 0 ? "" : args[0]) {
            case "portero" -> Gate.run(ROOT, port());
            case "dragones" -> serve(true);
            case "cobbleverse" -> serve(false);
            case "instalar-dragones", "instalar-cobbleverse" -> {
                try {
                    if (args[0].endsWith("dragones")) Install.dragons(ROOT);
                    else Install.pokemon(ROOT);
                } catch (IOException e) {
                    say("");
                    say("No ha salido bien: " + e.getMessage());
                    say("Mira tu conexión y vuelve a probar. Si sigue igual, haz una captura.");
                }
            }
            default -> say("Abre los archivos .bat de la carpeta, no este.");
        }
    }

    static void say(String what) {
        System.out.println("  " + what);
    }

    private static Map<String, String> settings() {
        return Files2.settings(ROOT.resolve("ajustes.txt"));
    }

    private static int number(String key, int normal, int least, int most) {
        try {
            return Math.clamp(Integer.parseInt(settings().getOrDefault(key, "" + normal)), least, most);
        } catch (NumberFormatException e) {
            return normal;
        }
    }

    private static int port() {
        return number("puerto", 25565, 1, 65535);
    }

    // ---- one server, from opening to closing

    private static void serve(boolean dragons) throws Exception {
        Path home = ROOT.resolve(dragons ? "eight-dragons" : "cobbleverse"), state = home.resolve("estado.txt"), flag = home.resolve("reto").resolve("reiniciar"), alive = ROOT.resolve("herramientas").resolve("vivo-" + home.getFileName());
        Path args = home.resolve("libraries/net/neoforged/neoforge/" + NEO + "/" + (WINDOWS ? "win_args.txt" : "unix_args.txt")), fabric = home.resolve("fabric-server.jar");
        if (!Files.exists(dragons ? args : fabric)) {
            say("Todavía no está instalado. Abre primero el archivo de INSTALAR.");
            return;
        }
        if (Files.exists(alive) && System.currentTimeMillis() - Files.getLastModifiedTime(alive).toMillis() < 12_000) {
            say("Este servidor ya está abierto en otra ventana.");
            return;
        }
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
        if (!eula(home, console)) return;
        if (names(false).isEmpty()) {
            say("");
            say("OJO: amigos.txt está vacío y no podrá entrar nadie, tampoco tú.");
            say("Escribe ahí los nombres de Minecraft, uno por línea, y guarda.");
            say("");
        }
        Files.writeString(alive, "");
        Thread.ofPlatform().daemon().start(() -> {
            boolean told = false;
            while (true) {
                try {
                    Files.writeString(alive, "");
                    if (!told) told = !door();
                    Thread.sleep(5_000);
                } catch (IOException ignored) {
                } catch (InterruptedException e) {
                    return;
                }
            }
        });
        Thread.ofPlatform().daemon().start(() -> listen(console));
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Process p = running;
            if (p != null && p.isAlive()) {
                type(p, "stop");
                try {
                    if (!p.waitFor(20, TimeUnit.SECONDS)) p.destroy();
                } catch (InterruptedException ignored) {
                }
            }
            write(state, "CERRADO");
            try {
                Files.deleteIfExists(alive);
            } catch (IOException ignored) {
            }
        }));
        List<Long> falls = new ArrayList<>();
        while (true) {
            write(state, "ARRANCANDO");
            Files.deleteIfExists(flag);
            if (dragons) world(home);
            else plain(home);
            List<String> command = new ArrayList<>(List.of(java(false), "-Xms1G", "-Xmx" + number(dragons ? "memoria-dragones" : "memoria-cobbleverse", dragons ? 5 : 6, 2, 64) + "G"));
            if (dragons) command.add("@" + ROOT.resolve("eight-dragons").relativize(args).toString().replace('\\', '/'));
            else command.addAll(List.of("-jar", "fabric-server.jar"));
            command.add("nogui");
            Process p = new ProcessBuilder(command).directory(home.toFile()).redirectOutput(ProcessBuilder.Redirect.INHERIT).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            running = p;
            boolean invited = false;
            long ending = 0;
            while (!p.waitFor(500, TimeUnit.MILLISECONDS)) {
                String line;
                while ((line = typed()) != null) {
                    if (line.strip().equalsIgnoreCase("stop")) stopAsked = true;
                    type(p, line);
                }
                if (!invited) {
                    // the dragons tell it themselves
                    if (!dragons && Files2.read(state).startsWith("ARRANCANDO") && listens(POKEMON_PORT)) write(state, "ABIERTO");
                    if (Files2.read(state).startsWith("ABIERTO")) {
                        invited = true;
                        invite(p, home);
                    }
                }
                // a world that is over does not have to be saved for long
                if (Files.exists(flag) && Files2.read(state).startsWith("REINICIANDO")) {
                    if (ending == 0) ending = System.currentTimeMillis();
                    else if (System.currentTimeMillis() - ending > 60_000) p.destroyForcibly();
                }
            }
            running = null;
            boolean again = Files.exists(flag) && Files2.read(state).startsWith("REINICIANDO");
            write(state, "CERRADO");
            if (stopAsked) break;
            if (again) {
                say("");
                say("Mundo nuevo...");
                continue;
            }
            if (p.exitValue() == 0) break;
            long now = System.currentTimeMillis();
            falls.removeIf(t -> now - t > 15 * 60_000);
            falls.add(now);
            if (falls.size() > 3) {
                say("Se ha cerrado solo varias veces seguidas. Haz una captura de esta ventana.");
                break;
            }
            say("El servidor se ha cerrado solo. Se vuelve a abrir en 10 segundos...");
            write(state, "ARRANCANDO");
            Thread.sleep(10_000);
        }
        say("Servidor cerrado.");
        System.exit(0);
    }

    private static boolean eula(Path home, BufferedReader console) throws IOException {
        Path file = home.resolve("eula.txt");
        if (Files2.settings(file).getOrDefault("eula", "").equalsIgnoreCase("true")) return true;
        say("Para tener un servidor hay que aceptar las condiciones de Minecraft (EULA):");
        say("https://aka.ms/MinecraftEULA");
        System.out.print("  Escribe SI si las aceptas: ");
        System.out.flush();
        String answer = console.readLine();
        if (answer == null || !answer.strip().toLowerCase(Locale.ROOT).matches("s[ií]?")) return false;
        Files.writeString(file, "eula=true\n");
        return true;
    }

    // ---- what the servers are told

    private static Map<String, String> common(int port) {
        Map<String, String> all = new LinkedHashMap<>();
        // nobody gets in but through the door
        all.put("server-ip", "127.0.0.1");
        all.put("server-port", "" + port);
        all.put("white-list", "true");
        all.put("enforce-whitelist", "true");
        all.put("allow-flight", "true");
        return all;
    }

    private static final Map<String, String> USUAL = Map.of("online-mode", "true", "max-players", "8", "spawn-protection", "0", "view-distance", "10", "simulation-distance", "8", "max-tick-time", "180000");

    /** Every attempt has a folder of its own, so that nothing has to be moved while something still holds it. */
    private static void world(Path home) throws IOException {
        Matcher m = Pattern.compile("\"intento\"\\s*:\\s*(\\d+)").matcher(Files2.read(home.resolve("reto").resolve("reto.json")));
        int attempt = m.find() ? Integer.parseInt(m.group(1)) : 1;
        Map<String, String> fixed = common(DRAGONS_PORT);
        fixed.put("level-name", String.format("intento-%03d", attempt));
        fixed.put("level-seed", "");
        fixed.put("hardcore", "true");
        fixed.put("difficulty", "hard");
        fixed.put("gamemode", "survival");
        fixed.put("accepts-transfers", "true");
        Files2.properties(home.resolve("server.properties"), fixed, USUAL);
        int keep = number("mundos-guardados", 3, 0, 1000);
        List<Path> old;
        try (Stream<Path> all = Files.list(home)) {
            old = all.filter(p -> p.getFileName().toString().matches("intento-\\d{3,}") && Integer.parseInt(p.getFileName().toString().substring(8)) < attempt).sorted((a, b) -> Integer.compare(Integer.parseInt(b.getFileName().toString().substring(8)), Integer.parseInt(a.getFileName().toString().substring(8)))).toList();
        }
        for (int i = keep; i < old.size(); i++) {
            try {
                Files2.delete(old.get(i));
            } catch (IOException e) {
                // the next time
            }
        }
        say("Eight Dragons, intento " + attempt);
    }

    private static void plain(Path home) throws IOException {
        Map<String, String> fixed = common(POKEMON_PORT);
        String hard = settings().getOrDefault("cobbleverse-dificultad", "normal").toLowerCase(Locale.ROOT);
        fixed.put("difficulty", switch (hard) {
            case "pacifico", "pacífico", "peaceful" -> "peaceful";
            case "facil", "fácil", "easy" -> "easy";
            case "dificil", "difícil", "hard" -> "hard";
            default -> "normal";
        });
        Map<String, String> usual = new LinkedHashMap<>(USUAL);
        usual.put("motd", "Cobbleverse");
        Files2.properties(home.resolve("server.properties"), fixed, usual);
        say("Cobbleverse, dificultad " + hard);
    }

    // ---- friends

    /** One name in each line; «admin» behind it for whoever may use commands. */
    private static Set<String> names(boolean admins) {
        Set<String> all = new LinkedHashSet<>();
        for (String line : Files2.read(ROOT.resolve("amigos.txt")).split("\\R")) {
            String[] words = line.strip().split("\\s+");
            if (line.strip().startsWith("#") || !words[0].matches("[A-Za-z0-9_]{1,16}")) continue;
            if (!admins || words.length > 1 && words[1].equalsIgnoreCase("admin")) all.add(words[0]);
        }
        return all;
    }

    private static void invite(Process p, Path home) {
        Set<String> all = names(false);
        Matcher m = Pattern.compile("\"name\"\\s*:\\s*\"([A-Za-z0-9_]{1,16})\"").matcher(Files2.read(home.resolve("whitelist.json")));
        Set<String> there = new LinkedHashSet<>();
        while (m.find()) there.add(m.group(1));
        for (String name : all) if (there.stream().noneMatch(name::equalsIgnoreCase)) type(p, "whitelist add " + name);
        for (String name : there) if (all.stream().noneMatch(name::equalsIgnoreCase)) type(p, "whitelist remove " + name);
        Matcher o = Pattern.compile("\"name\"\\s*:\\s*\"([A-Za-z0-9_]{1,16})\"").matcher(Files2.read(home.resolve("ops.json")));
        Set<String> ops = new LinkedHashSet<>();
        while (o.find()) ops.add(o.group(1));
        for (String name : names(true)) if (ops.stream().noneMatch(name::equalsIgnoreCase)) type(p, "op " + name);
        say("");
        say("ABIERTO. Ya se puede entrar. Para cerrarlo escribe: stop");
        say("");
    }

    // ---- the keyboard

    private static void listen(BufferedReader console) {
        try {
            String line;
            while ((line = console.readLine()) != null) {
                synchronized (TYPED) {
                    TYPED.add(line);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private static String typed() {
        synchronized (TYPED) {
            return TYPED.poll();
        }
    }

    private static synchronized void type(Process p, String line) {
        try {
            OutputStream to = p.getOutputStream();
            to.write((line + "\n").getBytes(StandardCharsets.UTF_8));
            to.flush();
        } catch (IOException ignored) {
        }
    }

    private static void write(Path file, String what) {
        try {
            Files.writeString(file, what);
        } catch (IOException ignored) {
        }
    }

    // ---- the door

    /** @return whether everything is as it should be */
    private static boolean door() {
        int port = port();
        String answer = ask(port);
        if (answer == null) {
            try {
                Path jar = Path.of(Host.class.getProtectionDomain().getCodeSource().getLocation().toURI());
                List<String> command = new ArrayList<>(List.of(java(true), "-Xmx128M"));
                for (String key : List.of("anfitrion.dragones", "anfitrion.cobbleverse", "anfitrion.puerto1", "anfitrion.puerto2")) if (System.getProperty(key) != null) command.add("-D" + key + "=" + System.getProperty(key));
                command.addAll(List.of("-cp", jar.toString(), "anfitrion.Host", "portero"));
                File none = new File(WINDOWS ? "NUL" : "/dev/null");
                new ProcessBuilder(command).directory(ROOT.toFile()).redirectErrorStream(true).redirectOutput(none).redirectInput(none.exists() || WINDOWS ? ProcessBuilder.Redirect.from(none) : ProcessBuilder.Redirect.PIPE).start();
            } catch (Exception e) {
                say("No se ha podido abrir la puerta: " + e.getMessage());
            }
            return true;
        }
        if (answer.contains("Cobbleverse (1.21.1)")) return true;
        say("");
        say("El puerto " + port + " lo está usando otro programa (¿otro servidor abierto?). Ciérralo o cambia el puerto en ajustes.txt.");
        say("");
        return false;
    }

    /** What the one at the door says to somebody of a version that does not exist. */
    private static String ask(int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 1_000);
            s.setSoTimeout(2_000);
            s.getOutputStream().write(new byte[]{7, 0, 1, 1, 'x', 0, 1, 1, 1, 0});
            s.getOutputStream().flush();
            StringBuilder all = new StringBuilder(" ");
            byte[] some = new byte[512];
            try {
                int n;
                while (all.indexOf("(1.21.1)") < 0 && all.length() < 4_000 && (n = s.getInputStream().read(some)) > 0) all.append(new String(some, 0, n, StandardCharsets.UTF_8));
            } catch (IOException ignored) {
            }
            return all.toString();
        } catch (java.net.ConnectException e) {
            return null;
        } catch (IOException e) {
            return "";
        }
    }

    private static boolean listens(int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 500);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    /** The same Java that runs this. @param quiet without a window */
    static String java(boolean quiet) {
        Path bin = Path.of(System.getProperty("java.home"), "bin");
        Path w = bin.resolve("javaw.exe");
        return quiet && Files.exists(w) ? w.toString() : bin.resolve(WINDOWS ? "java.exe" : "java").toString();
    }
}
