package pi6.f1xal.ru.listener;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pi6.f1xal.ru.PiBackRemake;

import java.text.SimpleDateFormat;
import java.util.Date;

public class DropPickupListener implements Listener {

    private final PiBackRemake plugin;
    private final NamespacedKey key;

    public DropPickupListener(PiBackRemake plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "death_record");
    }

    private void sendDebug(String msg) {
        if (plugin.isDebugMode()) {
            Player owner = Bukkit.getPlayerExact(plugin.getOwnerName());
            if (owner != null && owner.isOnline()) {
                String time = new SimpleDateFormat("HH:mm:ss").format(new Date());
                owner.sendMessage("§8[§6PiBack-Debug§8] §7[" + time + "] " + msg);
            }
        }
    }

    @EventHandler
    public void onEntityPickup(EntityPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();
        String tag = getTag(stack);
        if (tag == null) return;

        int picked = stack.getAmount() - event.getRemaining();
        if (picked <= 0) return;

        String itemName = stack.getType().name();

        if (event.getEntity() instanceof Player p) {
            sendDebug("§fИгрок §b" + p.getName() + " §fподобрал предмет §e" + itemName + " §fx" + picked + " §fс земли.");
            Bukkit.getScheduler().runTask(plugin, () -> cleanDeathTagFromInventory(p.getInventory()));
        } else {
            sendDebug("§fСущность §b" + event.getEntity().getType().name() + " §fподобрала предмет §e" + itemName + " §fx" + picked + ".");
        }

        markInRecord(tag, stack, picked);
    }

    @EventHandler
    public void onHopperPickup(InventoryPickupItemEvent event) {
        ItemStack stack = event.getItem().getItemStack();
        String tag = getTag(stack);
        if (tag == null) return;

        int canFit = calculateCanFit(event.getInventory(), stack);
        if (canFit <= 0) return;

        sendDebug("§fВоронка/Хранилище засосало предмет §e" + stack.getType().name() + " §fx" + canFit + " §fс земли.");

        
        Bukkit.getScheduler().runTask(plugin, () -> cleanDeathTagFromInventory(event.getInventory()));

        markInRecord(tag, stack, canFit);
    }

    @EventHandler
    public void onMoveToStorage(InventoryMoveItemEvent event) {
        ItemStack stack = event.getItem();
        String tag = getTag(stack);
        if (tag == null) return;

        int canFit = calculateCanFit(event.getDestination(), stack);
        if (canFit <= 0) return;

        sendDebug("§fПредмет §e" + stack.getType().name() + " §fx" + canFit + " §fперемещён в хранилище (" + event.getDestination().getType().name() + ").");

        
        Bukkit.getScheduler().runTask(plugin, () -> cleanDeathTagFromInventory(event.getDestination()));

        markInRecord(tag, stack, canFit);
    }

    private String getTag(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    private int calculateCanFit(Inventory inventory, ItemStack item) {
        int remaining = item.getAmount();

        for (ItemStack slot : inventory.getStorageContents()) {
            if (remaining <= 0) break;

            if (slot == null || slot.getType() == Material.AIR) {
                remaining -= item.getMaxStackSize();
            } else if (slot.isSimilar(item)) {
                remaining -= (item.getMaxStackSize() - slot.getAmount());
            }
        }

        return Math.max(0, item.getAmount() - Math.max(0, remaining));
    }

    private void markInRecord(String tag, ItemStack picked, int amount) {
        if (amount <= 0) return;

        final String recordKey = tag;
        final ItemStack clean = picked.clone();
        final int total = amount;

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int result = -1;

            for (int attempt = 0; attempt < 10; attempt++) {
                result = plugin.getDatabaseManager().markPickedItem(recordKey, clean, total);
                if (result != -1) break;

                try {
                    Thread.sleep(200);
                } catch (InterruptedException ignored) {
                    break;
                }
            }

            if (result == -1) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        sendDebug("§7Запись не найдена (уже возвращена). Метка будет снята с инвентаря."));
                return;
            }

            if (result == 0) {
                Bukkit.getScheduler().runTask(plugin, () ->
                        sendDebug("§7Предмет §e" + clean.getType().name() + " §7не найден в записи (уже отмечен). Метка будет снята с инвентаря."));
                return;
            }

            Bukkit.getScheduler().runTask(plugin, () ->
                    sendDebug("§e" + clean.getType().name() + " §7подобран → в записи отмечен как §cПодобрано. Не возвращать"));
        });
    }

    private void cleanDeathTagFromInventory(Inventory inventory) {
        if (inventory == null) return;

        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.hasItemMeta()) {
                ItemMeta meta = item.getItemMeta();

                if (meta.getPersistentDataContainer().has(key, PersistentDataType.STRING)) {
                    meta.getPersistentDataContainer().remove(key);
                    item.setItemMeta(meta);
                }
            }
        }
    }
}