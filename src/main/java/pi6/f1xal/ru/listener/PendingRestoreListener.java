package pi6.f1xal.ru.listener;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import pi6.f1xal.ru.PiBackRemake;
import pi6.f1xal.ru.model.PendingRestore;
import pi6.f1xal.ru.utils.InventorySerializer;
import java.util.List;
import java.util.Map;

                                               
public class PendingRestoreListener implements Listener {
    private final PiBackRemake plugin;

    public PendingRestoreListener(PiBackRemake plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            List<PendingRestore> pending = plugin.getDatabaseManager().takePendingRestores(player.getUniqueId());
            if (pending.isEmpty()) return;
            
            plugin.getDatabaseManager().completePendingStatus(player.getUniqueId());
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                int granted = 0;
                String created = null;
                for (PendingRestore pr : pending) {
                    if (grantItems(player, pr)) {
                        granted++;
                        created = pr.getCreated();
                    }
                }
                if (granted > 0) {
                    player.sendMessage("§a[PiBack] Вам выдан сохранённый инвентарь (" + granted + " шт."
                            + (created != null ? ", возврат от §f" + created + "§a" : "") + ").");
                    plugin.playSound(player, "sounds.return-to-player", "ENTITY_PLAYER_LEVELUP");
                }
            });
        });
    }

    private boolean grantItems(Player player, PendingRestore pr) {
        boolean any = false;

        ItemStack[] inv = InventorySerializer.fromBase64(pr.getInventory());
        for (ItemStack it : inv) {
            if (it == null || it.getType() == Material.AIR) continue;
            any = true;
            Map<Integer, ItemStack> rest = player.getInventory().addItem(it);
            for (ItemStack leftover : rest.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }

        ItemStack[] armor = InventorySerializer.fromBase64(pr.getArmor());
        ItemStack[] currentArmor = player.getInventory().getArmorContents();
        for (int i = 0; i < Math.min(armor.length, 4); i++) {
            ItemStack it = armor[i];
            if (it == null || it.getType() == Material.AIR) continue;
            any = true;
            if (i < currentArmor.length && currentArmor[i] != null && currentArmor[i].getType() != Material.AIR) {
                player.getWorld().dropItemNaturally(player.getLocation(), currentArmor[i]);
            }
            player.getInventory().setItem(i + 36, it);
        }

        ItemStack[] off = InventorySerializer.fromBase64(pr.getOffhand());
        if (off.length > 0 && off[0] != null && off[0].getType() != Material.AIR) {
            any = true;
            ItemStack old = player.getInventory().getItemInOffHand();
            if (old != null && old.getType() != Material.AIR) {
                player.getWorld().dropItemNaturally(player.getLocation(), old);
            }
            player.getInventory().setItemInOffHand(off[0]);
        }

        if (pr.getLevel() > player.getLevel()) {
            player.setLevel(pr.getLevel());
            player.setExp(pr.getExp());
        }
        return any;
    }
}