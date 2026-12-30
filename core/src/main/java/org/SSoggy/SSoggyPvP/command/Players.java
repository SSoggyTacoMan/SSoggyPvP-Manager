package org.SSoggy.SSoggyPvP.command;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.model.PlayerData;
import org.SSoggy.SSoggyPvP.platform.CommandSource;
import org.SSoggy.SSoggyPvP.platform.PvPPlayer;

/** Finds the players named in commands. */
final class Players {

    private Players() {}

    /** Finds an online or offline player this server knows, or null. */
    static UUID find(PvPCore core, String name) {
        PvPPlayer online = online(core, name);
        if (online != null) return online.id();
        for (Map.Entry<UUID, PlayerData> entry : core.players().all().entrySet()) {
            if (name.equalsIgnoreCase(entry.getValue().getName())) return entry.getKey();
        }
        return core.platform().findOfflinePlayer(name);
    }

    static PvPPlayer online(PvPCore core, String name) {
        for (PvPPlayer player : core.platform().onlinePlayers()) {
            if (player.name().equalsIgnoreCase(name)) return player;
        }
        return null;
    }

    /** The player's name with its real capitals when that is known. */
    static String name(PvPCore core, UUID id, String typed) {
        PlayerData data = core.players().peek(id);
        String saved = data != null ? data.getName() : null;
        return saved != null ? saved : typed;
    }

    static List<String> visibleNames(PvPCore core, CommandSource source) {
        return core.platform().onlinePlayers().stream()
                .filter(player -> !(source instanceof PvPPlayer viewer) || viewer.canSee(player))
                .map(PvPPlayer::name).toList();
    }
}
