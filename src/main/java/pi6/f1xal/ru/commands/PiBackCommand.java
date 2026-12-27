package pi6.f1xal.ru.commands;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import pi6.f1xal.ru.PiBackRemake;
import pi6.f1xal.ru.menu.InventoryRestoreMenu;
import pi6.f1xal.ru.utils.DatabaseManager;
import pi6.f1xal.ru.utils.ExportManager;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class PiBackCommand implements CommandExecutor {

    private final PiBackRemake plugin;

    public PiBackCommand(PiBackRemake plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean isOwner = sender instanceof Player p && p.getName().equalsIgnoreCase(plugin.getOwnerName());

        if (args.length == 0) {
            if (!(sender instanceof Player viewer)) {
                sender.sendMessage("§cЭту команду может использовать только игрок!");
                return true;
            }

            if (!has(sender, "piback.use")) return true;

            InventoryRestoreMenu.openMainMenu(viewer, viewer.getUniqueId(), 0);
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "debug" -> {
                if (!isOwner) {
                    sender.sendMessage("§cЭта команда доступна только владельцу.");
                    return true;
                }

                PiBackRemake pl = plugin;
                boolean dbActive = pl.getDatabaseManager() != null && pl.getDatabaseManager().isOpen();

                sender.sendMessage("§8§m----------------------------------------");
                sender.sendMessage("§6§lPiBackRemake §7| §fDebug-панель");
                sender.sendMessage("§8§m----------------------------------------");
                sender.sendMessage("§7Версия плагина: §f" + pl.getDescription().getVersion());
                sender.sendMessage("§7Статус базы данных: " + (dbActive ? "§aАктивна (SQLite)" : "§cОтключена"));
                sender.sendMessage("§7Режим живого дебага: " + (pl.isDebugMode() ? "§aВКЛ" : "§cВЫКЛ"));
                sender.sendMessage("§7Зарегистрированные слушатели:");
                sender.sendMessage("  §a✔ §fPlayerDeathListener");
                sender.sendMessage("  §a✔ §fDropPickupListener");
                sender.sendMessage("  §a✔ §fMenuListener");
                sender.sendMessage("§7Онлайн игроков: §f" + Bukkit.getOnlinePlayers().size());
                sender.sendMessage("§8§m----------------------------------------");
            }

            case "debugon" -> {
                if (!isOwner) {
                    sender.sendMessage("§cЭта команда доступна только владельцу.");
                    return true;
                }

                plugin.setDebugMode(true);
                sender.sendMessage("§a[PiBack] Режим живого дебага ВКЛЮЧЁН. Теперь все действия плагина будут дублироваться тебе в чат.");
            }

            case "debugoff" -> {
                if (!isOwner) {
                    sender.sendMessage("§cЭта команда доступна только владельцу.");
                    return true;
                }

                plugin.setDebugMode(false);
                sender.sendMessage("§c[PiBack] Режим живого дебага ВЫКЛЮЧЕН.");
            }

            case "database" -> {
                if (!has(sender, "piback.database")) return true;
                handleDatabase(sender, args);
            }

            case "stats" -> {
                if (!has(sender, "piback.stats")) return true;
                handleStats(sender);
            }

            case "wipe" -> {
                if (!has(sender, "piback.wipe")) return true;
                handleWipe(sender, args);
            }

            case "reload" -> {
                if (!has(sender, "piback.reload")) return true;

                plugin.reloadSettings();
                sender.sendMessage("§aКонфигурация PiBackRemake перезагружена (включая автоочистку).");
            }

            case "help" -> sendHelp(sender);

            default -> {
                
                if (!has(sender, "piback.view")) return true;

                if (!(sender instanceof Player viewer)) {
                    sender.sendMessage("§cЭту команду может использовать только игрок!");
                    return true;
                }

                final String name = args[0];

                
                Player onlineTarget = Bukkit.getPlayerExact(name);
                if (onlineTarget != null) {
                    InventoryRestoreMenu.openMainMenu(viewer, onlineTarget.getUniqueId(), 0);
                    viewer.sendMessage("§7Просмотр записей игрока §f" + onlineTarget.getName());
                    return true;
                }

                
                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                    UUID uuid = resolveUuid(name);

                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!viewer.isOnline()) return;

                        if (uuid == null) {
                            viewer.sendMessage("§cИгрок §f" + name + " §cникогда не был на сервере!");
                            return;
                        }

                        InventoryRestoreMenu.openMainMenu(viewer, uuid, 0);
                        viewer.sendMessage("§7Просмотр записей игрока §f" + name);
                    });
                });
            }
        }

        return true;
    }

    private boolean has(CommandSender sender, String permission) {
        if (!sender.hasPermission(permission)) {
            sender.sendMessage("§cУ вас нет прав на это действие (§f" + permission + "§c).");
            return false;
        }
        return true;
    }

    private void handleDatabase(CommandSender sender, String[] args) {
        final DatabaseManager db = plugin.getDatabaseManager();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String action = args.length > 1 ? args[1].toLowerCase() : null;

            if (action == null || action.isEmpty()) {
                int count = db == null ? 0 : db.getTotalRecords();
                final boolean open = db != null && db.isOpen();
                long size = db == null ? 0 : db.getDatabaseSize();
                final long fSize = size;

                sendAsync(sender, lines -> {
                    lines.add("§8§m----------------------------------------");
                    lines.add("§6§lPiBack §7| §fБаза данных");
                    lines.add("§8§m----------------------------------------");
                    lines.add("§7Тип базы: §bSQLite");
                    lines.add("§7Статус: " + (open ? "§aОткрыта" : "§cЗакрыта"));
                    lines.add("§7Вес базы: §f" + formatSize(fSize));
                    lines.add("§7Всего записей: §f" + count);
                    lines.add("§8§m----------------------------------------");
                });
                return;
            }

            switch (action) {
                case "open" -> {
                    final boolean ok = db != null && db.open();
                    sendAsync(sender, lines -> lines.add(ok ? "§aБаза данных открыта." : "§cНе удалось открыть базу данных."));
                }

                case "closed", "close" -> {
                    if (db != null) db.close();
                    sendAsync(sender, lines -> lines.add("§cБаза данных закрыта (database is locked). Откройте её: /piback database open"));
                }

                case "status" -> {
                    if (db == null) {
                        sendAsync(sender, lines -> lines.add("§cБаза данных недоступна."));
                        return;
                    }

                    int count = db.getTotalRecords();
                    long size = db.getDatabaseSize();

                    final int fCount = count;
                    final boolean open = db.isOpen();
                    final long fSize = size;
                    final int maxPerPlayer = db.getMaxRecordsPerPlayer();

                    sendAsync(sender, lines -> {
                        lines.add("§8§m----------------------------------------");
                        lines.add("§6§lPiBack §7| §fПодробный статус БД");
                        lines.add("§8§m----------------------------------------");
                        lines.add("§7Тип: §bSQLite (WAL)");
                        lines.add("§7Файл: §f" + db.getDbFile().getAbsolutePath());
                        lines.add("§7Файл существует: " + (db.getDbFile().exists() ? "§aДа" : "§cНет"));
                        lines.add("§7Вес базы (с WAL): §f" + formatSize(fSize));
                        lines.add("§7Статус соединения: " + (open ? "§aОткрыта" : "§cЗакрыта"));
                        lines.add("§7Всего записей: §f" + fCount);
                        lines.add("§7Лимит записей на игрока: §f" + maxPerPlayer);
                        lines.add("§7Шифрование записей: §eВыключено");
                        lines.add("§8§m----------------------------------------");
                    });
                }

                case "weight", "size" -> {
                    if (db == null) {
                        sendAsync(sender, lines -> lines.add("§cБаза данных недоступна."));
                        return;
                    }

                    final long size = db.getDatabaseSize();
                    final boolean open = db.isOpen();

                    sendAsync(sender, lines -> {
                        lines.add("§7Вес базы данных (deaths.db + WAL): §f" + formatSize(size));
                        lines.add("§7Файл: §f" + db.getDbFile().getAbsolutePath());
                        lines.add("§7Статус: " + (open ? "§aОткрыта" : "§cЗакрыта"));
                    });
                }

                case "vacuum" -> {
                    if (db == null) {
                        sendAsync(sender, lines -> lines.add("§cБаза данных недоступна."));
                        return;
                    }

                    sendAsync(sender, lines -> lines.add("§7Оптимизация базы данных (VACUUM)…"));

                    final long reclaimed = db.vacuum();
                    final long size = db.getDatabaseSize();

                    sendAsync(sender, lines -> {
                        if (reclaimed < 0) {
                            lines.add("§cОшибка оптимизации БД. Проверьте консоль.");
                        } else {
                            lines.add("§aБаза данных оптимизирована. Освобождено: §f" + formatSize(reclaimed));
                        }
                        lines.add("§7Текущий вес базы: §f" + formatSize(size));
                    });
                }

                case "export" -> {
                    if (db == null || !db.isOpen()) {
                        sendAsync(sender, lines -> lines.add("§cБаза данных закрыта. Откройте её: §f/piback database open"));
                        return;
                    }

                    try {
                        final File snapshot = db.exportSnapshot();
                        sendAsync(sender, lines -> lines.add("§aСнимок БД создан: §f" + snapshot.getName() + " §7(" + formatSize(snapshot.length()) + ")"));
                        ExportManager.upload(sender, snapshot);
                    } catch (Exception e) {
                        sendAsync(sender, lines -> lines.add("§cОшибка экспорта: " + e.getMessage()));
                    }
                }

                default -> sendAsync(sender, lines -> lines.add("§cИспользование: §7/piback database <status|weight|vacuum|export|open|closed>"));
            }
        });
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage("§8§m----------------------------------------");
        sender.sendMessage("§6§lPiBackRemake §7| §fСправка §8• §fВерсия: §b" + plugin.getDescription().getVersion());
        sender.sendMessage("§8§m----------------------------------------");
        sender.sendMessage("§7/piback §8— §fоткрыть своё меню возврата §8(piback.use)");
        sender.sendMessage("§7/piback <игрок> §8— §fоткрыть меню записей игрока §8(piback.view)");
        sender.sendMessage("§7/piback help §8— §fэта справка");

        if (sender.hasPermission("piback.stats")) {
            sender.sendMessage("§7/piback stats §8— §fзаписи по игрокам");
        }

        if (sender.hasPermission("piback.wipe")) {
            sender.sendMessage("§7/piback wipe [all|<игрок>|picked [игрок]] §8— §fочистка записей");
        }

        if (sender.hasPermission("piback.database")) {
            sender.sendMessage("§7/piback database <status|weight|vacuum|export|open|closed> §8— §fуправление БД");
        }

        if (sender.hasPermission("piback.reload")) {
            sender.sendMessage("§7/piback reload §8— §fперезагрузка конфигурации");
        }

        if (sender instanceof Player p && p.getName().equalsIgnoreCase(plugin.getOwnerName())) {
            sender.sendMessage("§8§m--- Только владелец ---");
            sender.sendMessage("§7/piback debug|debugon|debugoff §8— §fживой дебаг");
        }

        sender.sendMessage("§8§m----------------------------------------");
    }

    private void handleStats(CommandSender sender) {
        final DatabaseManager db = plugin.getDatabaseManager();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            Map<String, Integer> byUuid = db.getRecordCountByUuid();

            List<String> lines = new ArrayList<>();
            lines.add("§8§m----------------------------------------");
            lines.add("§6§lPiBack §7| §fСтатистика записей");
            lines.add("§8§m----------------------------------------");
            lines.add("§7Игроков с записями: §f" + byUuid.size());

            int total = 0;

            for (Map.Entry<String, Integer> e : byUuid.entrySet()) {
                String uuid = e.getKey();
                UUID u;

                try {
                    u = UUID.fromString(uuid);
                } catch (Exception ex) {
                    continue;
                }

                String name = Bukkit.getOfflinePlayer(u).getName();
                if (name == null) name = uuid;

                total += e.getValue();
                lines.add("§7" + name + " §8- §f" + e.getValue());
            }

            lines.add("§7Всего записей: §f" + total);
            lines.add("§8§m----------------------------------------");

            sendAsync(sender, ln -> ln.addAll(lines));
        });
    }

    private void handleWipe(CommandSender sender, String[] args) {
        final DatabaseManager db = plugin.getDatabaseManager();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String a1 = args.length > 1 ? args[1].toLowerCase() : null;

            if ("picked".equals(a1)) {
                if (args.length > 2) {
                    UUID u = resolveUuid(args[2]);
                    if (u == null) {
                        sendAsync(sender, l -> l.add("§cИгрок " + args[2] + " не найден."));
                        return;
                    }

                    final String uname = args[2];
                    int removed = db.purgePickedItems(u.toString());
                    sendAsync(sender, l -> l.add("§aИз записей игрока §f" + uname + " §aудалено подобранных предметов: §f" + removed + "."));
                } else {
                    int removed = db.purgePickedItems(null);
                    sendAsync(sender, l -> l.add("§aИз всех записей удалено подобранных предметов: §f" + removed + "."));
                }
                return;
            }

            if ("all".equals(a1) || a1 == null) {
                int n = db.wipeAll();
                int pn = db.wipePendingAll();
                sendAsync(sender, l -> l.add("§cУдалено всех записей: §f" + n + "§c, отложенных возвратов: §f" + pn + "§c."));
                return;
            }

            UUID u = resolveUuid(a1);
            if (u == null) {
                sendAsync(sender, l -> l.add("§cИгрок " + args[1] + " не найден."));
                return;
            }

            final String uname = args[1];
            int n = db.wipePlayer(u.toString());
            int pn = db.wipePendingPlayer(u.toString());

            sendAsync(sender, l -> l.add("§cУдалено записей игрока §f" + uname + "§c: §f" + n + "§c, отложенных возвратов: §f" + pn + "§c."));
        });
    }

     
                                                  
     
    private UUID resolveUuid(String name) {
        OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(name);

        if (target == null) {
            target = Bukkit.getOfflinePlayer(name);
        }

        if (target == null) return null;
        if (!target.hasPlayedBefore() && !target.isOnline()) return null;

        return target.getUniqueId();
    }

    private void sendAsync(CommandSender sender, Consumer<List<String>> lines) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            var list = new ArrayList<String>();
            lines.accept(list);
            for (String s : list) sender.sendMessage(s);
        });
    }

    private String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " Б";
        if (bytes < 1024 * 1024) return String.format("%.1f КБ", bytes / 1024.0);
        return String.format("%.1f МБ", bytes / (1024.0 * 1024.0));
    }
}