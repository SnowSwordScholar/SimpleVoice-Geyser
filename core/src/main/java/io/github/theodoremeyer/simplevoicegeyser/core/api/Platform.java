package io.github.theodoremeyer.simplevoicegeyser.core.api;

import io.github.theodoremeyer.simplevoicegeyser.core.api.chat.SvgLogger;
import io.github.theodoremeyer.simplevoicegeyser.core.api.data.DataType;
import io.github.theodoremeyer.simplevoicegeyser.core.api.data.SvgFile;
import io.github.theodoremeyer.simplevoicegeyser.core.svc.VoiceChatBridge;

import java.io.File;
import java.util.UUID;

/**
 * Represents the bridge between a platform like spigot and SVG core
 */
public interface Platform {

    /**
     * Disable in case of error
     */
    void disable();

    /**
     * The Prefix for Logging
     * @return the prefix
     */
    String getPrefix();

    /**
     * The server's mc version
     * @return mc version (x.x.x)
     */
    String getServerMcVersion();

    /**
     * The Server platform
     * @return platform: bukkit, fabric, etc
     */
    String getServerPlatform();

    /**
     * Register VoiceChatBridge
     * @return the registered bridge
     */
    VoiceChatBridge registerVcBridge();

    /**
     * Logger
     * @return logger
     */
    SvgLogger getSvgLogger();

    /**
     * Get a file saved to disk
     * @param type which file to get
     * @return the file
     */
    SvgFile getFile(DataType type);

    /**
     * Get the DataFolder to save internal data in
     * @return datafolder
     */
    File getDataFolder();

    /**
     * Figure out if a mod/plugin is enabled
     * @param name the name of the dependency
     * @return if its enabled
     */
    boolean isDependencyEnabled(String name);

    /**
     * Checks an account permission even when the player is not currently online.
     * @param uuid player UUID
     * @param username last known username
     * @param permission permission node
     * @return true if the account has the permission
     */
    default boolean hasAccountPermission(UUID uuid, String username, String permission) {
        return false;
    }

    /**
     * Shows or clears a web presence marker for an online Minecraft player.
     * Platforms that cannot safely edit the player list can leave this as a no-op.
     * @param uuid player UUID
     * @param username last known username
     * @param online true when the web session is authenticated and connected
     */
    default void setWebPresenceIndicator(UUID uuid, String username, boolean online) {}

    /**
     * Re-applies web presence markers to online players.
     */
    default void refreshWebPresenceIndicators() {}

}
