package pi6.f1xal.ru.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pi6.f1xal.ru.PiBackRemake;
import pi6.f1xal.ru.utils.InventorySerializer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class PlayerDeathListener implements Listener {
    private final PiBackRemake plugin;
    private static final Map<String, String> CAUSES = new HashMap<>();
    private static final Map<String, String> MOB_NAMES = new HashMap<>();

    static {
        CAUSES.put("CONTACT", "Контакт с блоком");
        CAUSES.put("SUFFOCATION", "Задохнулся в блоке");
        CAUSES.put("FALL", "Упал с высоты");
        CAUSES.put("FIRE", "Сгорел в огне");
        CAUSES.put("FIRE_TICK", "Сгорел");
        CAUSES.put("MELTING", "Растаял");
        CAUSES.put("LAVA", "Утонул в лаве");
        CAUSES.put("DROWNING", "Утонул");
        CAUSES.put("BLOCK_EXPLOSION", "Взорвался на блоке");
        CAUSES.put("ENTITY_EXPLOSION", "Взорвался");
        CAUSES.put("VOID", "Упал в пустоту");
        CAUSES.put("LIGHTNING", "Ударен молнией");
        CAUSES.put("SUICIDE", "Самоубийство");
        CAUSES.put("STARVATION", "Умер от голода");
        CAUSES.put("POISON", "Отравлен");
        CAUSES.put("MAGIC", "Убит магией");
        CAUSES.put("WITHER", "Иссушен");
        CAUSES.put("FALLING_BLOCK", "Раздавлен блоком");
        CAUSES.put("THORNS", "Убит шипами");
        CAUSES.put("DRAGON_BREATH", "Дыхание Дракона");
        CAUSES.put("CUSTOM", "Неизвестный урон");
        CAUSES.put("FLY_INTO_WALL", "Врезался в стену");
        CAUSES.put("HOT_FLOOR", "Горячий блок");
        CAUSES.put("CRAMMING", "Задавлен толпой");
        CAUSES.put("DRYOUT", "Высох");
        CAUSES.put("FREEZE", "Замёрз");
        CAUSES.put("SONIC_BOOM", "Звуковой удар");

        MOB_NAMES.put("ZOMBIE", "Зомби");
        MOB_NAMES.put("SKELETON", "Скелет");
        MOB_NAMES.put("CREEPER", "Крипер");
        MOB_NAMES.put("SPIDER", "Паук");
        MOB_NAMES.put("ENDERMAN", "Эндермен");
        MOB_NAMES.put("WITCH", "Ведьма");
        MOB_NAMES.put("PILLAGER", "Разбойник");
        MOB_NAMES.put("VINDICATOR", "Поборник");
        MOB_NAMES.put("EVOKER", "Заклинатель");
        MOB_NAMES.put("RAVAGER", "Разоритель");
        MOB_NAMES.put("BLAZE", "Ифрит");
        MOB_NAMES.put("GHAST", "Гаст");
        MOB_NAMES.put("WITHER_SKELETON", "Визер-скелет");
        MOB_NAMES.put("MAGMA_CUBE", "Магмовый куб");
        MOB_NAMES.put("SLIME", "Слизень");
        MOB_NAMES.put("PHANTOM", "Фантом");
        MOB_NAMES.put("DROWNED", "Утопленник");
        MOB_NAMES.put("HUSK", "Кадавр");
        MOB_NAMES.put("STRAY", "Зимогор");
        MOB_NAMES.put("CAVE_SPIDER", "Пещерный паук");
        MOB_NAMES.put("SHULKER", "Шалкер");
        MOB_NAMES.put("GUARDIAN", "Страж");
        MOB_NAMES.put("ELDER_GUARDIAN", "Древний страж");
        MOB_NAMES.put("PIGLIN", "Пиглин");
        MOB_NAMES.put("HOGLIN", "Хоглин");
        MOB_NAMES.put("ZOGLIN", "Зоглин");
        MOB_NAMES.put("PIGLIN_BRUTE", "Пиглин-громила");
        MOB_NAMES.put("WARDEN", "Варден");
        MOB_NAMES.put("WOLF", "Волк");
        MOB_NAMES.put("IRON_GOLEM", "Железный голем");
        MOB_NAMES.put("BEE", "Пчела");
        MOB_NAMES.put("POLAR_BEAR", "Белый медведь");
        MOB_NAMES.put("GOAT", "Козёл");
        MOB_NAMES.put("VEX", "Векс");
        MOB_NAMES.put("ZOMBIE_VILLAGER", "Зомби-житель");
        MOB_NAMES.put("ENDER_DRAGON", "Дракон Края");
        MOB_NAMES.put("WITHER", "Иссушитель");
    }

    public PlayerDeathListener(PiBackRemake plugin) {
        this.plugin = plugin;
    }

    private void sendDebug(String msg) {
        if (plugin.isDebugMode()) {
            Player owner = Bukkit.getPlayerExact(plugin.getOwnerName());
            if (owner != null && owner.isOnline()) {
                owner.sendMessage("§8[§6PiBack-Debug§8] §7" + msg);
            }
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        event.setDroppedExp(0);

        String inv = InventorySerializer.serializeContents(player.getInventory().getStorageContents());
        String armor = InventorySerializer.serializeContents(player.getInventory().getArmorContents());
        String offhand = InventorySerializer.serializeContents(new ItemStack[]{player.getInventory().getItemInOffHand()});
        float exp = player.getExp();
        int level = player.getLevel();

        EntityDamageEvent lastDamage = player.getLastDamageCause();
        String deathCause;
        if (lastDamage != null) {
            deathCause = getDetailedDeathCause(lastDamage);
        } else {
            deathCause = "Неизвестно";
        }

        String date = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        String time = new SimpleDateFormat("HH:mm:ss").format(new Date());

        String recordKey = java.util.UUID.randomUUID().toString();
        NamespacedKey key = new NamespacedKey(plugin, "death_record");
        for (ItemStack drop : event.getDrops()) {
            ItemMeta meta = drop.getItemMeta();
            meta.getPersistentDataContainer().set(key, PersistentDataType.STRING, recordKey);
            drop.setItemMeta(meta);
        }

        final Location loc = player.getLocation();
        sendDebug("§e[" + time + "] §fИгрок §b" + player.getName() + " §fумер. Причина: §c" + deathCause + "§f.");

        notifyDeath(player, deathCause, loc);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            boolean ok = plugin.getDatabaseManager().saveDeathRecord(
                    recordKey,
                    player.getUniqueId().toString(),
                    date, time, deathCause,
                    inv, armor, offhand,
                    level, exp,
                    loc.getWorld() == null ? "?" : loc.getWorld().getName(),
                    loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
            Bukkit.getScheduler().runTask(plugin, () -> {
                if (ok) {
                    sendDebug("§a[" + time + "] §fВещи игрока §b" + player.getName() + " §fсохранены в SQLite.");
                } else {
                    sendDebug("§c[" + time + "] Ошибка сохранения записи.");
                }
            });
        });
    }

                                                                                         
    private void notifyDeath(Player player, String deathCause, Location loc) {
        String world = loc.getWorld() == null ? "?" : loc.getWorld().getName();

        if (plugin.getConfig().getBoolean("notifications.death-to-player.enabled", true)) {
            String msg = plugin.getConfig().getString("notifications.death-to-player.message",
                    "&cВы умерли! Если потеряли предметы — напишите администратору.");
            player.sendMessage(plugin.color(msg));
        }

        if (plugin.getConfig().getBoolean("notifications.death-to-admin.enabled", true)) {
            String msg = plugin.getConfig().getString("notifications.death-to-admin.message",
                    "&eУмер игрок &c%player% &e(%cause%) &7[%world% %x% %y% %z%]");
            msg = msg.replace("%player%", player.getName())
                    .replace("%cause%", deathCause)
                    .replace("%world%", world)
                    .replace("%x%", String.valueOf(loc.getBlockX()))
                    .replace("%y%", String.valueOf(loc.getBlockY()))
                    .replace("%z%", String.valueOf(loc.getBlockZ()));
            String finalMsg = msg;
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.hasPermission("piback.notify") || online.hasPermission("piback.admin")) {
                    online.sendMessage(plugin.color(finalMsg));
                }
            }
        }
    }

    private String getDetailedDeathCause(EntityDamageEvent event) {
        if (event instanceof EntityDamageByEntityEvent e) {
            Entity damager = e.getDamager();
            if (damager instanceof Player) return "Убит игроком §c" + damager.getName();
            if (damager instanceof Projectile pr) {
                if (pr.getShooter() instanceof Player) return "Застрелен игроком §c" + ((Player) pr.getShooter()).getName();
                if (pr.getShooter() instanceof LivingEntity le) return "Застрелен мобом §c" + MOB_NAMES.getOrDefault(le.getType().name(), le.getType().name());
                return "Застрелен";
            }
            if (damager instanceof LivingEntity le) return "Убит мобом §c" + MOB_NAMES.getOrDefault(le.getType().name(), le.getType().name());
            if (damager instanceof TNTPrimed) return "Взорвался на динамите";
            if (damager instanceof Fireball) return "Убит огненным шаром";
        }
        return CAUSES.getOrDefault(event.getCause().name(), "Неизвестная причина");
    }
}