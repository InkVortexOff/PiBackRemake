package pi6.f1xal.ru.model;

public class DeathRecord {
    private final int id;
    private final String recordKey;
    private final String uuid;
    private final String date;   
    private final String time;   
    private final String cause;
    private final String status; 
    private final String inventoryData;
    private final String armorData;
    private final String offhandData;
    private final int level;
    private final float exp;
    private final String world;
    private final int x;
    private final int y;
    private final int z;

    public DeathRecord(int id, String recordKey, String uuid, String date, String time, String cause, String status, String inventoryData, String armorData, String offhandData, int level, float exp, String world, int x, int y, int z) {
        this.id = id;
        this.recordKey = recordKey;
        this.uuid = uuid;
        this.date = date;
        this.time = time;
        this.cause = cause;
        this.status = status == null || status.isEmpty() ? "new" : status;
        this.inventoryData = inventoryData;
        this.armorData = armorData;
        this.offhandData = offhandData;
        this.level = level;
        this.exp = exp;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public int getId() { return id; }
    public String getRecordKey() { return recordKey; }
    public String getUuid() { return uuid; }
    public String getDate() { return date; }
    public String getTime() { return time; }
    public String getCause() { return cause; }
    public String getReason() { return cause; }
    public String getStatus() { return status; }
    public String getInventory() { return inventoryData; }
    public String getArmor() { return armorData; }
    public String getOffhand() { return offhandData; }
    public int getLevel() { return level; }
    public float getExp() { return exp; }
    public String getWorld() { return world; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getZ() { return z; }
}