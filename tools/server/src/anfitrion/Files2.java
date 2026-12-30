package anfitrion;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Small things with files. */
final class Files2 {
    private Files2() {
    }

    static String read(Path file) {
        try {
            String s = Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
            return s.startsWith("\uFEFF") ? s.substring(1) : s;
        } catch (IOException e) {
            return "";
        }
    }

    /** name = value, as the Notepad leaves it */
    static Map<String, String> settings(Path file) {
        Map<String, String> all = new LinkedHashMap<>();
        for (String line : read(file).split("\\R")) {
            int i = line.indexOf('=');
            if (line.isBlank() || line.strip().startsWith("#") || i < 1) continue;
            all.put(line.substring(0, i).strip().toLowerCase(), line.substring(i + 1).strip());
        }
        return all;
    }

    /** Sets these in a server.properties and leaves everything else as it is. */
    static void properties(Path file, Map<String, String> fixed, Map<String, String> ifMissing) throws IOException {
        List<String> out = new ArrayList<>();
        Map<String, String> todo = new LinkedHashMap<>(fixed), missing = new LinkedHashMap<>(ifMissing);
        for (String line : read(file).split("\\R")) {
            int i = line.indexOf('=');
            String key = i < 1 || line.startsWith("#") ? null : line.substring(0, i).strip();
            missing.remove(key);
            if (key != null && fixed.containsKey(key)) {
                String value = todo.remove(key);
                if (value != null) out.add(key + "=" + value);
            } else if (!line.isBlank()) out.add(line);
        }
        todo.forEach((k, v) -> out.add(k + "=" + v));
        missing.forEach((k, v) -> out.add(k + "=" + v));
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.write(file, out, StandardCharsets.UTF_8);
    }

    static void copy(Path from, Path to, Set<String> notAtTheTop) throws IOException {
        Files.walkFileTree(from, new SimpleFileVisitor<>() {
            private boolean skipped(Path p) {
                return p.getParent() != null && p.getParent().equals(from) && notAtTheTop.contains(p.getFileName().toString().toLowerCase());
            }

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes a) throws IOException {
                if (skipped(dir)) return FileVisitResult.SKIP_SUBTREE;
                Files.createDirectories(to.resolve(from.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes a) throws IOException {
                if (!skipped(file)) Files.copy(file, to.resolve(from.relativize(file).toString()), StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static void delete(Path what) throws IOException {
        if (!Files.exists(what)) return;
        Files.walkFileTree(what, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes a) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException e) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
