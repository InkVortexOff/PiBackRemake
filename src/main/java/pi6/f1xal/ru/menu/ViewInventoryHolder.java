package pi6.f1xal.ru.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class ViewInventoryHolder implements InventoryHolder {
    private final int recordId;
    private boolean partialMode;
    private Inventory inventory;

    public ViewInventoryHolder(int recordId) {
        this.recordId = recordId;
        this.partialMode = false;
    }

    public int getRecordId() { return recordId; }
    public boolean isPartialMode() { return partialMode; }
    public void setPartialMode(boolean partialMode) { this.partialMode = partialMode; }

    @Override
    public Inventory getInventory() { return inventory; }
    public void setInventory(Inventory inventory) { this.inventory = inventory; }
}