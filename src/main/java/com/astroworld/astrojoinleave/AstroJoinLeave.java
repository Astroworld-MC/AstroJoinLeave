package com.astroworld.astrojoinleave;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * AstroJoinLeave - Custom join and leave messages plugin.
 * Supports per-permission group messages, first-join welcome,
 * and configurable title/actionbar on join.
 */
public class AstroJoinLeave extends JavaPlugin implements Listener {

    // Config values
    private String defaultJoinMessage;
    private String defaultLeaveMessage;
    private String firstJoinMessage;
    private boolean titleEnabled;
    private String titleText;
    private String subtitleText;
    private int titleFadeIn;
    private int titleStay;
    private int titleFadeOut;
    private boolean actionbarEnabled;
    private String actionbarText;

    /** Permission-based join messages, ordered by priority (first match wins) */
    private final Map<String, String> groupJoinMessages = new LinkedHashMap<>();

    /** Permission-based leave messages, ordered by priority (first match wins) */
    private final Map<String, String> groupLeaveMessages = new LinkedHashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadConfigValues();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("AstroJoinLeave enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("AstroJoinLeave disabled.");
    }

    /**
     * Load all configuration values from config.yml.
     */
    private void loadConfigValues() {
        reloadConfig();

        // Join/leave templates
        defaultJoinMessage = getConfig().getString("join-message", "&a+ &7%player% joined the server");
        defaultLeaveMessage = getConfig().getString("leave-message", "&c- &7%player% left the server");
        firstJoinMessage = getConfig().getString("first-join-message",
                "&6&l>> &eWelcome &b%player% &eto Astroworld for the first time! &6&l<<");

        // Title settings
        titleEnabled = getConfig().getBoolean("title.enabled", true);
        titleText = getConfig().getString("title.title", "&6Welcome!");
        subtitleText = getConfig().getString("title.subtitle", "&7Enjoy your stay on &bAstroworld");
        titleFadeIn = getConfig().getInt("title.fade-in", 10);
        titleStay = getConfig().getInt("title.stay", 40);
        titleFadeOut = getConfig().getInt("title.fade-out", 10);

        // Actionbar settings
        actionbarEnabled = getConfig().getBoolean("actionbar.enabled", true);
        actionbarText = getConfig().getString("actionbar.text", "&aWelcome to Astroworld, &f%player%&a!");

        // Load group-specific join messages
        groupJoinMessages.clear();
        ConfigurationSection joinGroups = getConfig().getConfigurationSection("group-join-messages");
        if (joinGroups != null) {
            for (String permission : joinGroups.getKeys(false)) {
                groupJoinMessages.put(permission, joinGroups.getString(permission));
            }
        }

        // Load group-specific leave messages
        groupLeaveMessages.clear();
        ConfigurationSection leaveGroups = getConfig().getConfigurationSection("group-leave-messages");
        if (leaveGroups != null) {
            for (String permission : leaveGroups.getKeys(false)) {
                groupLeaveMessages.put(permission, leaveGroups.getString(permission));
            }
        }
    }

    /**
     * Apply color codes and replace placeholders.
     */
    private String formatMessage(String message, Player player) {
        message = message.replace("%player%", player.getName());
        message = message.replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()));
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    /**
     * Get the join message for a player based on their permissions.
     * Falls back to default if no group permission matches.
     */
    private String getJoinMessage(Player player) {
        for (Map.Entry<String, String> entry : groupJoinMessages.entrySet()) {
            if (player.hasPermission(entry.getKey())) {
                return entry.getValue();
            }
        }
        return defaultJoinMessage;
    }

    /**
     * Get the leave message for a player based on their permissions.
     * Falls back to default if no group permission matches.
     */
    private String getLeaveMessage(Player player) {
        for (Map.Entry<String, String> entry : groupLeaveMessages.entrySet()) {
            if (player.hasPermission(entry.getKey())) {
                return entry.getValue();
            }
        }
        return defaultLeaveMessage;
    }

    // ---- Event Listeners ----

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Check if this is a first-time join
        if (!player.hasPlayedBefore()) {
            event.setJoinMessage(formatMessage(firstJoinMessage, player));
        } else {
            event.setJoinMessage(formatMessage(getJoinMessage(player), player));
        }

        // Send title on join (delayed 1 tick so player is fully loaded)
        if (titleEnabled) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (player.isOnline()) {
                    player.sendTitle(
                            formatMessage(titleText, player),
                            formatMessage(subtitleText, player),
                            titleFadeIn,
                            titleStay,
                            titleFadeOut
                    );
                }
            }, 5L);
        }

        // Send actionbar on join
        if (actionbarEnabled) {
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (player.isOnline()) {
                    player.sendActionBar(formatMessage(actionbarText, player));
                }
            }, 5L);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        event.setQuitMessage(formatMessage(getLeaveMessage(player), player));
    }

    // ---- Commands ----

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("jl")) {
            return false;
        }

        if (args.length == 0 || !args[0].equalsIgnoreCase("reload")) {
            sender.sendMessage(ChatColor.YELLOW + "Usage: /jl reload");
            return true;
        }

        if (!sender.hasPermission("astrojl.reload")) {
            sender.sendMessage(ChatColor.RED + "No permission.");
            return true;
        }

        loadConfigValues();
        sender.sendMessage(ChatColor.GREEN + "AstroJoinLeave config reloaded!");
        return true;
    }
}
