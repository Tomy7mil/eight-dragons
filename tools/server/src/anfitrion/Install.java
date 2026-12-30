package anfitrion;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Fetches the servers from where they are published. Nothing of Minecraft or of Cobbleverse comes with this folder. */
final class Install {
    private static final String POKEMON = "1.21.1", META = System.getProperty("anfitrion.fabric", "https://meta.fabricmc.net/v2/versions/");
    /** what belongs to a player and not to a server */
    private static final Set<String> NOT = Set.of("saves", "screenshots", "logs", "crash-reports", "shaderpacks", "resourcepacks", "mods", "downloads", "options.txt", "optionsof.txt", "optionsshaders.txt", "servers.dat", "servers.dat_old", "usercache.json", "command_history.txt",
            ".mixin.out", ".fabric", ".cache", "minecraftinstance.json", "profileimage", "local", "journeymap", "xaero", "xaerominimap", "xaeroworldmap", "voxy", "distant_horizons_server_data", "replay_recordings", "libraries", "versions", "world", "eula.txt", "server.properties", "whitelist.json", "ops.json", "estado.txt", "fabric-server.jar", "natives", "assets", "runtime");

    private Install() {
    }

    static void dragons(Path root) throws Exception {
        Path home = root.resolve("eight-dragons"), args = home.resolve("libraries/net/neoforged/neoforge/" + Host.NEO + "/" + (Host.WINDOWS ? "win_args.txt" : "unix_args.txt")), jar = home.resolve("neoforge-installer.jar");
        if (Files.exists(args)) {
            Host.say("Eight Dragons ya está instalado. Abre el archivo de INICIAR.");
            return;
        }
        Host.say("Descargando NeoForge...");
        fetch("https://maven.neoforged.net/releases/net/neoforged/neoforge/" + Host.NEO + "/neoforge-" + Host.NEO + "-installer.jar", jar);
        Host.say("Instalando. Tarda uno o dos minutos...");
        int end = new ProcessBuilder(Host.java(false), "-jar", jar.getFileName().toString(), "--installServer").directory(home.toFile()).inheritIO().start().waitFor();
        for (String s : List.of("neoforge-installer.jar", "neoforge-installer.jar.log", "run.bat", "run.sh", "user_jvm_args.txt")) Files.deleteIfExists(home.resolve(s));
        Host.say("");
        Host.say(end == 0 && Files.exists(args) ? "LISTO. Ahora abre 2-INICIAR-EIGHT-DRAGONS.bat" : "Algo ha fallado. Haz una captura de esta ventana.");
    }

    static void pokemon(Path root) throws Exception {
        Path home = root.resolve("cobbleverse"), pack = find();
        if (pack == null) {
            Host.say("");
            Host.say("No encuentro Cobbleverse. Instálalo en la app de CurseForge o de Modrinth, ábrelo una vez y vuelve a probar.");
            return;
        }
        Host.say("Encontrado en " + pack);
        String book = Files2.read(pack.resolve("minecraftinstance.json"));
        Matcher v = Pattern.compile("\"gameVersion\"\\s*:\\s*\"([0-9.]+)\"").matcher(book);
        if (v.find() && !v.group(1).equals(POKEMON)) {
            Host.say("Ese Cobbleverse es para Minecraft " + v.group(1) + " y esto está hecho para " + POKEMON + ". Haz una captura y me la mandas.");
            return;
        }
        Matcher l = Pattern.compile("fabric-(?:loader-)?(\\d+\\.\\d+\\.\\d+)").matcher(book);
        String loader = l.find() ? l.group(1) : newest(META + "loader/" + POKEMON), installer = newest(META + "installer");
        Files.createDirectories(home);
        Host.say("Descargando el servidor (Fabric " + loader + ")...");
        fetch(META + "loader/" + POKEMON + "/" + loader + "/" + installer + "/server/jar", home.resolve("fabric-server.jar"));
        Host.say("Copiando los mods...");
        // what is there from another time was put there by this program
        Files2.delete(home.resolve("mods"));
        Files.createDirectories(home.resolve("mods"));
        int n = 0;
        List<String> left = new ArrayList<>();
        try (Stream<Path> all = Files.list(pack.resolve("mods"))) {
            for (Path mod : all.filter(p -> p.getFileName().toString().endsWith(".jar")).sorted().toList()) {
                if (forPlayers(mod)) left.add(mod.getFileName().toString());
                else {
                    Files.copy(mod, home.resolve("mods").resolve(mod.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                    n++;
                }
            }
        }
        Host.say("Copiando los ajustes del pack...");
        Files2.copy(pack, home, NOT);
        Files.write(home.resolve("mods-solo-de-jugador.txt"), left, StandardCharsets.UTF_8);
        Host.say("");
        Host.say("LISTO: " + n + " mods puestos y " + left.size() + " que solo son para jugar, fuera.");
        Host.say("Ahora abre 4-INICIAR-COBBLEVERSE.bat");
    }

    private static boolean forPlayers(Path mod) {
        try (ZipFile zip = new ZipFile(mod.toFile())) {
            ZipEntry e = zip.getEntry("fabric.mod.json");
            return e != null && Pattern.compile("\"environment\"\\s*:\\s*\"client\"").matcher(new String(zip.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8)).find();
        } catch (IOException e) {
            return false;
        }
    }

    private static Path find() throws IOException {
        String user = System.getProperty("user.home"), roaming = System.getenv().getOrDefault("APPDATA", user);
        List<Path> places = List.of(Path.of(user, "curseforge", "minecraft", "Instances"), Path.of(user, "Documents", "curseforge", "minecraft", "Instances"), Path.of(roaming, "ModrinthApp", "profiles"), Path.of(roaming, "com.modrinth.theseus", "profiles"), Path.of(roaming, "PrismLauncher", "instances"));
        List<Path> found = new ArrayList<>();
        for (Path place : places) {
            if (!Files.isDirectory(place)) continue;
            try (Stream<Path> all = Files.list(place)) {
                for (Path p : all.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).contains("cobbleverse")).toList()) for (Path q : List.of(p, p.resolve("minecraft"), p.resolve(".minecraft"))) if (Files.isDirectory(q.resolve("mods"))) found.add(q);
            }
        }
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
        if (found.size() == 1) return found.getFirst();
        if (found.size() > 1) {
            for (int i = 0; i < found.size(); i++) Host.say((i + 1) + ". " + found.get(i));
            System.out.print("  ¿Cuál? Escribe el número: ");
            System.out.flush();
            String s = console.readLine();
            return s != null && s.strip().matches("\\d{1,2}") && Integer.parseInt(s.strip()) >= 1 && Integer.parseInt(s.strip()) <= found.size() ? found.get(Integer.parseInt(s.strip()) - 1) : null;
        }
        Host.say("No veo Cobbleverse en los sitios de siempre. En la app, abre la carpeta del perfil y copia aquí su dirección.");
        System.out.print("  Carpeta (o Intro para salir): ");
        System.out.flush();
        String s = console.readLine();
        if (s == null || s.isBlank()) return null;
        Path p = Path.of(s.strip().replace("\"", ""));
        return Files.isDirectory(p.resolve("mods")) ? p : null;
    }

    // ---- the net

    private static final HttpClient NET = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();

    private static String newest(String list) throws IOException, InterruptedException {
        HttpResponse<String> r = NET.send(HttpRequest.newBuilder(URI.create(list)).timeout(Duration.ofSeconds(60)).build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IOException("Fabric: " + r.statusCode());
        return newestOf(r.body());
    }

    /** The first that is said to be stable. */
    static String newestOf(String json) throws IOException {
        Matcher m = Pattern.compile("\"version\"\\s*:\\s*\"([0-9.]+)\"\\s*,\\s*\"stable\"\\s*:\\s*true").matcher(json);
        if (!m.find()) throw new IOException("Fabric: no hay versión");
        return m.group(1);
    }

    private static void fetch(String from, Path to) throws IOException, InterruptedException {
        Path part = to.resolveSibling(to.getFileName() + ".part");
        HttpResponse<Path> r = NET.send(HttpRequest.newBuilder(URI.create(from)).timeout(Duration.ofMinutes(10)).build(), HttpResponse.BodyHandlers.ofFile(part));
        if (r.statusCode() != 200) {
            Files.deleteIfExists(part);
            throw new IOException("No se ha podido descargar (" + r.statusCode() + "): " + from);
        }
        Files.move(part, to, StandardCopyOption.REPLACE_EXISTING);
    }
}
