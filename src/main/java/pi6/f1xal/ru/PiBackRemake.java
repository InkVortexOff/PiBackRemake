package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import pi6.f1xal.ru.commands.PiBackCommand;
import pi6.f1xal.ru.commands.PiBackTabCompleter;
import pi6.f1xal.ru.listener.DropPickupListener;
import pi6.f1xal.ru.listener.MenuListener;
import pi6.f1xal.ru.listener.PendingRestoreListener;
import pi6.f1xal.ru.listener.PlayerDeathListener;
import pi6.f1xal.ru.utils.DatabaseManager;

import java.time.LocalDate;

public class PiBackRemake extends JavaPlugin {

    private static PiBackRemake instance;
    private DatabaseManager databaseManager;
    private boolean debugMode = false;
    private BukkitTask autoClearTask;

    @Override
    public void onEnable() {
        instance = this;

        saveDefaultConfig();
        getConfig().options().copyDefaults(true);
        saveConfig();

        this.databaseManager = new DatabaseManager(this);

        getServer().getPluginManager().registerEvents(new PlayerDeathListener(this), this);
        getServer().getPluginManager().registerEvents(new DropPickupListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);
        getServer().getPluginManager().registerEvents(new PendingRestoreListener(this), this);

        if (getCommand("piback") != null) {
            getCommand("piback").setExecutor(new PiBackCommand(this));
            getCommand("piback").setTabCompleter(new PiBackTabCompleter(this));
        }

        
        

        startAutoClear();

        pi6.f1xal.lib.Startup.printManaged(this, "PiBackRemake", new String[]{});
    }

    @Override
    public void onDisable() {
        Bukkit.getScheduler().cancelTasks(this);
        if (databaseManager != null) {
            databaseManager.close();
        }
        pi6.f1xal.lib.Startup.printDisable("PiBackRemake");
    }

    private void startAutoClear() {
        if (!getConfig().getBoolean("auto-clear.enabled", false)) return;
        long interval = Math.max(5L, getConfig().getLong("auto-clear.interval-minutes", 60)) * 1200L;
        autoClearTask = getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
            int days = Math.max(1, getConfig().getInt("auto-clear.days", 7));
            String cutoff = LocalDate.now().minusDays(days).toString(); 
            int deleted = databaseManager.deleteOlderThan(cutoff);
            if (deleted > 0) {
                getLogger().info("Автоочистка удалила " + deleted + " записей старше " + days + " дн.");
            }
        }, interval, interval);
    }

                                                                               
    public void reloadSettings() {
        reloadConfig();
        if (autoClearTask != null) {
            autoClearTask.cancel();
            autoClearTask = null;
        }
        startAutoClear();
        getLogger().info("Конфигурация PiBackRemake перезагружена.");
    }

    public void playSound(Player player, String configPath, String defaultSound) {
        if (player == null || !player.isOnline()) return;
        if (!getConfig().getBoolean(configPath, true)) return;
        try {
            player.playSound(player.getLocation(), Sound.valueOf(defaultSound), 1.0f, 1.0f);
        } catch (IllegalArgumentException ignored) {
            
        }
    }

    public String color(String text) {
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text == null ? "" : text);
    }

    public static PiBackRemake getInstance() { return instance; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }

    public String getOwnerName() { return "f1xal"; }

    public boolean isDebugMode() { return debugMode; }
    public void setDebugMode(boolean debugMode) { this.debugMode = debugMode; }
}