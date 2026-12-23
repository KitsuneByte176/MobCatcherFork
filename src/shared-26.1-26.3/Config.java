package mcf;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Config {
    public static java.nio.file.Path dir;
    public static boolean protectTamed = true, protectNamed = true, protectVillagers = false,
            dispensers = true, effects = true, log = true;
    public static int cooldown = 5;
    public static Set<String> blocked = new HashSet<>();

    public static void load(java.nio.file.Path configDir) {
        dir = configDir;
        Path file = dir.resolve("mobcatcherfork.properties");
        try {
            if (!Files.exists(file)) Files.writeString(file, """
                # Mob Catcher (Fork). Restart the game or server after editing.
                # Only the owner can catch a tamed pet
                protect-tamed=true
                # Only operators can catch named mobs (owners can still catch their own pet)
                protect-named=true
                # true = only operators can catch villagers and wandering traders
                protect-villagers=false
                dispensers=true
                effects=true
                log=true
                cooldown-ticks=5
                # Mobs nobody can catch, for example: minecraft:warden,minecraft:allay
                blocked-mobs=
                """);
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(file)) { p.load(r); }
            protectTamed = bool(p, "protect-tamed", protectTamed);
            protectNamed = bool(p, "protect-named", protectNamed);
            protectVillagers = bool(p, "protect-villagers", protectVillagers);
            dispensers = bool(p, "dispensers", dispensers);
            effects = bool(p, "effects", effects);
            log = bool(p, "log", log);
            try { cooldown = Math.max(0, Integer.parseInt(p.getProperty("cooldown-ticks", "5").trim())); }
            catch (NumberFormatException ignored) {}
            for (String s : p.getProperty("blocked-mobs", "").split(",")) if (!s.isBlank()) blocked.add(s.trim());
        } catch (IOException e) {
            System.err.println("[mobcatcherfork] config error: " + e);
        }
    }
    static boolean bool(Properties p, String k, boolean d) {
        return Boolean.parseBoolean(p.getProperty(k, String.valueOf(d)).trim());
    }
}
