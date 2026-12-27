package pi6.f1xal.ru.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import java.util.UUID;

public class MainMenuHolder implements InventoryHolder {
    private final int page;
    private final UUID targetUUID;
    private Inventory inventory;

    public MainMenuHolder(int page, UUID targetUUID) {
        this.page = page;
        this.targetUUID = targetUUID;
    }

    public int getPage() { return page; }
    public UUID getTargetUUID() { return targetUUID; }

    @Override
    public Inventory getInventory() { return inventory; }
    public void setInventory(Inventory inventory) { this.inventory = inventory; }
}