package org.SSoggy.SSoggyPvP.gui;

import java.util.UUID;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/** Marks an inventory as a SSoggyPvP menu so clicks can be intercepted. */
public class PvPMenuHolder implements InventoryHolder {

    private final UUID playerId;
    private Inventory inventory;

    public PvPMenuHolder(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
