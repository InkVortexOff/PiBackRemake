package pi6.f1xal.ru.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

                                                                       
public class TargetChooseHolder implements InventoryHolder {
    private final int recordId;
    private final boolean partialMode;
    private final int itemSlot; 
    private Inventory inventory;

    public TargetChooseHolder(int recordId, boolean partialMode, int itemSlot) {
        this.recordId = recordId;
        this.partialMode = partialMode;
        this.itemSlot = itemSlot;
    }

    public int getRecordId() { return recordId; }
    public boolean isPartialMode() { return partialMode; }
    public int getItemSlot() { return itemSlot; }

    @Override
    public Inventory getInventory() { return inventory; }
    public void setInventory(Inventory inventory) { this.inventory = inventory; }
}