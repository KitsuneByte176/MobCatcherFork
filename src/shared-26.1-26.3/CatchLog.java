package mcf;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class CatchLog {
    static Path file() { return Config.dir.resolve("mobcatcherfork-log.txt"); }

    static void add(Player who, String action, Entity mob) {
        if (!Config.log) return;
        String line = "%s %s %s %s at %d %d %d in %s%n".formatted(
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                who == null ? "Dispenser/unknown" : who.getPlainTextName(), action, mob.getPlainTextName(),
                mob.getBlockX(), mob.getBlockY(), mob.getBlockZ(), mob.level().dimension().identifier());
        try { Files.writeString(file(), line, StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (IOException e) { System.err.println("[mobcatcherfork] log error: " + e); }
    }

    static int show(CommandSourceStack source, int count) {
        try {
            List<String> all = Files.exists(file()) ? Files.readAllLines(file()) : List.of();
            if (all.isEmpty()) source.sendSuccess(() -> Component.literal("Nothing caught yet."), false);
            for (String s : all.subList(Math.max(0, all.size() - count), all.size()))
                source.sendSuccess(() -> Component.literal(s), false);
        } catch (IOException e) {
            source.sendSuccess(() -> Component.literal("Could not read the log."), false);
        }
        return 1;
    }
}
