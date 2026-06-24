package me.xNotSMP.anfangPlugin;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.ChatColor;

public final class ChatUtils {
    private static final Pattern HEX_PATTERN = Pattern.compile("#([A-Fa-f0-9]{6})");

    private ChatUtils() {
    }

    public static String colorize(String input) {
        if (input == null) {
            return "";
        }

        // First translate legacy '&' color codes
        String translated = ChatColor.translateAlternateColorCodes('&', input);

        // Replace hex codes like #RRGGBB with the platform ChatColor
        Matcher matcher = HEX_PATTERN.matcher(translated);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            String replacement = net.md_5.bungee.api.ChatColor.of("#" + hex).toString();
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
