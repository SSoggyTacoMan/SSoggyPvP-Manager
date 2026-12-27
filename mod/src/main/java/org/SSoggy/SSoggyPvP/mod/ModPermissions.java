package org.SSoggy.SSoggyPvP.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.Permissions;

import org.SSoggy.SSoggyPvP.PvPCore;

/** Asks the loader's permission system, so that mods like LuckPerms work. */
@FunctionalInterface
public interface ModPermissions {

    boolean check(ServerPlayer player, String permission);

    /** Without a permissions mod: {@code /pvp} is for everyone, the rest is for operators. */
    static boolean byDefault(ServerPlayer player, String permission) {
        return byDefault(player == null ? PermissionSet.NO_PERMISSIONS : player.permissions(), permission);
    }

    static boolean byDefault(PermissionSet permissions, String permission) {
        return permission.equals(PvPCore.USE_PERMISSION) || permissions.hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
}
