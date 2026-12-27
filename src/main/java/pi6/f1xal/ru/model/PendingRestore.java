package pi6.f1xal.ru.model;

                                                                        
public class PendingRestore {
    private final int id;
    private final String uuid;
    private final String inventory;
    private final String armor;
    private final String offhand;
    private final int level;
    private final float exp;
    private final String created;

    public PendingRestore(int id, String uuid, String inventory, String armor, String offhand, int level, float exp, String created) {
        this.id = id;
        this.uuid = uuid;
        this.inventory = inventory;
        this.armor = armor;
        this.offhand = offhand;
        this.level = level;
        this.exp = exp;
        this.created = created;
    }

    public int getId() { return id; }
    public String getUuid() { return uuid; }
    public String getInventory() { return inventory; }
    public String getArmor() { return armor; }
    public String getOffhand() { return offhand; }
    public int getLevel() { return level; }
    public float getExp() { return exp; }
    public String getCreated() { return created; }
}