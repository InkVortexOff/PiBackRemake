package pi6.f1xal.ru.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pi6.f1xal.ru.PiBackRemake;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PiBackTabCompleter implements TabCompleter {

    private final PiBackRemake plugin;

    public PiBackTabCompleter(PiBackRemake plugin) {
        this.plugin = plugin;
    }

    private static final List<String> DATABASE = Arrays.asList("status", "weight", "vacuum", "export", "open", "closed", "close");
    private static final List<String> WIPE = Arrays.asList("picked", "all");

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();
        String input = args[args.length - 1].toLowerCase();

        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            suggestions.add("help");
            if (sender.hasPermission("piback.stats")) suggestions.add("stats");
            if (sender.hasPermission("piback.wipe")) suggestions.add("wipe");
            if (sender.hasPermission("piback.database")) suggestions.add("database");
            if (sender.hasPermission("piback.reload")) suggestions.add("reload");
            if (sender instanceof Player p && p.getName().equalsIgnoreCase(plugin.getOwnerName())) {
                suggestions.add("debug");
                suggestions.add("debugon");
                suggestions.add("debugoff");
            }
            if (sender.hasPermission("piback.view") || sender.hasPermission("piback.admin")) {
                for (Player p : Bukkit.getOnlinePlayers()) suggestions.add(p.getName());
            }
            for (String s : suggestions) {
                if (s.toLowerCase().startsWith(input)) result.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("database") && sender.hasPermission("piback.database")) {
            for (String s : DATABASE) {
                if (s.toLowerCase().startsWith(input)) result.add(s);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("wipe") && sender.hasPermission("piback.wipe")) {
            for (String s : WIPE) {
                if (s.toLowerCase().startsWith(input)) result.add(s);
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("wipe") && args[1].equalsIgnoreCase("picked") && sender.hasPermission("piback.wipe")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(input)) result.add(p.getName());
            }
        }
        return result;
    }
}