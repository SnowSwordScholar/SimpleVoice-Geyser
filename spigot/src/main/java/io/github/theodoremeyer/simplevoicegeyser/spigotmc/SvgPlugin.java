package io.github.theodoremeyer.simplevoicegeyser.spigotmc;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import io.github.theodoremeyer.simplevoicegeyser.core.SvgCore;
import io.github.theodoremeyer.simplevoicegeyser.core.api.Platform;
import io.github.theodoremeyer.simplevoicegeyser.core.api.chat.SvgLogger;
import io.github.theodoremeyer.simplevoicegeyser.core.api.data.DataType;
import io.github.theodoremeyer.simplevoicegeyser.core.api.data.SvgFile;
import io.github.theodoremeyer.simplevoicegeyser.core.svc.VoiceChatBridge;
import io.github.theodoremeyer.simplevoicegeyser.spigotmc.impl.BukkitLogger;
import io.github.theodoremeyer.simplevoicegeyser.spigotmc.impl.SvgCommand;
import io.github.theodoremeyer.simplevoicegeyser.spigotmc.impl.SvgListener;
import io.github.theodoremeyer.simplevoicegeyser.spigotmc.impl.data.ConfigFile;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class SvgPlugin extends JavaPlugin implements Platform {

    private SvgCore core;

    private ConfigFile configFile;

    private BukkitLogger logger;
    private final Map<UUID, String> originalPlayerListNames = new ConcurrentHashMap<>();
    private final Map<UUID, String> originalPlayerListFooters = new ConcurrentHashMap<>();
    private final Map<UUID, String> webPresenceNames = new ConcurrentHashMap<>();

    //JAVA PLUGIN
    @Override
    public void onLoad() {
        logger = new BukkitLogger(getLogger());

        // Ensure plugin folder exists
        if (!getDataFolder().exists()) {
            boolean success = getDataFolder().mkdirs();
            if (!success) {
                logger.severe("Failed to create plugin data folder at " + getDataFolder().getAbsolutePath());
            }
        }

        // Define config file location
        File file = new File(getDataFolder(), "config.yml");

        // If the config file doesn't exist yet, copy defaults from resources
        if (!file.exists()) {
            saveResource("config.yml", false);
        }

        // Initialize ConfigFile wrapper
        this.configFile = new ConfigFile(file);

        this.core = new SvgCore(this);
    }

    @Override
    public void onEnable() {
        core.init();

        PluginCommand command = getCommand("svg");
        if (command == null) {
            logger.severe("Failed to register command: 'svg' not found in plugin.yml");
            SvgCore.disable();
            return;
        }
        command.setExecutor(new SvgCommand());

        SvgListener listener = new SvgListener();
        Bukkit.getPluginManager().registerEvents(listener, this);
    }

    @Override
    public void onDisable() {
        restoreWebPresenceIndicators();
        SvgCore.getWsManager().disconnectAllClients();
    }

    @Override
    public void disable() {
        Bukkit.getPluginManager().disablePlugin(this);
    }

    @Override
    public String getPrefix() {
        return ChatColor.GRAY + "[" + ChatColor.AQUA + "SVG" + ChatColor.GRAY + "] " + ChatColor.RESET;
    }

    @Override
    public String getServerMcVersion() {
        return Bukkit.getBukkitVersion().split("-")[0]; //e.g. "1.20.4"
    }

    @Override
    public String getServerPlatform() {
        return "spigot";
    }

    @Override
    public VoiceChatBridge registerVcBridge() {
        BukkitVoicechatService service = Bukkit.getServicesManager().load(BukkitVoicechatService.class);
        VoiceChatBridge bridge = null;

        if (service != null) { //make sure BukkitVoicechatService exists
            VoiceChatBridge voicechatBridge = new VoiceChatBridge();
            service.registerPlugin(voicechatBridge); //register the main api class
            bridge = voicechatBridge;
            getLogger().info("Registered plugin with Simple Voice Chat.");
        } else {
            getLogger().severe("Disabling due to: no voice chat found.");
            Bukkit.getPluginManager().disablePlugin(this);
        }

        return bridge;
    }

    @Override
    public SvgLogger getSvgLogger() {
        return logger;
    }

    @Override
    public SvgFile getFile(DataType type) {
        if (type == DataType.CONFIG) {
            return configFile;
        }
        return null;
    }

    @Override
    public boolean isDependencyEnabled(String name) {
        return Bukkit.getPluginManager().isPluginEnabled(name);
    }

    @Override
    public boolean hasAccountPermission(UUID uuid, String username, String permission) {
        Player onlinePlayer = Bukkit.getPlayer(uuid);
        if (onlinePlayer != null) {
            return onlinePlayer.hasPermission(permission);
        }

        LuckPerms luckPerms = Bukkit.getServicesManager().load(LuckPerms.class);
        if (luckPerms == null) {
            return false;
        }

        try {
            User user = luckPerms.getUserManager()
                    .loadUser(uuid, username)
                    .get(3, TimeUnit.SECONDS);
            return user != null
                    && user.getCachedData().getPermissionData().checkPermission(permission).asBoolean();
        } catch (Exception e) {
            logger.error("Failed to check offline permission '" + permission + "' for " + username, e);
            return false;
        }
    }

    @Override
    public void setWebPresenceIndicator(UUID uuid, String username, boolean online) {
        if (uuid == null) {
            return;
        }

        Runnable task = () -> {
            if (online) {
                webPresenceNames.put(uuid, sanitizePresenceName(username, uuid));
            } else {
                webPresenceNames.remove(uuid);
            }

            Player player = Bukkit.getPlayer(uuid);
            if (player == null) {
                if (!online) {
                    originalPlayerListNames.remove(uuid);
                    originalPlayerListFooters.remove(uuid);
                }
                updateWebPresenceFooter();
                return;
            }

            if (online) {
                originalPlayerListNames.putIfAbsent(uuid, safePlayerListName(player));
                String baseName = player.getName();
                player.setPlayerListName(ChatColor.AQUA + "[Web] " + ChatColor.RESET + baseName);
                updateWebPresenceFooter();
                return;
            }

            String originalName = originalPlayerListNames.remove(uuid);
            player.setPlayerListName(originalName != null ? originalName : player.getName());
            updateWebPresenceFooter();
        };

        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(this, task);
        }
    }

    @Override
    public void refreshWebPresenceIndicators() {
        Runnable task = () -> {
            for (Map.Entry<UUID, String> entry : webPresenceNames.entrySet()) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    originalPlayerListNames.putIfAbsent(entry.getKey(), safePlayerListName(player));
                    player.setPlayerListName(ChatColor.AQUA + "[Web] " + ChatColor.RESET + player.getName());
                }
            }
            updateWebPresenceFooter();
        };

        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(this, task);
        }
    }

    private void restoreWebPresenceIndicators() {
        Runnable task = () -> {
            for (Map.Entry<UUID, String> entry : originalPlayerListNames.entrySet()) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    player.setPlayerListName(entry.getValue());
                }
            }
            for (Map.Entry<UUID, String> entry : originalPlayerListFooters.entrySet()) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null) {
                    player.setPlayerListFooter(entry.getValue());
                }
            }
            originalPlayerListNames.clear();
            originalPlayerListFooters.clear();
            webPresenceNames.clear();
        };

        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(this, task);
        }
    }

    private void updateWebPresenceFooter() {
        String footer = buildWebPresenceFooter();
        boolean hasWebUsers = !webPresenceNames.isEmpty();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (hasWebUsers) {
                originalPlayerListFooters.putIfAbsent(player.getUniqueId(), safePlayerListFooter(player));
                player.setPlayerListFooter(footer);
                continue;
            }

            String originalFooter = originalPlayerListFooters.remove(player.getUniqueId());
            player.setPlayerListFooter(originalFooter != null ? originalFooter : "");
        }
    }

    private String buildWebPresenceFooter() {
        if (webPresenceNames.isEmpty()) {
            return "";
        }

        List<String> names = new ArrayList<>(webPresenceNames.values());
        Collections.sort(names);
        int shown = Math.min(12, names.size());
        String visibleNames = String.join(ChatColor.GRAY + ", " + ChatColor.RESET,
                names.subList(0, shown));
        if (names.size() > shown) {
            visibleNames += ChatColor.GRAY + " +" + (names.size() - shown);
        }
        return ChatColor.AQUA + "Web 在线: " + ChatColor.RESET + visibleNames;
    }

    private String sanitizePresenceName(String username, UUID uuid) {
        if (username == null || username.isBlank()) {
            return uuid.toString();
        }
        String cleaned = ChatColor.stripColor(username).trim();
        return cleaned.isEmpty() ? uuid.toString() : cleaned;
    }

    private String safePlayerListName(Player player) {
        String playerListName = player.getPlayerListName();
        return playerListName != null ? playerListName : player.getName();
    }

    private String safePlayerListFooter(Player player) {
        String footer = player.getPlayerListFooter();
        return footer != null ? footer : "";
    }
}
