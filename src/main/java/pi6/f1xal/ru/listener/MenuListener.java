package pi6.f1xal.ru.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import pi6.f1xal.ru.PiBackRemake;
import pi6.f1xal.ru.menu.InventoryRestoreMenu;
import pi6.f1xal.ru.menu.MainMenuHolder;
import pi6.f1xal.ru.menu.TargetChooseHolder;
import pi6.f1xal.ru.menu.ViewInventoryHolder;
import pi6.f1xal.ru.model.DeathRecord;
import pi6.f1xal.ru.utils.InventorySerializer;

import java.util.Map;
import java.util.UUID;

public class MenuListener implements Listener {

    private final PiBackRemake plugin;

    public MenuListener(PiBackRemake plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(event.getWhoClicked() instanceof Player player)) return;

        if (holder instanceof MainMenuHolder main) {
            event.setCancelled(true);
            int slot = event.getSlot();

            if (slot == 48) {
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                InventoryRestoreMenu.openMainMenu(player, main.getTargetUUID(), main.getPage() - 1);
            } else if (slot == 49) {
                player.closeInventory();
            } else if (slot == 50) {
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                InventoryRestoreMenu.openMainMenu(player, main.getTargetUUID(), main.getPage() + 1);
            } else {
                ItemStack item = event.getCurrentItem();
                if (item != null && item.hasItemMeta()) {
                    String id = item.getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin, "record_id"), PersistentDataType.STRING);
                    if (id != null) {
                        try {
                            plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                            InventoryRestoreMenu.openInventoryView(player, Integer.parseInt(id));
                        } catch (NumberFormatException ignored) {
                            player.sendMessage("§cПовреждённые данные записи.");
                        }
                    }
                }
            }
            return;
        }

        if (holder instanceof TargetChooseHolder tch) {
            event.setCancelled(true);
            int slot = event.getSlot();

            if (slot == 11) {
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                chooseTargetAndRun(player, tch, true);
            } else if (slot == 15) {
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                chooseTargetAndRun(player, tch, false);
            } else if (slot == 22) {
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                InventoryRestoreMenu.openInventoryView(player, tch.getRecordId(), tch.isPartialMode());
            }
            return;
        }

        if (holder instanceof ViewInventoryHolder view) {
            event.setCancelled(true);
            int slot = event.getSlot();
            boolean chooseTarget = plugin.getConfig().getBoolean("restore.allow-choose-target", true);

            if (view.isPartialMode()) {
                if (slot <= 40) {
                    if (!hasPermission(player, "piback.restore.partial", "restore.allow-partial-restore")) return;

                    if (chooseTarget) {
                        plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                        InventoryRestoreMenu.openTargetChooseMenu(player, view.getRecordId(), true, slot);
                    } else {
                        handlePartialRestoreTo(player, view.getRecordId(), slot, player, false);
                    }
                } else if (slot == 46) {
                    plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                    InventoryRestoreMenu.openInventoryView(player, view.getRecordId(), false);
                } else if (slot == 48) {
                    teleportToDeath(player, view.getRecordId());
                } else if (slot == 49) {
                    plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                    InventoryRestoreMenu.openMainMenu(player, 0);
                }
                return;
            }

            if (slot == 45) {
                if (!hasPermission(player, "piback.restore", null)) return;

                if (chooseTarget) {
                    plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                    InventoryRestoreMenu.openTargetChooseMenu(player, view.getRecordId(), false, -1);
                } else {
                    handleFullRestoreTo(player, view.getRecordId(), player, false);
                }
            } else if (slot == 46) {
                if (!hasPermission(player, "piback.restore.partial", "restore.allow-partial-restore")) return;

                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                player.sendMessage("§eРежим частичного восстановления активирован!");
                player.sendMessage("§7Кликните на предмет, чтобы вернуть только его.");
                InventoryRestoreMenu.openInventoryView(player, view.getRecordId(), true);
            } else if (slot == 48) {
                teleportToDeath(player, view.getRecordId());
            } else if (slot == 49) {
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
                InventoryRestoreMenu.openMainMenu(player, 0);
            } else if (slot == 53) {
                if (!hasPermission(player, "piback.clear", "restore.allow-clear-record")) return;

                final int recordId = view.getRecordId();
                player.closeInventory();
                player.sendMessage("§cЗапись удалена.");

                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> plugin.getDatabaseManager().deleteDeath(recordId));
            }
        }
    }

                                                                                   
    private void chooseTargetAndRun(Player actor, TargetChooseHolder tch, boolean toSelf) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord rec = plugin.getDatabaseManager().getDeath(tch.getRecordId());
            if (rec == null) {
                scheduleMsg(actor, "§cЗапись не найдена.");
                return;
            }

            UUID ownerUuid;
            try {
                ownerUuid = UUID.fromString(rec.getUuid());
            } catch (IllegalArgumentException e) {
                ownerUuid = null;
            }

            Player target = toSelf
                    ? Bukkit.getPlayer(actor.getUniqueId())
                    : (ownerUuid == null ? null : Bukkit.getPlayer(ownerUuid));

            boolean offlineOwner = !toSelf && target == null;

            if (offlineOwner && !plugin.getConfig().getBoolean("restore.pending-return-on-join", true)) {
                scheduleMsg(actor, "§cИгрок не в сети, а отложенный возврат отключён (restore.pending-return-on-join: false).");
                return;
            }

            if (tch.isPartialMode()) {
                handlePartialRestoreTo(actor, tch.getRecordId(), tch.getItemSlot(), target, offlineOwner);
            } else {
                handleFullRestoreTo(actor, tch.getRecordId(), target, offlineOwner);
            }
        });
    }

                                                                                                         
    private void handleFullRestoreTo(Player actor, int recordId, Player target, boolean offlineOwner) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord rec = plugin.getDatabaseManager().getDeath(recordId);
            if (rec == null) {
                scheduleMsg(actor, "§cЗапись не найдена.");
                return;
            }

            boolean requireEmpty = plugin.getConfig().getBoolean("restore.require-empty-inventory", true);

            if (!offlineOwner && requireEmpty) {
                final Player t = target;
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (!t.isOnline()) {
                        scheduleMsg(actor, "§cЦелевой игрок не в сети.");
                        return;
                    }

                    if (!isInventoryEmpty(t)) {
                        if (actor.isOnline()) {
                            actor.sendMessage("§cИнвентарь игрока §f" + t.getName() + " §cне пуст — очистите его (хранилище, броню, левую руку) и повторите.");
                        }
                        return;
                    }

                    stripThenApply(actor, recordId, t, false, true);
                });
            } else {
                stripThenApply(actor, recordId, target, offlineOwner, requireEmpty);
            }
        });
    }

                                                                                                   
    private void stripThenApply(Player actor, int recordId, Player target, boolean offlineOwner, boolean requireEmpty) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord fresh = plugin.getDatabaseManager().getDeath(recordId);
            if (fresh == null) {
                scheduleMsg(actor, "§cЗапись не найдена.");
                return;
            }

            final DeathRecord finalRec = fresh;
            final Player ftarget = target;

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (offlineOwner) {
                    queueFullPending(actor, finalRec);
                } else if (ftarget != null && ftarget.isOnline()) {
                    applyFullRestore(ftarget, finalRec, requireEmpty);

                    if (actor != ftarget && actor.isOnline()) {
                        actor.sendMessage("§aИнвентарь возвращён игроку §f" + ftarget.getName() + "§a.");
                        plugin.playSound(actor, "sounds.return-to-admin", "ENTITY_EXPERIENCE_ORB_PICKUP");
                        actor.closeInventory();
                    }
                } else {
                    scheduleMsg(actor, "§cЦелевой игрок не в сети, возврат отменён.");
                }
            });
        });
    }

                                                             
    private void queueFullPending(Player actor, DeathRecord rec) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            UUID ownerUuid;
            try {
                ownerUuid = UUID.fromString(rec.getUuid());
            } catch (IllegalArgumentException e) {
                ownerUuid = null;
            }

            if (ownerUuid == null) {
                scheduleMsg(actor, "§cНе удаётся определить владельца записи.");
                return;
            }

            plugin.getDatabaseManager().queuePendingRestore(
                    ownerUuid, rec.getInventory(), rec.getArmor(), rec.getOffhand(), rec.getLevel(), rec.getExp());
            plugin.getDatabaseManager().deleteDeath(rec.getId());
        });

        if (actor.isOnline()) {
            actor.sendMessage("§eИгрок не в сети — инвентарь будет выдан при его входе на сервер.");
        }
        actor.closeInventory();
    }

    private void applyFullRestore(Player player, DeathRecord rec, boolean requireEmpty) {
        if (!requireEmpty) {
            dropInventory(player);
        }

        ItemStack[] inv = InventorySerializer.fromBase64(rec.getInventory());
        ItemStack[] armor = InventorySerializer.fromBase64(rec.getArmor());
        ItemStack[] offhand = InventorySerializer.fromBase64(rec.getOffhand());

        ItemStack[] nInv = new ItemStack[36];
        boolean any = false;

        for (int i = 0; i < Math.min(inv.length, 36); i++) {
            ItemStack it = cleanPickedMeta(inv[i]);
            if (it == null || it.getType() == Material.AIR) continue;
            nInv[i] = it;
            any = true;
        }

        ItemStack[] nArmor = new ItemStack[4];
        for (int i = 0; i < Math.min(armor.length, 4); i++) {
            ItemStack it = cleanPickedMeta(armor[i]);
            if (it == null || it.getType() == Material.AIR) continue;
            nArmor[i] = it;
            any = true;
        }

        ItemStack nOffhand = null;
        if (offhand.length > 0) {
            ItemStack it = cleanPickedMeta(offhand[0]);
            if (it != null && it.getType() != Material.AIR) {
                nOffhand = it;
                any = true;
            }
        }

        if (!any) {
            player.sendMessage("§cВ этой записи не осталось предметов для возврата.");
            return;
        }

        player.getInventory().setStorageContents(nInv);
        player.getInventory().setArmorContents(nArmor);
        player.getInventory().setItemInOffHand(nOffhand == null ? new ItemStack(Material.AIR) : nOffhand);

        player.setLevel(rec.getLevel());
        player.setExp(rec.getExp());

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> plugin.getDatabaseManager().deleteDeath(rec.getId()));

        player.sendMessage("§aИнвентарь успешно возвращён!");
        plugin.playSound(player, "sounds.return-to-player", "ENTITY_PLAYER_LEVELUP");
        plugin.playSound(player, "sounds.return-to-admin", "ENTITY_EXPERIENCE_ORB_PICKUP");
        player.closeInventory();
    }

                                                                                                       
    private void handlePartialRestoreTo(Player actor, int recordId, int slot, Player target, boolean offlineOwner) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord rec = plugin.getDatabaseManager().getDeath(recordId);

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!actor.isOnline()) return;

                if (rec == null) {
                    actor.sendMessage("§cЗапись не найдена.");
                    return;
                }

                ItemStack[] inv = InventorySerializer.fromBase64(rec.getInventory());
                ItemStack[] armor = InventorySerializer.fromBase64(rec.getArmor());
                ItemStack[] offhand = InventorySerializer.fromBase64(rec.getOffhand());

                ItemStack toReturn;
                if (slot < 36 && slot < inv.length) toReturn = inv[slot];
                else if (slot >= 36 && slot <= 39 && slot - 36 < armor.length) toReturn = armor[slot - 36];
                else if (slot == 40 && offhand.length > 0) toReturn = offhand[0];
                else return;

                toReturn = cleanPickedMeta(toReturn);
                if (toReturn == null || toReturn.getType() == Material.AIR) return;

                final ItemStack finalItem = toReturn;

                
                ItemStack[] pendingInv = new ItemStack[36];
                ItemStack[] pendingArmor = new ItemStack[4];
                ItemStack[] pendingOffhand = new ItemStack[1];

                if (slot < 36) {
                    pendingInv[slot] = finalItem;
                } else if (slot >= 36 && slot <= 39) {
                    pendingArmor[slot - 36] = finalItem;
                } else if (slot == 40) {
                    pendingOffhand[0] = finalItem;
                }

                final String pdInv = InventorySerializer.serializeContents(pendingInv);
                final String pdArmor = InventorySerializer.serializeContents(pendingArmor);
                final String pdOffhand = InventorySerializer.serializeContents(pendingOffhand);

                
                if (slot < 36 && slot < inv.length) inv[slot] = null;
                else if (slot >= 36 && slot <= 39 && slot - 36 < armor.length) armor[slot - 36] = null;
                else if (slot == 40 && offhand.length > 0) offhand[0] = null;

                final String saveInv = InventorySerializer.serializeContents(inv);
                final String saveArmor = InventorySerializer.serializeContents(armor);
                final String saveOffhand = InventorySerializer.serializeContents(offhand);

                if (offlineOwner) {
                    final UUID ownerUuid;
                    try {
                        ownerUuid = UUID.fromString(rec.getUuid());
                    } catch (IllegalArgumentException ex) {
                        actor.sendMessage("§cНе удаётся определить владельца записи.");
                        return;
                    }

                    final int level = rec.getLevel();
                    final float exp = rec.getExp();

                    Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                        plugin.getDatabaseManager().updateInventory(rec.getId(), saveInv, saveArmor, saveOffhand);
                        plugin.getDatabaseManager().setRecordStatus(rec.getId(), "pending");
                        plugin.getDatabaseManager().queuePendingRestore(ownerUuid, pdInv, pdArmor, pdOffhand, level, exp);

                        Bukkit.getScheduler().runTask(plugin, () -> {
                            if (!actor.isOnline()) return;
                            actor.sendMessage("§eПредмет §f" + finalItem.getType().name() + " §eбудет выдан игроку при его входе.");
                            InventoryRestoreMenu.openInventoryView(actor, rec.getId(), true);
                        });
                    });
                    return;
                }

                Player recipient = target != null ? target : actor;
                if (!recipient.isOnline()) {
                    if (actor.isOnline()) actor.sendMessage("§cЦелевой игрок не в сети.");
                    return;
                }

                Map<Integer, ItemStack> rest = recipient.getInventory().addItem(finalItem.clone());
                for (ItemStack leftover : rest.values()) {
                    recipient.getWorld().dropItemNaturally(recipient.getLocation(), leftover);
                }

                if (recipient != actor) {
                    recipient.sendMessage("§aPiBack: вам возвращён предмет: §f" + finalItem.getType().name());
                    plugin.playSound(recipient, "sounds.return-to-player", "ENTITY_PLAYER_LEVELUP");
                } else {
                    actor.sendMessage("§aПредмет возвращён: §f" + finalItem.getType().name());
                    plugin.playSound(actor, "sounds.return-to-player", "ENTITY_PLAYER_LEVELUP");
                }

                Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                    plugin.getDatabaseManager().updateInventory(rec.getId(), saveInv, saveArmor, saveOffhand);
                    plugin.getDatabaseManager().setRecordStatus(rec.getId(), "partial");

                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (!actor.isOnline()) return;

                        if (recipient != actor) {
                            actor.sendMessage("§aПредмет §f" + finalItem.getType().name() + " §aвозвращён игроку §f" + recipient.getName() + "§a.");
                            plugin.playSound(actor, "sounds.return-to-admin", "ENTITY_EXPERIENCE_ORB_PICKUP");
                        }

                        InventoryRestoreMenu.openInventoryView(actor, rec.getId(), true);
                    });
                });
            });
        });
    }

                                                                                      
    private ItemStack cleanPickedMeta(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return item;

        ItemMeta meta = item.getItemMeta();
        NamespacedKey pik = new NamespacedKey(plugin, "picked_item");

        if (!meta.getPersistentDataContainer().has(pik, PersistentDataType.STRING)) return item;

        meta.getPersistentDataContainer().remove(pik);

        if ("§x§f§f§0§0§0§0Подобрано. Не возвращать".equals(meta.getDisplayName())) {
            meta.setDisplayName(null);
            meta.setLore(null);
        }

        item.setItemMeta(meta);
        return item;
    }

    private boolean hasPermission(Player player, String permission, String configPath) {
        if (!player.hasPermission(permission)) {
            player.sendMessage("§cУ вас нет прав на это действие.");
            return false;
        }

        if (configPath != null && !plugin.getConfig().getBoolean(configPath, true)) {
            player.sendMessage("§cЭто действие отключено в конфигурации.");
            return false;
        }

        return true;
    }

    private void teleportToDeath(Player player, int recordId) {
        if (!hasPermission(player, "piback.teleport", "restore.allow-teleport")) return;

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            DeathRecord rec = plugin.getDatabaseManager().getDeath(recordId);

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;

                if (rec == null) {
                    player.sendMessage("§cЗапись не найдена.");
                    return;
                }

                World world = Bukkit.getWorld(rec.getWorld());
                if (world == null) {
                    player.sendMessage("§cМир §f" + rec.getWorld() + " §cне найден.");
                    return;
                }

                Location loc = new Location(world, rec.getX() + 0.5, rec.getY(), rec.getZ() + 0.5);
                player.teleport(loc);
                player.sendMessage("§eВы телепортированы к месту смерти.");
                plugin.playSound(player, "sounds.gui-click", "UI_BUTTON_CLICK");
            });
        });
    }

                                                                                          
    private void dropInventory(Player player) {
        for (ItemStack it : player.getInventory().getStorageContents()) {
            if (it != null && it.getType() != Material.AIR) {
                player.getWorld().dropItemNaturally(player.getLocation(), it);
            }
        }

        for (ItemStack it : player.getInventory().getArmorContents()) {
            if (it != null && it.getType() != Material.AIR) {
                player.getWorld().dropItemNaturally(player.getLocation(), it);
            }
        }

        ItemStack off = player.getInventory().getItemInOffHand();
        if (off != null && off.getType() != Material.AIR) {
            player.getWorld().dropItemNaturally(player.getLocation(), off);
        }
    }

    private boolean isInventoryEmpty(Player player) {
        for (ItemStack it : player.getInventory().getStorageContents()) {
            if (it != null && it.getType() != Material.AIR) return false;
        }

        for (ItemStack it : player.getInventory().getArmorContents()) {
            if (it != null && it.getType() != Material.AIR) return false;
        }

        ItemStack off = player.getInventory().getItemInOffHand();
        return off == null || off.getType() == Material.AIR;
    }

    private void scheduleMsg(Player player, String message) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) player.sendMessage(message);
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof MainMenuHolder || holder instanceof ViewInventoryHolder
                || holder instanceof TargetChooseHolder) {
            event.setCancelled(true);
        }
    }
}