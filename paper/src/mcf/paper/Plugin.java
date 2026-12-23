package mcf.paper;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.MessageDigest;
import java.time.Duration;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import com.sun.net.httpserver.HttpServer;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public class Plugin extends JavaPlugin implements Listener {
    private NamespacedKey type, mob, mode, shot;
    private final Map<UUID, Integer> lastUse = new HashMap<>();
    private static final UUID PACK_ID = UUID.nameUUIDFromBytes("mobcatcherfork-pack".getBytes());
    private byte[] packBytes, packHash;
    private HttpServer web;
    private String packUrl;
    private String packHex;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        type = new NamespacedKey(this, "type");
        mob = new NamespacedKey(this, "mob");
        mode = new NamespacedKey(this, "release");
        shot = new NamespacedKey(this, "shot");
        ShapedRecipe net = new ShapedRecipe(new NamespacedKey(this, "net"), newNet());
        net.shape(" I ", "IEI", " I ");
        net.setIngredient('I', Material.IRON_INGOT);
        net.setIngredient('E', Material.ENDER_PEARL);
        Bukkit.addRecipe(net);
        ShapedRecipe gun = new ShapedRecipe(new NamespacedKey(this, "net_launcher"), newLauncher());
        gun.shape("III", " BP", "III");
        gun.setIngredient('I', Material.IRON_INGOT);
        gun.setIngredient('B', Material.BOW);
        gun.setIngredient('P', Material.ENDER_PEARL);
        Bukkit.addRecipe(gun);
        Bukkit.getPluginManager().registerEvents(this, this);
        setupPack();
    }

    @Override
    public void onDisable() { if (web != null) web.stop(0); }

    /** Sends the bundled resource pack to players on join, from a link or from a small built-in web server. */
    private void setupPack() {
        if (!getConfig().getBoolean("send-resource-pack")) return;
        try (InputStream in = getResource("pack.zip")) {
            if (in == null) { getLogger().warning("pack.zip is missing from the plugin jar"); return; }
            packBytes = in.readAllBytes();
            packHash = MessageDigest.getInstance("SHA-1").digest(packBytes);
            packHex = hex(packHash);
        } catch (Exception e) { getLogger().warning("Could not read the resource pack: " + e); return; }
        String repo = getConfig().getString("github-repo", "").trim();
        if (!repo.isEmpty()) { startGithubChecks(repo); return; }
        String link = getConfig().getString("resource-pack-url", "").trim();
        if (!link.isEmpty()) { packUrl = link; return; }
        String host = getConfig().getString("builtin-host-address", "").trim();
        int port = getConfig().getInt("builtin-host-port", 8163);
        if (host.isEmpty()) {
            getLogger().warning("send-resource-pack is on, but neither resource-pack-url nor builtin-host-address is set. No pack will be sent.");
            return;
        }
        try {
            web = HttpServer.create(new InetSocketAddress(port), 0);
            web.createContext("/mobcatcherfork.zip", ex -> {
                ex.getResponseHeaders().add("Content-Type", "application/zip");
                ex.sendResponseHeaders(200, packBytes.length);
                try (var out = ex.getResponseBody()) { out.write(packBytes); }
            });
            web.start();
            packUrl = "http://" + host + ":" + port + "/mobcatcherfork.zip";
            getLogger().info("Resource pack is hosted at " + packUrl + " (port " + port + " must be open to players)");
        } catch (IOException e) { getLogger().warning("Could not start the built-in web server on port " + port + ": " + e.getMessage()); }
    }

    private static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    /**
     * Pack hosting through a GitHub release: the plugin looks up the latest release of github-repo,
     * downloads the asset named in github-asset, checks its SHA-1 and hands players the public download link.
     * No port needs to be opened, and publishing a new release updates the pack for everyone.
     */
    private void startGithubChecks(String repo) {
        long ticks = Math.max(1, getConfig().getInt("github-check-hours", 6)) * 60L * 60L * 20L;
        Bukkit.getScheduler().runTaskTimerAsynchronously(this, () -> checkGithub(repo), 20L, ticks);
    }

    private void checkGithub(String repo) {
        String asset = getConfig().getString("github-asset", "MobCatcherFork-resourcepack.zip");
        try {
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NORMAL).build();
            HttpResponse<String> r = http.send(HttpRequest.newBuilder(
                    URI.create("https://api.github.com/repos/" + repo + "/releases/latest"))
                    .header("Accept", "application/vnd.github+json").timeout(Duration.ofSeconds(20)).build(),
                    HttpResponse.BodyHandlers.ofString());
            if (r.statusCode() != 200) { getLogger().warning("GitHub release check failed (HTTP " + r.statusCode() + ") for " + repo); return; }
            JsonArray assets = JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("assets");
            String url = null;
            for (JsonElement e : assets) {
                var o = e.getAsJsonObject();
                if (o.get("name").getAsString().equals(asset)) { url = o.get("browser_download_url").getAsString(); break; }
            }
            if (url == null) { getLogger().warning("No file named " + asset + " in the latest release of " + repo); return; }
            HttpResponse<byte[]> file = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60)).build(),
                    HttpResponse.BodyHandlers.ofByteArray());
            if (file.statusCode() != 200) { getLogger().warning("Could not download " + url); return; }
            String h = hex(MessageDigest.getInstance("SHA-1").digest(file.body()));
            String finalUrl = url;
            Bukkit.getScheduler().runTask(this, () -> {
                boolean changed = packUrl == null || !h.equals(packHex);
                packUrl = finalUrl; packHex = h;
                getLogger().info("Resource pack ready from GitHub (" + h + ")");
                if (changed) for (Player p : Bukkit.getOnlinePlayers()) sendPack(p);
            });
        } catch (Exception e) {
            getLogger().warning("GitHub resource pack check failed: " + e);
        }
    }

    private void sendPack(Player p) {
        if (packUrl == null || packHex == null) return;
        ResourcePackRequest req = ResourcePackRequest.resourcePackRequest()
                .packs(ResourcePackInfo.resourcePackInfo(PACK_ID, URI.create(packUrl), packHex))
                .replace(true).required(getConfig().getBoolean("require-resource-pack"))
                .prompt(Component.text("Mob Catcher (Fork) item pictures")).build();
        p.sendResourcePacks(req);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent ev) {
        if (!getConfig().getBoolean("send-resource-pack")) return;
        Player p = ev.getPlayer();
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) sendPack(p);
        }, 40L);
    }

    private static Component plain(String s) { return Component.text(s).decoration(TextDecoration.ITALIC, false); }

    private NamespacedKey look(String kind, Material fallback) {
        return (getConfig().getBoolean("use-resource-pack") || getConfig().getBoolean("send-resource-pack")) ? new NamespacedKey(this, kind.equals("net") ? "net" : "net_launcher") : fallback.getKey();
    }

    private ItemStack item(Material base, String kind, String name, Material look) {
        ItemStack s = new ItemStack(base);
        ItemMeta m = s.getItemMeta();
        m.getPersistentDataContainer().set(type, PersistentDataType.STRING, kind);
        m.itemName(plain(name));
        m.setItemModel(look(kind, look));
        s.setItemMeta(m);
        return s;
    }
    private ItemStack newNet() { return item(Material.FIREWORK_STAR, "net", "Catching Net", Material.COBWEB); }
    private ItemStack newLauncher() {
        ItemStack s = item(Material.CARROT_ON_A_STICK, "launcher", "Net Launcher (Capturing)", Material.CROSSBOW);
        return s;
    }
    private String kind(ItemStack s) {
        if (s == null || !s.hasItemMeta()) return null;
        return s.getItemMeta().getPersistentDataContainer().get(type, PersistentDataType.STRING);
    }
    private boolean isNet(ItemStack s) { return "net".equals(kind(s)); }
    private boolean filled(ItemStack s) { return isNet(s) && s.getItemMeta().getPersistentDataContainer().has(mob); }

    /** null = allowed. player is null for dispensers. */
    private String refusal(Entity e, Player player) {
        if (!(e instanceof Mob) && !(e instanceof ArmorStand)) return "You can't catch that";
        if (!e.isValid() || e.isDead() || e.isInsideVehicle() || !e.getPassengers().isEmpty()
                || e instanceof Wither || e instanceof EnderDragon
                || getConfig().getStringList("blocked-mobs").stream().anyMatch(s -> s.equalsIgnoreCase(e.getType().name())))
            return "You can't catch that";
        boolean admin = player != null && player.hasPermission("mobcatcher.admin");
        if (e instanceof Tameable t && t.getOwner() != null) {
            if (player != null && t.getOwner().getUniqueId().equals(player.getUniqueId())) return null;
            if (getConfig().getBoolean("protect-tamed")) return "That pet belongs to someone else";
        }
        if (getConfig().getBoolean("protect-named") && e.customName() != null && !admin) return "Only admins can catch named mobs";
        if (getConfig().getBoolean("protect-villagers") && e instanceof AbstractVillager && !admin)
            return "Only admins can catch villagers";
        return null;
    }

    /** Returns a single filled net and removes the mob, or null if the mob can't be saved. */
    private ItemStack capture(Entity e, Player player) {
        var snapshot = e.createSnapshot();
        if (snapshot == null) return null;
        ItemStack s = newNet();
        ItemMeta m = s.getItemMeta();
        m.getPersistentDataContainer().set(mob, PersistentDataType.STRING, snapshot.getAsString());
        String pretty = e.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        m.itemName(plain("Catching Net (" + pretty + ")"));
        List<Component> lore = new ArrayList<>();
        if (e.customName() != null) lore.add(plain("Name: ").append(e.customName()));
        if (e instanceof LivingEntity l) {
            var max = l.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
            lore.add(plain("Health: " + (int) Math.ceil(l.getHealth()) + (max == null ? "" : "/" + (int) Math.ceil(max.getValue()))));
        }
        if (e instanceof Ageable a) lore.add(plain(a.isAdult() ? "Adult" : "Baby"));
        if (e instanceof Tameable t && t.getOwner() != null)
            lore.add(plain("Owner: " + Objects.requireNonNullElse(t.getOwner().getName(), "unknown")));
        if (e instanceof Villager v)
            lore.add(plain("Job: " + v.getProfession().getKey().getKey() + " (level " + v.getVillagerLevel() + ")"));
        m.lore(lore);
        m.setMaxStackSize(1);
        s.setItemMeta(m);
        log(player, "caught", e);
        effect(e.getLocation(), Sound.ITEM_BUNDLE_INSERT);
        e.remove();
        return s;
    }

    private boolean release(ItemStack net, Location where, Player player) {
        String data = net.getItemMeta().getPersistentDataContainer().get(mob, PersistentDataType.STRING);
        try {
            Entity e = Bukkit.getEntityFactory().createEntitySnapshot(data).createEntity(where);
            if (!e.isValid()) return false;
            log(player, "released", e);
            effect(where, Sound.ITEM_BUNDLE_DROP_CONTENTS);
            return true;
        } catch (IllegalArgumentException ex) {
            getLogger().warning("Could not release a mob: " + ex.getMessage());
            return false;
        }
    }

    private static Location beside(org.bukkit.block.Block b, BlockFace face) {
        Location l = b.getRelative(face).getLocation().add(0.5, 0, 0.5);
        if (face == BlockFace.DOWN) l.subtract(0, 1, 0);
        return l;
    }

    private void effect(Location l, Sound sound) {
        if (!getConfig().getBoolean("effects")) return;
        l.getWorld().spawnParticle(Particle.POOF, l.clone().add(0, .5, 0), 15, .3, .3, .3, .02);
        l.getWorld().playSound(l, sound, 1f, 1f);
    }

    private boolean ready(Player p) {
        int now = Bukkit.getCurrentTick();
        Integer last = lastUse.get(p.getUniqueId());
        if (last != null && now - last < getConfig().getInt("cooldown-ticks")) return false;
        lastUse.put(p.getUniqueId(), now);
        return true;
    }

    /** Replace one empty net in the stack with the filled one. */
    private void giveFilled(Player p, EquipmentSlot hand, ItemStack full) {
        ItemStack held = p.getInventory().getItem(hand);
        if (held.getAmount() <= 1) { p.getInventory().setItem(hand, full); return; }
        held.setAmount(held.getAmount() - 1);
        p.getInventory().setItem(hand, held);
        for (ItemStack left : p.getInventory().addItem(full).values()) p.getWorld().dropItem(p.getLocation(), left);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntity(PlayerInteractEntityEvent ev) {
        ItemStack s = ev.getPlayer().getInventory().getItem(ev.getHand());
        if (!isNet(s)) return;
        ev.setCancelled(true);
        Player p = ev.getPlayer();
        if (filled(s) || !ready(p)) return;
        String no = refusal(ev.getRightClicked(), p);
        if (no != null) { p.sendActionBar(Component.text(no)); return; }
        ItemStack full = capture(ev.getRightClicked(), p);
        if (full != null) giveFilled(p, ev.getHand(), full);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent ev) {
        ItemStack s = ev.getItem();
        String k = kind(s);
        if (k == null || ev.getHand() == null) return;
        Action a = ev.getAction();
        if (a != Action.RIGHT_CLICK_AIR && a != Action.RIGHT_CLICK_BLOCK) return;
        Player p = ev.getPlayer();
        // respect claim plugins that already denied this block
        boolean denied = a == Action.RIGHT_CLICK_BLOCK && ev.useInteractedBlock() == Event.Result.DENY;
        ev.setCancelled(true);
        if (k.equals("net")) {
            if (denied || !filled(s) || ev.getClickedBlock() == null || !ready(p)) return;
            if (release(s, beside(ev.getClickedBlock(), ev.getBlockFace()), p))
                p.getInventory().setItem(ev.getHand(), newNet());
        } else if (p.isSneaking()) {
            ItemMeta m = s.getItemMeta();
            boolean releasing = !m.getPersistentDataContainer().has(mode);
            if (releasing) m.getPersistentDataContainer().set(mode, PersistentDataType.BYTE, (byte) 1);
            else m.getPersistentDataContainer().remove(mode);
            m.itemName(plain("Net Launcher (" + (releasing ? "Releasing" : "Capturing") + ")"));
            s.setItemMeta(m);
            p.getInventory().setItem(ev.getHand(), s);
        } else {
            fire(p, s.getItemMeta().getPersistentDataContainer().has(mode));
        }
    }

    private void fire(Player p, boolean releasing) {
        PlayerInventory inv = p.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!isNet(s) || filled(s) != releasing || !ready(p)) continue;
            ItemStack one = s.asOne();
            Snowball ball = p.launchProjectile(Snowball.class, p.getLocation().getDirection().multiply(3.2));
            ball.setItem(one);
            ball.getPersistentDataContainer().set(shot, PersistentDataType.BYTE_ARRAY, one.serializeAsBytes());
            s.setAmount(s.getAmount() - 1);
            inv.setItem(i, s);
            p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ARROW_SHOOT, 1f, 1f);
            return;
        }
    }

    @EventHandler
    public void onHit(ProjectileHitEvent ev) {
        byte[] bytes = ev.getEntity().getPersistentDataContainer().get(shot, PersistentDataType.BYTE_ARRAY);
        if (bytes == null) return;
        ev.setCancelled(true);
        ItemStack net = ItemStack.deserializeBytes(bytes);
        Player p = ev.getEntity().getShooter() instanceof Player pl ? pl : null;
        Location at = ev.getEntity().getLocation();
        if (filled(net)) {
            if (ev.getHitBlock() != null && release(net, beside(ev.getHitBlock(), ev.getHitBlockFace()), p)) net = newNet();
        } else if (ev.getHitEntity() != null && p != null && refusal(ev.getHitEntity(), p) == null
                // ask claim and protection plugins first
                && new PlayerInteractEntityEvent(p, ev.getHitEntity()).callEvent()) {
            ItemStack full = capture(ev.getHitEntity(), p);
            if (full != null) net = full;
        }
        at.getWorld().dropItem(at, net);
        ev.getEntity().remove();
    }

    @EventHandler(ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent ev) {
        ItemStack s = ev.getItem();
        if (kind(s) == null) return;
        if (!isNet(s) || !getConfig().getBoolean("dispensers")
                || !(ev.getBlock().getState() instanceof org.bukkit.block.Dispenser)) return;
        ev.setCancelled(true);
        var block = ev.getBlock();
        BlockFace face = ((Directional) block.getBlockData()).getFacing();
        ItemStack wanted = s.asOne();
        Bukkit.getScheduler().runTask(this, () -> {
            if (!(block.getState() instanceof org.bukkit.block.Dispenser d)) return;
            Inventory inv = d.getInventory();
            for (int i = 0; i < inv.getSize(); i++) {
                ItemStack have = inv.getItem(i);
                if (have == null || !have.isSimilar(wanted)) continue;
                if (filled(have)) {
                    if (release(have, beside(block, face), null)) inv.setItem(i, newNet());
                    return;
                }
                Location front = block.getRelative(face).getLocation().add(0.5, 0.5, 0.5);
                for (Entity e : front.getWorld().getNearbyEntities(front, .5, .5, .5)) {
                    if (refusal(e, null) != null) continue;
                    ItemStack full = capture(e, null);
                    if (full == null) continue;
                    have.setAmount(have.getAmount() - 1);
                    inv.setItem(i, have);
                    for (ItemStack left : inv.addItem(full).values()) front.getWorld().dropItem(front, left);
                    return;
                }
                return;
            }
        });
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent ev) {
        for (ItemStack s : ev.getInventory().getMatrix())
            if (kind(s) != null) { ev.getInventory().setResult(null); return; }
    }

    private Path logFile() { return getDataFolder().toPath().resolve("log.txt"); }

    private void log(Player who, String action, Entity e) {
        if (!getConfig().getBoolean("log")) return;
        Location l = e.getLocation();
        String line = "%s %s %s %s at %d %d %d in %s%n".formatted(
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")),
                who == null ? "Dispenser" : who.getName(), action, e.getType().name(),
                l.getBlockX(), l.getBlockY(), l.getBlockZ(), l.getWorld().getName());
        try {
            Files.createDirectories(logFile().getParent());
            Files.writeString(logFile(), line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) { getLogger().warning("Log error: " + ex.getMessage()); }
    }

    @Override
    public boolean onCommand(CommandSender to, Command cmd, String label, String[] args) {
        if (args.length == 0 || !args[0].equalsIgnoreCase("log")) return false;
        int n = 10;
        try { if (args.length > 1) n = Math.clamp(Integer.parseInt(args[1]), 1, 100); }
        catch (NumberFormatException ex) { return false; }
        try {
            List<String> all = Files.exists(logFile()) ? Files.readAllLines(logFile()) : List.of();
            if (all.isEmpty()) to.sendMessage("Nothing caught yet.");
            for (String line : all.subList(Math.max(0, all.size() - n), all.size())) to.sendMessage(line);
        } catch (IOException ex) { to.sendMessage("Could not read the log."); }
        return true;
    }
}
