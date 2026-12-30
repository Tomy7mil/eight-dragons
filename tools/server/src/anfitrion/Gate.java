package anfitrion;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Semaphore;

/**
 * The keeper of the door: one address for two games. The first thing that a Minecraft says is its version, and that tells to which of them it wants.
 * Whoever comes while a world is being made waits here, with the door open, until it is there.
 */
final class Gate {
    /** 26.4.1 and 1.21.1 */
    private static final int DRAGONS = Integer.getInteger("anfitrion.dragones", 779), POKEMON = Integer.getInteger("anfitrion.cobbleverse", 767);
    private static final long PATIENCE = 5 * 60_000, ASK = 8_000;
    private static final Semaphore ROOM = new Semaphore(128);
    private final Path root;

    private Gate(Path root) {
        this.root = root;
    }

    static void run(Path root, int port) throws Exception {
        try (ServerSocket door = new ServerSocket()) {
            door.setReuseAddress(!Host.WINDOWS);
            door.bind(new InetSocketAddress(port), 64);
            Gate gate = new Gate(root);
            Thread.ofPlatform().daemon().start(gate::watch);
            while (true) {
                Socket who = door.accept();
                if (!ROOM.tryAcquire()) {
                    who.close();
                    continue;
                }
                Thread.ofVirtual().start(() -> {
                    try (who) {
                        gate.meet(who);
                    } catch (IOException | RuntimeException | InterruptedException ignored) {
                        // somebody has hung up, or was no Minecraft
                    } finally {
                        ROOM.release();
                    }
                });
            }
        } catch (BindException e) {
            // there is one already
            System.exit(3);
        }
    }

    /** Nobody needs a door without a house. */
    private void watch() {
        long since = System.currentTimeMillis();
        while (true) {
            try {
                Thread.sleep(5_000);
            } catch (InterruptedException e) {
                return;
            }
            boolean alive = false;
            try (DirectoryStream<Path> all = Files.newDirectoryStream(this.root.resolve("herramientas"), "vivo-*")) {
                for (Path p : all) alive |= System.currentTimeMillis() - Files.getLastModifiedTime(p).toMillis() < 25_000;
            } catch (IOException e) {
                alive = true;
            }
            if (alive) since = System.currentTimeMillis();
            else if (System.currentTimeMillis() - since > 30_000) System.exit(0);
        }
    }

    private void meet(Socket who) throws IOException, InterruptedException {
        who.setTcpNoDelay(true);
        who.setSoTimeout(15_000);
        DataInputStream in = new DataInputStream(who.getInputStream());
        OutputStream out = who.getOutputStream();
        byte[] hello = frame(in, 2048);
        In h = new In(hello);
        if (h.number() != 0) return;
        int version = h.number();
        h.text();
        h.at += 2;
        int wants = h.number();
        boolean dragons = version == DRAGONS, pokemon = version == POKEMON;
        int port = dragons ? Host.DRAGONS_PORT : Host.POKEMON_PORT;
        if (wants == 1) {
            Socket house = dragons || pokemon ? open(dragons, port) : null;
            if (house != null) relay(who, in, house, hello, null);
            else status(in, out, version, dragons, pokemon);
            return;
        }
        if (wants != 2 && wants != 3) return;
        byte[] name = frame(in, 4096);
        if (!dragons && !pokemon) {
            refuse(out, "Aquí se juega a Eight Dragons (Minecraft 26.4.1) o a Cobbleverse (Minecraft 1.21.1). Abre uno de los dos y vuelve a entrar.");
            return;
        }
        long until = System.currentTimeMillis() + PATIENCE, next = System.currentTimeMillis() + ASK;
        int asked = 0, answered = 0;
        who.setSoTimeout(500);
        while (true) {
            Socket house = asked == answered ? open(dragons, port) : null;
            if (house != null) {
                relay(who, in, house, hello, name);
                return;
            }
            if (!coming(dragons)) {
                refuse(out, (dragons ? "Eight Dragons" : "Cobbleverse") + " está cerrado ahora mismo.");
                return;
            }
            if (System.currentTimeMillis() > until) {
                refuse(out, "El mundo está tardando mucho. Vuelve a probar en un rato.");
                return;
            }
            // a question now and then, so that the game does not think that nobody is here
            if (System.currentTimeMillis() > next) {
                Out q = new Out();
                q.number(4);
                q.number(++asked);
                q.text("anfitrion:espera");
                q.send(out);
                next = System.currentTimeMillis() + ASK;
            }
            try {
                byte[] reply = frame(in, 4096);
                if (new In(reply).number() == 2) answered++;
                else return;
            } catch (SocketTimeoutException e) {
                // nothing said
            }
        }
    }

    /** Is a server on its way? */
    private boolean coming(boolean dragons) {
        String house = dragons ? "eight-dragons" : "cobbleverse", s = Files2.read(this.root.resolve(house).resolve("estado.txt")).strip();
        // what a computer that went out has left behind does not count
        try {
            if (System.currentTimeMillis() - Files.getLastModifiedTime(this.root.resolve("herramientas").resolve("vivo-" + house)).toMillis() > 25_000) return false;
        } catch (IOException e) {
            return false;
        }
        return s.equals("ARRANCANDO") || s.equals("REINICIANDO") || s.equals("ABIERTO");
    }

    private Socket open(boolean dragons, int port) {
        String s = Files2.read(this.root.resolve(dragons ? "eight-dragons" : "cobbleverse").resolve("estado.txt")).strip();
        // the old world still listens for a moment when it has already ended
        if (!s.equals("ABIERTO")) return null;
        Socket house = new Socket();
        try {
            house.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 1_000);
            house.setTcpNoDelay(true);
            return house;
        } catch (IOException e) {
            try {
                house.close();
            } catch (IOException ignored) {
            }
            return null;
        }
    }

    private static void relay(Socket who, InputStream in, Socket house, byte[] hello, byte[] name) throws IOException, InterruptedException {
        try (house) {
            who.setSoTimeout(0);
            OutputStream to = house.getOutputStream();
            Out.raw(to, hello);
            if (name != null) Out.raw(to, name);
            Thread back = Thread.ofVirtual().start(() -> {
                pour(house, who);
            });
            byte[] buffer = new byte[16384];
            int n;
            while ((n = in.read(buffer)) > 0) to.write(buffer, 0, n);
            house.shutdownOutput();
            back.join(5_000);
        }
    }

    private static void pour(Socket from, Socket to) {
        try {
            from.getInputStream().transferTo(to.getOutputStream());
        } catch (IOException ignored) {
        }
        try {
            to.close();
        } catch (IOException ignored) {
        }
    }

    private void status(DataInputStream in, OutputStream out, int version, boolean dragons, boolean pokemon) throws IOException {
        frame(in, 16);
        String text = dragons || pokemon ? (dragons ? "Eight Dragons" : "Cobbleverse") + "\\n" + (this.coming(dragons) ? "\u00a7eCreando el mundo... Entra y espera." : "\u00a77Cerrado ahora mismo.") : "Eight Dragons (26.4.1) y Cobbleverse (1.21.1)";
        Out s = new Out();
        s.number(0);
        s.text("{\"version\":{\"name\":\"26.4.1 / 1.21.1\",\"protocol\":" + (dragons || pokemon ? version : DRAGONS) + "},\"players\":{\"max\":0,\"online\":0},\"description\":{\"text\":\"" + text + "\"}}");
        s.send(out);
        byte[] ping = frame(in, 16);
        Out.raw(out, ping);
    }

    private static void refuse(OutputStream out, String why) throws IOException {
        Out o = new Out();
        o.number(0);
        o.text("{\"text\":\"" + why + "\"}");
        o.send(out);
    }

    // ---- how Minecraft writes

    private static byte[] frame(DataInputStream in, int most) throws IOException {
        int size = 0;
        for (int i = 0; ; i++) {
            // a pause is only allowed before a message, never in the middle of one
            int b = i == 0 ? in.read() : whole(in);
            if (b < 0) throw new EOFException();
            size |= (b & 127) << 7 * i;
            if (b < 128) break;
            if (i == 2) throw new IOException("size");
        }
        if (size < 1 || size > most) throw new IOException("size");
        byte[] all = new byte[size];
        for (int i = 0; i < size; i++) all[i] = (byte) whole(in);
        return all;
    }

    private static int whole(InputStream in) throws IOException {
        for (int tries = 0; ; tries++) {
            try {
                int b = in.read();
                if (b < 0) throw new EOFException();
                return b;
            } catch (SocketTimeoutException e) {
                if (tries > 20) throw new IOException("slow");
            }
        }
    }

    private static final class In {
        private final byte[] all;
        private int at;

        private In(byte[] all) {
            this.all = all;
        }

        private int number() throws IOException {
            int n = 0;
            for (int i = 0; i < 5; i++) {
                if (this.at >= this.all.length) throw new EOFException();
                int b = this.all[this.at++] & 255;
                n |= (b & 127) << 7 * i;
                if (b < 128) return n;
            }
            throw new IOException("number");
        }

        private void text() throws IOException {
            int n = this.number();
            if (n < 0 || this.at + n > this.all.length) throw new EOFException();
            this.at += n;
        }
    }

    private static final class Out {
        private final ByteArrayOutputStream all = new ByteArrayOutputStream();

        private void number(int n) {
            number(this.all, n);
        }

        private static void number(ByteArrayOutputStream to, int n) {
            while ((n & ~127) != 0) {
                to.write(n & 127 | 128);
                n >>>= 7;
            }
            to.write(n);
        }

        private void text(String s) {
            byte[] b = s.getBytes(StandardCharsets.UTF_8);
            this.number(b.length);
            this.all.writeBytes(b);
        }

        private void send(OutputStream out) throws IOException {
            raw(out, this.all.toByteArray());
        }

        private static void raw(OutputStream out, byte[] message) throws IOException {
            ByteArrayOutputStream f = new ByteArrayOutputStream();
            number(f, message.length);
            f.writeBytes(message);
            out.write(f.toByteArray());
            out.flush();
        }
    }
}
