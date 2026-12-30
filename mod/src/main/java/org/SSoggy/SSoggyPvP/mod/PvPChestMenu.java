package org.SSoggy.SSoggyPvP.mod;

import java.util.function.IntConsumer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import org.SSoggy.SSoggyPvP.model.Menu;

/** The {@code /pvp menu} chest. Clicks press buttons and never move items. */
final class PvPChestMenu extends ChestMenu {

    private final IntConsumer onClick;

    PvPChestMenu(int id, Inventory inventory, IntConsumer onClick) {
        super(MenuType.GENERIC_9x3, id, inventory, new SimpleContainer(Menu.SIZE), Menu.ROWS);
        this.onClick = onClick;
    }

    void fill(Menu menu) {
        for (int slot = 0; slot < Menu.SIZE; slot++) {
            Menu.Item item = menu.items().get(slot);
            ItemStack stack = ItemStack.EMPTY;
            if (item != null) {
                stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(item.icon().item)));
                ModPlatform.describe(stack, item.name(), item.lore());
            }
            getContainer().setItem(slot, stack);
        }
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (input == ContainerInput.PICKUP && slot >= 0 && slot < Menu.SIZE) {
            PvPMod.guard(() -> onClick.accept(slot));
        }
        // the player's game already moved the item on their screen
        sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
