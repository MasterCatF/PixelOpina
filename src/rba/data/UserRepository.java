package rba.data;

import rba.model.Role;
import rba.model.User;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repositorio de usuarios en memoria ({@link HashMap}) con persistencia en
 * {@code data/users.db}. El archivo solo contiene salt + hash, nunca contraseñas.
 */
public class UserRepository {

    private static final String SEP = "|";
    private final Path file;
    private final Map<String, User> users = new HashMap<>();

    public UserRepository() {
        this(Paths.get("data", "users.db"));
    }

    public UserRepository(Path file) {
        this.file = file;
    }

    public synchronized boolean load() {
        users.clear();
        if (!Files.exists(file)) return false;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] p = line.split("\\|", -1);
                if (p.length < 7) continue;
                User u = new User(p[0], p[1], Role.valueOf(p[2]), p[3], p[4], Integer.parseInt(p[5]), parse(p[6]));
                if (p.length > 7) u.setLockedUntil(parse(p[7]));
                if (p.length > 8) u.setLastLogin(parse(p[8]));
                if (p.length > 9 && !p[9].equals("-")) u.setLastLoginIp(p[9]);
                if (p.length > 10) u.setConsecutiveFailures(Integer.parseInt(p[10]));
                users.put(u.getUsername(), u);
            }
            return !users.isEmpty();
        } catch (IOException | RuntimeException e) {
            System.err.println("No se pudo leer " + file + ": " + e.getMessage());
            users.clear();
            return false;
        }
    }

    public synchronized void save() {
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                w.write("# Sentinel RBA - almacén de credenciales (las contraseñas NUNCA se guardan en texto plano)");
                w.newLine();
                w.write("# usuario|nombre|rol|salt(Base64)|hash SHA-256(hex)|iteraciones|creado|bloqueadoHasta|ultimoAcceso|ultimaIp|fallos");
                w.newLine();
                for (User u : findAll()) {
                    w.write(String.join(SEP, u.getUsername(), clean(u.getFullName()), u.getRole().name(),
                            u.getSalt(), u.getPasswordHash(), String.valueOf(u.getIterations()),
                            str(u.getCreatedAt()), str(u.getLockedUntil()), str(u.getLastLogin()),
                            u.getLastLoginIp() == null ? "-" : u.getLastLoginIp(),
                            String.valueOf(u.getConsecutiveFailures())));
                    w.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("No se pudo guardar " + file + ": " + e.getMessage());
        }
    }

    public synchronized Optional<User> find(String username) {
        return Optional.ofNullable(users.get(username));
    }

    public synchronized boolean exists(String username) { return users.containsKey(username); }

    public synchronized void put(User u) {
        users.put(u.getUsername(), u);
        save();
    }

    public synchronized boolean delete(String username) {
        boolean removed = users.remove(username) != null;
        if (removed) save();
        return removed;
    }

    public synchronized List<User> findAll() {
        List<User> list = new ArrayList<>(users.values());
        list.sort(Comparator.comparing(User::getUsername));
        return list;
    }

    public Path getFile() { return file.toAbsolutePath(); }

    private static String clean(String s) { return s.replace(SEP, "/").replace("\n", " "); }
    private static String str(LocalDateTime t) { return t == null ? "-" : t.toString(); }
    private static LocalDateTime parse(String s) { return s == null || s.equals("-") || s.isBlank() ? null : LocalDateTime.parse(s); }
}
