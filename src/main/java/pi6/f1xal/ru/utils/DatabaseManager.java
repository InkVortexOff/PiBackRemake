package pi6.f1xal.ru.utils;

import pi6.f1xal.ru.PiBackRemake;
import pi6.f1xal.ru.model.DeathRecord;
import pi6.f1xal.ru.model.PendingRestore;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.sql.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DatabaseManager {

    private final PiBackRemake plugin;
    private final File dbFile;
    private Connection connection;

    public DatabaseManager(PiBackRemake plugin) {
        this.plugin = plugin;
        String mode = plugin.getConfig().getString("storage.mode", "sqlite");
        this.dbFile = "memory".equalsIgnoreCase(mode)
                ? null
                : new File(plugin.getDataFolder(), plugin.getConfig().getString("storage.file", "deaths.db"));
        open();
        createTable();
        createPendingTable();
        migrate();
    }

    public boolean isEncryptionActive() {
        return false;
    }

    private String pass(String plain) {
        return plain;
    }

                                                              
                                      
                                                                 

    public synchronized boolean open() {
        if (isOpen()) return true;
        try {
            if (dbFile != null) {
                if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
                    plugin.getLogger().warning("Не удалось создать папку плагина: " + plugin.getDataFolder());
                }
                connection = DriverManager.getConnection("jdbc:sqlite:" + dbFile.getAbsolutePath());
            } else {
                connection = DriverManager.getConnection("jdbc:sqlite::memory:");
            }
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA journal_mode=WAL");
                stmt.execute("PRAGMA busy_timeout=3000");
                stmt.execute("PRAGMA synchronous=NORMAL");
            }
            plugin.getLogger().info("SQLite подключён: " + (dbFile == null ? "memory" : dbFile.getAbsolutePath()));
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Не удалось подключиться к SQLite: " + e.getMessage());
            return false;
        }
    }

    public synchronized boolean isOpen() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public synchronized void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException e) {
            plugin.getLogger().warning("Ошибка при закрытии SQLite: " + e.getMessage());
        }
    }

    public synchronized boolean ensureOpen() {
        if (isOpen()) return true;
        plugin.getLogger().severe("База данных закрыта (database is locked) — операция пропущена. Выполните: /piback database open");
        return false;
    }

    private void createTable() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS deaths (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "record_key TEXT UNIQUE," +
                    "uuid TEXT," +
                    "date TEXT," +
                    "time TEXT," +
                    "cause TEXT," +
                    "inventory TEXT," +
                    "armor TEXT," +
                    "offhand TEXT," +
                    "level INTEGER," +
                    "exp REAL," +
                    "world TEXT," +
                    "x INTEGER," +
                    "y INTEGER," +
                    "z INTEGER)");
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка создания таблицы: " + e.getMessage());
        }
    }

                                                                                        
    private void createPendingTable() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS pending_restores (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "uuid TEXT," +
                    "inventory TEXT," +
                    "armor TEXT," +
                    "offhand TEXT," +
                    "level INTEGER," +
                    "exp REAL," +
                    "created TEXT)");
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка создания таблицы pending_restores: " + e.getMessage());
        }
    }

    private void migrate() {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(deaths)")) {
            List<String> cols = new ArrayList<>();
            while (rs.next()) cols.add(rs.getString("name"));
            addColumnIfMissing(cols, "record_key", "TEXT");
            addColumnIfMissing(cols, "world", "TEXT");
            addColumnIfMissing(cols, "x", "INTEGER");
            addColumnIfMissing(cols, "y", "INTEGER");
            addColumnIfMissing(cols, "z", "INTEGER");
            addColumnIfMissing(cols, "status", "TEXT DEFAULT 'new'");
        } catch (SQLException e) {
            plugin.getLogger().severe("Не удалось прочитать структуру таблицы: " + e.getMessage());
        }
    }

    private void addColumnIfMissing(List<String> cols, String name, String type) {
        if (cols.contains(name)) return;
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("ALTER TABLE deaths ADD COLUMN " + name + " " + type);
            plugin.getLogger().info("БД обновлена: добавлена колонка " + name);
        } catch (SQLException e) {
            plugin.getLogger().warning("Не удалось добавить колонку " + name + ": " + e.getMessage());
        }
    }

                                                              
                                    
                                                                 

    private DeathRecord read(ResultSet rs) throws SQLException {
        return new DeathRecord(
                rs.getInt("id"),
                rs.getString("record_key"),
                rs.getString("uuid"),
                rs.getString("date"),
                rs.getString("time"),
                rs.getString("cause"),
                rs.getString("status"),
                pass(rs.getString("inventory")),
                pass(rs.getString("armor")),
                pass(rs.getString("offhand")),
                rs.getInt("level"),
                rs.getFloat("exp"),
                rs.getString("world"),
                rs.getInt("x"),
                rs.getInt("y"),
                rs.getInt("z"));
    }

    public synchronized boolean saveDeathRecord(String recordKey, String uuid, String date, String time, String cause, String inventory, String armor, String offhand, int level, float exp, String world, int x, int y, int z) {
        if (!ensureOpen()) return false;
        try (PreparedStatement p = connection.prepareStatement("INSERT INTO deaths(record_key,uuid,date,time,cause,inventory,armor,offhand,level,exp,world,x,y,z) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            p.setString(1, recordKey); p.setString(2, uuid); p.setString(3, date); p.setString(4, time);
            p.setString(5, cause); p.setString(6, pass(inventory)); p.setString(7, pass(armor)); p.setString(8, pass(offhand));
            p.setInt(9, level); p.setFloat(10, exp);
            p.setString(11, world); p.setInt(12, x); p.setInt(13, y); p.setInt(14, z);
            p.executeUpdate();

            try (PreparedStatement del = connection.prepareStatement(
                    "DELETE FROM deaths WHERE uuid = ? AND id NOT IN (SELECT id FROM deaths WHERE uuid = ? ORDER BY id DESC LIMIT ?)")) {
                del.setString(1, uuid); del.setString(2, uuid); del.setInt(3, getMaxRecordsPerPlayer());
                del.executeUpdate();
            }
            return true;
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка сохранения записи: " + e.getMessage());
            return false;
        }
    }

    public synchronized List<DeathRecord> getDeaths(UUID uuid, int limit, int offset) {
        List<DeathRecord> list = new ArrayList<>();
        if (!ensureOpen()) return list;
        try (PreparedStatement p = connection.prepareStatement("SELECT * FROM deaths WHERE uuid = ? ORDER BY id DESC LIMIT ? OFFSET ?")) {
            p.setString(1, uuid.toString());
            p.setInt(2, limit);
            p.setInt(3, offset);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) list.add(read(rs));
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка чтения записей: " + e.getMessage());
        }
        return list;
    }

    public synchronized int getDeathsCount(UUID uuid) {
        if (!ensureOpen()) return 0;
        try (PreparedStatement p = connection.prepareStatement("SELECT COUNT(*) FROM deaths WHERE uuid = ?")) {
            p.setString(1, uuid.toString());
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка подсчёта записей: " + e.getMessage());
        }
        return 0;
    }

    public synchronized DeathRecord getDeath(int id) {
        if (!ensureOpen()) return null;
        try (PreparedStatement p = connection.prepareStatement("SELECT * FROM deaths WHERE id = ?")) {
            p.setInt(1, id);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return read(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка чтения записи: " + e.getMessage());
        }
        return null;
    }

    public synchronized DeathRecord getDeathByKey(String recordKey) {
        if (!ensureOpen()) return null;
        try (PreparedStatement p = connection.prepareStatement("SELECT * FROM deaths WHERE record_key = ?")) {
            p.setString(1, recordKey);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return read(rs);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка чтения записи по ключу: " + e.getMessage());
        }
        return null;
    }

    public synchronized void updateInventory(int id, String inventory, String armor, String offhand) {
        if (!ensureOpen()) return;
        try (PreparedStatement p = connection.prepareStatement("UPDATE deaths SET inventory = ?, armor = ?, offhand = ? WHERE id = ?")) {
            p.setString(1, pass(inventory)); p.setString(2, pass(armor)); p.setString(3, pass(offhand)); p.setInt(4, id);
            p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка обновления записи: " + e.getMessage());
        }
    }

                                              
    public synchronized void setRecordStatus(int id, String status) {
        if (!ensureOpen()) return;
        try (PreparedStatement p = connection.prepareStatement("UPDATE deaths SET status = ? WHERE id = ?")) {
            p.setString(1, status);
            p.setInt(2, id);
            p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка обновления статуса записи: " + e.getMessage());
        }
    }

                                                                                                     
    public synchronized void completePendingStatus(UUID uuid) {
        if (!ensureOpen()) return;
        try (PreparedStatement p = connection.prepareStatement("UPDATE deaths SET status = 'partial' WHERE uuid = ? AND status = 'pending'")) {
            p.setString(1, uuid.toString());
            p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка обновления статуса отложенных записей: " + e.getMessage());
        }
    }

    public synchronized int markPickedItem(String recordKey, ItemStack picked, int amount) {
        if (!ensureOpen()) return -1;
        if (amount <= 0) return 0;
        DeathRecord record = getDeathByKey(recordKey);
        if (record == null) return -1;

        ItemStack clean = picked.clone();
        if (clean.hasItemMeta()) {
            ItemMeta m = clean.getItemMeta();
            m.getPersistentDataContainer().remove(new NamespacedKey(plugin, "death_record"));
            clean.setItemMeta(m);
        }

        ItemStack[] inv = InventorySerializer.fromBase64(record.getInventory());
        ItemStack[] armor = InventorySerializer.fromBase64(record.getArmor());
        ItemStack[] offhand = InventorySerializer.fromBase64(record.getOffhand());

        int left = amount;
        left = markFrom(inv, clean, left);
        left = markFrom(armor, clean, left);
        left = markFrom(offhand, clean, left);
        if (left > 0) return 0;

        updateInventory(record.getId(),
                InventorySerializer.serializeContents(inv),
                InventorySerializer.serializeContents(armor),
                InventorySerializer.serializeContents(offhand));
        return 1;
    }

    private boolean itemsMatch(ItemStack slot, ItemStack picked) {
        if (slot == null || picked == null) return false;
        if (slot.getType() != picked.getType()) return false;
        if (slot.isSimilar(picked)) return true;
        ItemMeta m1 = slot.getItemMeta();
        ItemMeta m2 = picked.getItemMeta();
        String n1 = m1 == null ? null : m1.getDisplayName();
        String n2 = m2 == null ? null : m2.getDisplayName();
        return n1 == null ? n2 == null : n1.equals(n2);
    }

    private int markFrom(ItemStack[] arr, ItemStack picked, int amount) {
        if (amount <= 0) return 0;
        for (int i = 0; i < arr.length && amount > 0; i++) {
            ItemStack slot = arr[i];
            if (!itemsMatch(slot, picked)) continue;
            int take = Math.min(slot.getAmount(), amount);
            if (take == slot.getAmount()) {
                arr[i] = makeMarker(slot, take);
            } else {
                slot.setAmount(slot.getAmount() - take);
            }
            amount -= take;
        }
        return amount;
    }

    private ItemStack makeMarker(ItemStack source, int amount) {
        ItemStack marker = source.clone();
        marker.setAmount(amount);
        ItemMeta meta = marker.getItemMeta();
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "picked_item"), PersistentDataType.STRING, "1");
        meta.setDisplayName("§x§f§f§0§0§0§0Подобрано. Не возвращать");
        meta.setLore(java.util.Arrays.asList(
                "§7Предмет уже был поднят с земли.",
                "§7Метка будет снята при возврате."));
        marker.setItemMeta(meta);
        return marker;
    }

    public synchronized void deleteDeath(int id) {
        if (!ensureOpen()) return;
        try (PreparedStatement p = connection.prepareStatement("DELETE FROM deaths WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка удаления записи: " + e.getMessage());
        }
    }

                                                                                     
    public synchronized int deleteOlderThan(String date) {
        if (!ensureOpen()) return 0;
        try (PreparedStatement p = connection.prepareStatement("DELETE FROM deaths WHERE date < ?")) {
            p.setString(1, date);
            return p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка автоочистки: " + e.getMessage());
        }
        return 0;
    }

                                                              
                                         
                                                                 

                                                                                     
    public synchronized void queuePendingRestore(UUID uuid, String inventory, String armor, String offhand, int level, float exp) {
        if (!ensureOpen()) return;
        try (PreparedStatement p = connection.prepareStatement(
                "INSERT INTO pending_restores(uuid,inventory,armor,offhand,level,exp,created) VALUES(?,?,?,?,?,?,?)")) {
            p.setString(1, uuid.toString());
            p.setString(2, pass(inventory));
            p.setString(3, pass(armor));
            p.setString(4, pass(offhand));
            p.setInt(5, level);
            p.setFloat(6, exp);
            p.setString(7, new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
            p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка сохранения отложенного возврата: " + e.getMessage());
        }
    }

                                                           
    public synchronized List<PendingRestore> takePendingRestores(UUID uuid) {
        List<PendingRestore> list = new ArrayList<>();
        if (!ensureOpen()) return list;
        try (PreparedStatement sel = connection.prepareStatement("SELECT * FROM pending_restores WHERE uuid = ? ORDER BY id ASC");
             PreparedStatement del = connection.prepareStatement("DELETE FROM pending_restores WHERE id = ?")) {
            sel.setString(1, uuid.toString());
            try (ResultSet rs = sel.executeQuery()) {
                while (rs.next()) {
                    list.add(new PendingRestore(
                            rs.getInt("id"),
                            rs.getString("uuid"),
                            pass(rs.getString("inventory")),
                            pass(rs.getString("armor")),
                            pass(rs.getString("offhand")),
                            rs.getInt("level"),
                            rs.getFloat("exp"),
                            rs.getString("created")));
                }
            }
            for (PendingRestore pr : list) {
                del.setInt(1, pr.getId());
                del.executeUpdate();
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка чтения отложенных возвратов: " + e.getMessage());
        }
        return list;
    }

    public synchronized int wipePendingAll() {
        if (!ensureOpen()) return 0;
        try (Statement stmt = connection.createStatement()) {
            return stmt.executeUpdate("DELETE FROM pending_restores");
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка очистки отложенных возвратов: " + e.getMessage());
        }
        return 0;
    }

    public synchronized int wipePendingPlayer(String uuid) {
        if (!ensureOpen()) return 0;
        try (PreparedStatement p = connection.prepareStatement("DELETE FROM pending_restores WHERE uuid = ?")) {
            p.setString(1, uuid);
            return p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка очистки отложенных возвратов игрока: " + e.getMessage());
        }
        return 0;
    }

                                                              
                                         
                                                                 

    public synchronized int getTotalRecords() {
        if (!ensureOpen()) return 0;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM deaths")) {
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка подсчёта всех записей: " + e.getMessage());
        }
        return 0;
    }

    public synchronized Map<String, Integer> getRecordCountByUuid() {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (!ensureOpen()) return out;
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT uuid, COUNT(*) c FROM deaths GROUP BY uuid ORDER BY c DESC")) {
            while (rs.next()) out.put(rs.getString("uuid"), rs.getInt("c"));
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка подсчёта записей по игрокам: " + e.getMessage());
        }
        return out;
    }

    public synchronized int wipeAll() {
        if (!ensureOpen()) return 0;
        try (Statement stmt = connection.createStatement()) {
            return stmt.executeUpdate("DELETE FROM deaths");
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка полной очистки БД: " + e.getMessage());
        }
        return 0;
    }

    public synchronized int wipePlayer(String uuid) {
        if (!ensureOpen()) return 0;
        try (PreparedStatement p = connection.prepareStatement("DELETE FROM deaths WHERE uuid = ?")) {
            p.setString(1, uuid);
            return p.executeUpdate();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка очистки записей игрока: " + e.getMessage());
        }
        return 0;
    }

    public synchronized int purgePickedItems(String uuid) {
        if (!ensureOpen()) return 0;
        String sql = uuid == null
                ? "SELECT id, inventory, armor, offhand FROM deaths"
                : "SELECT id, inventory, armor, offhand FROM deaths WHERE uuid = ?";
        int removed = 0;
        List<String[]> toUpdate = new ArrayList<>();
        List<Integer> toDelete = new ArrayList<>();
        try (PreparedStatement sel = connection.prepareStatement(sql)) {
            if (uuid != null) sel.setString(1, uuid);
            try (ResultSet rs = sel.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    ItemStack[] inv = InventorySerializer.fromBase64(pass(rs.getString("inventory")));
                    ItemStack[] armor = InventorySerializer.fromBase64(pass(rs.getString("armor")));
                    ItemStack[] off = InventorySerializer.fromBase64(pass(rs.getString("offhand")));
                    int[] cnt = new int[1];
                    inv = stripPicked(inv, cnt);
                    armor = stripPicked(armor, cnt);
                    off = stripPicked(off, cnt);
                    removed += cnt[0];
                    boolean empty = isArrayEmpty(inv) && isArrayEmpty(armor) && isArrayEmpty(off);
                    if (empty) {
                        toDelete.add(id);
                    } else {
                        toUpdate.add(new String[]{String.valueOf(id),
                                InventorySerializer.serializeContents(inv),
                                InventorySerializer.serializeContents(armor),
                                InventorySerializer.serializeContents(off)});
                    }
                }
            }
            for (int id : toDelete) {
                deleteDeath(id);
            }
            for (String[] row : toUpdate) {
                updateInventory(Integer.parseInt(row[0]), row[1], row[2], row[3]);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка очистки подобранных предметов: " + e.getMessage());
        }
        return removed;
    }

    private ItemStack[] stripPicked(ItemStack[] arr, int[] removed) {
        ItemStack[] out = new ItemStack[arr.length];
        int idx = 0;
        for (ItemStack it : arr) {
            if (it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer()
                    .has(new NamespacedKey(plugin, "picked_item"), PersistentDataType.STRING)) {
                removed[0]++;
                continue;
            }
            if (idx < out.length) out[idx++] = it;
        }
        return out;
    }

    private boolean isArrayEmpty(ItemStack[] arr) {
        for (ItemStack it : arr) {
            if (it != null && it.getType() != org.bukkit.Material.AIR) return false;
        }
        return true;
    }

                                                              
                                        
                                                                 

    public File getDbFile() { return dbFile; }

    public int getMaxRecordsPerPlayer() {
        return Math.max(1, plugin.getConfig().getInt("limits.max-records-per-player", 1000));
    }

    public synchronized long getDatabaseSize() {
        long size = dbFile.exists() ? dbFile.length() : 0;
        File wal = new File(dbFile.getAbsolutePath() + "-wal");
        File shm = new File(dbFile.getAbsolutePath() + "-shm");
        if (wal.exists()) size += wal.length();
        if (shm.exists()) size += shm.length();
        return size;
    }

    public synchronized long vacuum() {
        if (!ensureOpen()) return -1;
        long before = dbFile.exists() ? dbFile.length() : 0;
        try {
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA wal_checkpoint(TRUNCATE)");
            }
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("VACUUM");
            }
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA wal_checkpoint(TRUNCATE)");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка оптимизации (VACUUM): " + e.getMessage());
            return -1;
        }
        long after = dbFile.exists() ? dbFile.length() : 0;
        return before - after;
    }

    public synchronized File exportSnapshot() throws IOException {
        if (!ensureOpen()) throw new IOException("База данных закрыта (database is locked)");
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("PRAGMA wal_checkpoint(TRUNCATE)");
        } catch (SQLException e) {
            throw new IOException("Не удалось зафиксировать WAL: " + e.getMessage());
        }
        File dir = new File(plugin.getDataFolder(), "exports");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Не удалось создать папку exports");
        }
        String name = "export-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss").format(new java.util.Date()) + ".db";
        File out = new File(dir, name);
        Files.copy(dbFile.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
        return out;
    }
}