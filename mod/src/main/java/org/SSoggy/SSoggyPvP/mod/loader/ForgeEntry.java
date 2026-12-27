package org.SSoggy.SSoggyPvP.mod.loader;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.server.permission.PermissionAPI;
import net.minecraftforge.server.permission.events.PermissionGatherEvent;
import net.minecraftforge.server.permission.nodes.PermissionNode;
import net.minecraftforge.server.permission.nodes.PermissionTypes;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.mod.ModPermissions;
import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** Entry point on Forge. */
@Mod(PvPMod.ID)
public final class ForgeEntry {

    private final Map<String, PermissionNode<Boolean>> nodes = new LinkedHashMap<>();

    public ForgeEntry() {
        for (String permission : List.of(PvPCore.USE_PERMISSION, PvPCore.ADMIN_PERMISSION, PvPCore.BYPASS_PERMISSION)) {
            String[] parts = permission.split("\\.", 2);
            nodes.put(permission, new PermissionNode<>(parts[0], parts[1], PermissionTypes.BOOLEAN,
                    (player, id, context) -> ModPermissions.byDefault(player, permission)));
        }
        PermissionGatherEvent.Nodes.BUS.addListener(event -> nodes.values().forEach(node -> event.addNodes(node)));
        String version = ModList.getModContainerById(PvPMod.ID).orElseThrow().getModInfo().getVersion().toString();
        PvPMod.init("forge", version, FMLPaths.CONFIGDIR.get(),
                (player, permission) -> PermissionAPI.getPermission(player, nodes.get(permission)));
    }
}
