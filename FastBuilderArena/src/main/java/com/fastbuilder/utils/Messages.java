package com.fastbuilder.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public class Messages {

    private final JavaPlugin plugin;
    private FileConfiguration config;
    private String prefix;

    public Messages(JavaPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        File file = new File(plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        config = YamlConfiguration.loadConfiguration(file);
        prefix = Utils.color(config.getString("prefix", "&8[&bFastBuilder&8] "));
    }

    public String getPrefix() {
        return prefix;
    }

    public String get(String path) {
        return Utils.color(config.getString(path, path));
    }

    public String get(String path, String defaultValue) {
        return Utils.color(config.getString(path, defaultValue));
    }

    public String format(String path, String... replacements) {
        String msg = config.getString(path, path);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            msg = msg.replace(replacements[i], replacements[i + 1]);
        }
        return Utils.color(msg);
    }

    public String formatPrefixed(String path, String... replacements) {
        return prefix + format(path, replacements);
    }

    public void send(CommandSender sender, String path, String... replacements) {
        sender.sendMessage(format(path, replacements));
    }

    public void sendPrefixed(CommandSender sender, String path, String... replacements) {
        sender.sendMessage(formatPrefixed(path, replacements));
    }
}
