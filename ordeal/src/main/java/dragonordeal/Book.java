package dragonordeal;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** What outlives every world: which one this is, the longest of all, and how each of them ended. */
final class Book {
    static final class Page {
        int intento;
        long segundos;
        String quien, como, fecha;
        /** the same as «como», but so that everybody reads it in their own language */
        com.google.gson.JsonElement texto;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = Path.of("reto", "reto.json");
    int intento = 1, mejorIntento;
    long mejorSegundos;
    boolean ganado;
    List<Page> historia = new ArrayList<>();

    static Book open() {
        try {
            if (Files.exists(FILE)) {
                Book book = GSON.fromJson(Files.readString(FILE), Book.class);
                if (book != null && book.historia != null) return book;
            }
        } catch (Exception e) {
            LogUtils.getLogger().error("reto.json no se puede leer; se empieza otro", e);
            try {
                Files.move(FILE, FILE.resolveSibling("reto-estropeado.json"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
        }
        return new Book();
    }

    void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Path next = FILE.resolveSibling("reto.tmp");
            Files.writeString(next, GSON.toJson(this));
            Files.move(next, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LogUtils.getLogger().error("reto.json no se puede guardar", e);
        }
    }

    Book copy() {
        return GSON.fromJson(GSON.toJson(this), Book.class);
    }

    /** @return whether no other one had lasted so long */
    boolean close(long seconds, String who, String how, com.google.gson.@org.jspecify.annotations.Nullable JsonElement text) {
        Page page = new Page();
        page.intento = this.intento;
        page.segundos = seconds;
        page.quien = who;
        page.como = how;
        page.texto = text;
        page.fecha = java.time.LocalDate.now().toString();
        this.historia.add(page);
        boolean best = seconds > this.mejorSegundos;
        if (best) {
            this.mejorSegundos = seconds;
            this.mejorIntento = this.intento;
        }
        this.intento++;
        this.ganado = false;
        return best;
    }

    static String time(long seconds) {
        long h = seconds / 3600, m = seconds / 60 % 60;
        return h > 0 ? h + " h " + m + " min" : m > 0 ? m + " min" : seconds + " s";
    }
}
