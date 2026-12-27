package pi6.f1xal.ru.menu;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import pi6.f1xal.ru.PiBackRemake;
import pi6.f1xal.ru.model.DeathRecord;
import pi6.f1xal.ru.utils.DeathIcons;
import pi6.f1xal.ru.utils.InventorySerializer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class InventoryRestoreMenu {
    private static final int RECORDS_PER_PAGE = 45;

    public static void openMainMenu(Player player, int page) {
        openMainMenu(player, player.getUniqueId(), page);
    }

    public static void openMainMenu(Player viewer, UUID targetUUID, int page) {
        PiBackRemake plugin = PiBackRemake.getInstance();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int total = plugin.getDatabaseManager().getDeathsCount(targetUUID);
            int totalPages = Math.max(1, (int) Math.ceil(total / (double) RECORDS_PER_PAGE));
            int currentPage = page;
            if (currentPage < 0) currentPage = 0;
            if (currentPage >= totalPages) currentPage = totalPages - 1;
            List<DeathRecord> records = plugin.getDatabaseManager().getDeaths(targetUUID, RECORDS_PER_PAGE, currentPage * RECORDS_PER_PAGE);

            final int fPage = currentPage;
            final int fTotalPages = totalPages;
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!viewer.isOnline()) return;

                MainMenuHolder holder = new MainMenuHolder(fPage, targetUUID);
                Inventory inventory = Bukkit.createInventory(holder, 54, "§8Возврат инвентаря | Стр. " + (fPage + 1));
                holder.setInventory(inventory);

                ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
                for (int i = 0; i < 54; i++) inventory.setItem(i, filler);

                if (total == 0) {
                    inventory.setItem(22, createItem(Material.BARRIER, "§cНет сохранённых записей", "§7Этот игрок ещё не умирал или записи удалены."));
                }

                for (int i = 0; i < records.size(); i++) {
                    inventory.setItem(i, createRecordItem(records.get(i)));
                }

                if (fPage > 0) inventory.setItem(48, createItem(Material.ARROW, "§aПредыдущая страница"));
                inventory.setItem(49, createItem(Material.BOOK, "§cЗакрыть"));
                if (fPage < fTotalPages - 1) inventory.setItem(50, createItem(Material.ARROW, "§aСледующая страница"));

                viewer.openInventory(inventory);
                plugin.playSound(viewer, "sounds.gui-open", "BLOCK_CHEST_OPEN");
            });
        });
    }

                                                                                               
    private static ItemStack createRecordItem(DeathRecord record) {
        PiBackRemake plugin = PiBackRemake.getInstance();
        ItemStack item = new ItemStack(DeathIcons.icon(record.getReason()));
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6Запись #" + record.getId());
        meta.setLore(Arrays.asList(
                "§7Дата: §f" + record.getDate(),
                "§7Время: §f" + record.getTime(),
                "§7Причина: §f" + record.getReason(),
                "§7Категория: §f" + DeathIcons.category(record.getReason()),
                "§7Статус: " + statusText(record.getStatus()),
                "§7Мир: §f" + (record.getWorld() == null ? "?" : record.getWorld()),
                "§7Координаты: §f" + record.getX() + " " + record.getY() + " " + record.getZ(),
                "", "§eНажмите, чтобы просмотреть"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "record_id"), PersistentDataType.STRING, String.valueOf(record.getId()));
        item.setItemMeta(meta);
        return item;
    }

    public static void openInventoryView(Player viewer, int recordId) {
        openInventoryView(viewer, recordId, false);
    }

    public static void openInventoryView(Player viewer, int recordId, boolean partialMode) {
        PiBackRemake plugin = PiBackRemake.getInstance();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord record = plugin.getDatabaseManager().getDeath(recordId);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!viewer.isOnline()) return;
                if (record == null) { viewer.sendMessage("§cЗапись не найдена."); return; }

                ViewInventoryHolder holder = new ViewInventoryHolder(record.getId());
                holder.setPartialMode(partialMode);
                Inventory inventory = Bukkit.createInventory(holder, 54, "§8Просмотр инвентаря #" + record.getId());
                holder.setInventory(inventory);

                ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
                for (int i = 0; i < 54; i++) inventory.setItem(i, filler);
                for (int i = 0; i <= 40; i++) inventory.setItem(i, new ItemStack(Material.AIR));

                ItemStack[] inventoryItems = InventorySerializer.fromBase64(record.getInventory());
                for (int i = 0; i < Math.min(inventoryItems.length, 36); i++) {
                    if (inventoryItems[i] != null) inventory.setItem(i, inventoryItems[i]);
                }

                ItemStack[] armor = InventorySerializer.fromBase64(record.getArmor());
                if (armor.length >= 4) {
                    if (armor[0] != null) inventory.setItem(36, armor[0]);
                    if (armor[1] != null) inventory.setItem(37, armor[1]);
                    if (armor[2] != null) inventory.setItem(38, armor[2]);
                    if (armor[3] != null) inventory.setItem(39, armor[3]);
                }

                ItemStack[] offhand = InventorySerializer.fromBase64(record.getOffhand());
                if (offhand.length > 0 && offhand[0] != null) inventory.setItem(40, offhand[0]);

                ItemStack expItem = new ItemStack(Material.EXPERIENCE_BOTTLE);
                ItemMeta expMeta = expItem.getItemMeta();
                expMeta.setDisplayName("§aОпыт игрока");
                expMeta.setLore(Arrays.asList("§7Уровень: §f" + record.getLevel(), "§7Прогресс: §f" + Math.round(record.getExp() * 100) + "%"));
                expItem.setItemMeta(expMeta);
                inventory.setItem(41, expItem);

                boolean canRestore = viewer.hasPermission("piback.restore");
                boolean canPartial = viewer.hasPermission("piback.restore.partial")
                        && plugin.getConfig().getBoolean("restore.allow-partial-restore", true);
                boolean canTeleport = viewer.hasPermission("piback.teleport")
                        && plugin.getConfig().getBoolean("restore.allow-teleport", true);
                boolean canClear = viewer.hasPermission("piback.clear")
                        && plugin.getConfig().getBoolean("restore.allow-clear-record", true);

                if (canRestore) {
                    inventory.setItem(45, createItem(Material.EMERALD_BLOCK, "§aВернуть инвентарь", "§7Нажмите, чтобы вернуть сохранённые предметы,", "§7броню, предмет в левой руке и опыт.", "§7Дальше спросим — куда положить (себе / владельцу)."));
                }

                if (canPartial) {
                    if (partialMode) {
                        inventory.setItem(46, createItem(Material.CHEST, "§aЧастичное восстановление: ВКЛ", "§7Режим выбора отдельных предметов.", "§7Нажмите на предмет — спросим, куда его положить."));
                    } else {
                        inventory.setItem(46, createItem(Material.CHEST, "§eЧастичное восстановление", "§7Нажмите, чтобы включить режим", "§7выбора отдельных предметов."));
                    }
                }

                if (canTeleport) {
                    inventory.setItem(48, createItem(Material.ENDER_PEARL, "§eТелепорт к месту смерти", "§7Перенестись к точке гибели."));
                }

                inventory.setItem(49, createItem(Material.ARROW, "§eНазад"));

                if (canClear) {
                    inventory.setItem(53, createItem(Material.LAVA_BUCKET, "§cОчистить запись", "§7Нажмите, чтобы удалить эту запись.", "§7Предметы возвращены не будут."));
                }

                viewer.openInventory(inventory);
                plugin.playSound(viewer, "sounds.gui-open", "BLOCK_CHEST_OPEN");
            });
        });
    }

                                                                             
    private static String statusText(String status) {
        if (status == null || status.isEmpty()) status = "new";
        return switch (status) {
            case "partial" -> "§eЧастично возвращена";
            case "pending" -> "§bВыдана при входе";
            case "new" -> "§aНовая";
            default -> "§7" + status;
        };
    }

                                                                                    
    public static void openTargetChooseMenu(Player viewer, int recordId, boolean partialMode, int itemSlot) {
        PiBackRemake plugin = PiBackRemake.getInstance();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord record = plugin.getDatabaseManager().getDeath(recordId);
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!viewer.isOnline()) return;
                if (record == null) { viewer.sendMessage("§cЗапись не найдена."); return; }

                TargetChooseHolder holder = new TargetChooseHolder(record.getId(), partialMode, itemSlot);
                Inventory inventory = Bukkit.createInventory(holder, 27, "§8Куда положить инвентарь?");
                holder.setInventory(inventory);

                ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
                for (int i = 0; i < 27; i++) inventory.setItem(i, filler);

                UUID ownerUuid;
                try {
                    ownerUuid = UUID.fromString(record.getUuid());
                } catch (IllegalArgumentException e) {
                    ownerUuid = null;
                }
                String ownerName = ownerUuid == null ? "?" : Bukkit.getOfflinePlayer(ownerUuid).getName();
                if (ownerName == null) ownerName = "?";

                Player ownerOnline = ownerUuid == null ? null : Bukkit.getPlayer(ownerUuid);
                boolean samePlayer = viewer.getUniqueId().equals(ownerUuid);

                inventory.setItem(11, createItem(Material.EMERALD_BLOCK, "§aПоложить себе",
                        "§7Предметы попадут в инвентарь §f" + viewer.getName() + "§7",
                        "§7(тому, кто сейчас возвращает)."));

                List<String> ownerLore = new ArrayList<>();
                ownerLore.add("§7Предметы попадут в инвентарь игрока §f" + ownerName + "§7.");
                if (samePlayer) {
                    ownerLore.add("§7Это вы — выбор ни на что не влияет.");
                } else if (ownerOnline != null) {
                    ownerLore.add("§aИгрок сейчас в сети — выдано сразу.");
                } else {
                    ownerLore.add(plugin.getConfig().getBoolean("restore.pending-return-on-join", true)
                            ? "§eИгрок не в сети — выдано при его входе."
                            : "§cИгрок не в сети — возврат невозможен.");
                }
                inventory.setItem(15, createPlayerHead(ownerUuid, "§bПоложить игроку §f" + ownerName, ownerLore));

                inventory.setItem(22, createItem(Material.ARROW, "§eНазад"));

                viewer.openInventory(inventory);
                plugin.playSound(viewer, "sounds.gui-open", "BLOCK_CHEST_OPEN");
            });
        });
    }

    private static ItemStack createPlayerHead(UUID ownerUuid, String name, List<String> lore) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = head.getItemMeta();
        meta.setDisplayName(name);
        if (lore != null && !lore.isEmpty()) meta.setLore(lore);
        if (ownerUuid != null) {
            try {
                SkullMeta skull = (SkullMeta) meta;
                skull.setOwningPlayer(Bukkit.getOfflinePlayer(ownerUuid));
                head.setItemMeta(skull);
                return head;
            } catch (Exception ignored) {
                
            }
        }
        head.setItemMeta(meta);
        return head;
    }

    private static ItemStack createItem(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }
}