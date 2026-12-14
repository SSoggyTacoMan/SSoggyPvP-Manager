package org.SSoggy.SSoggyPvP;

import be.seeseemelk.mockbukkit.MockBukkit;
import be.seeseemelk.mockbukkit.ServerMock;
import be.seeseemelk.mockbukkit.WorldMock;
import be.seeseemelk.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PluginLifecycleMockBukkitTest {

    private ServerMock server;
    private PvPTogglePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addWorld(new WorldMock());
        plugin = MockBukkit.load(PvPTogglePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void reloadAndDisableEnableKeepDebtPersisted() {
        PlayerMock player = server.addPlayer("DebtPlayer");
        plugin.getPvPManager().getPlayerData(player.getUniqueId()).setPvpDebtSeconds(500);

        plugin.reloadPluginConfig();
        assertEquals(500, plugin.getPvPManager().getPlayerData(player.getUniqueId()).getPvpDebtSeconds());

        server.getPluginManager().disablePlugin(plugin);
        assertFalse(plugin.isEnabled());

        server.getPluginManager().enablePlugin(plugin);
        assertTrue(plugin.isEnabled());
        assertEquals(500, plugin.getPvPManager().getPlayerData(player.getUniqueId()).getPvpDebtSeconds(),
                "debt must survive disable/enable (restart mid-debt)");
    }
}
