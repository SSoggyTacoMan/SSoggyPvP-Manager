package org.SSoggy.SSoggyPvP.mod.loader;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

import org.SSoggy.SSoggyPvP.PvPCore;
import org.SSoggy.SSoggyPvP.mod.ModPermissions;
import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** Entry point on NeoForge. */
@Mod(PvPMod.ID)
public final class NeoForgeEntry {

    private final Map<String, PermissionNode<Boolean>> nodes = new LinkedHashMap<>();

    public NeoForgeEntry(ModContainer container) {
        for (String permission : List.of(PvPCore.USE_PERMISSION, PvPCore.ADMIN_PERMISSION, PvPCore.BYPASS_PERMISSION)) {
            String[] parts = permission.split("\\.", 2);
            nodes.put(permission, new PermissionNode<>(parts[0], parts[1], PermissionTypes.BOOLEAN, defaultFor(permission)));
        }
        NeoForge.EVENT_BUS.addListener(PermissionGatherEvent.Nodes.class,
                event -> nodes.values().forEach(node -> event.addNodes(node)));
        PvPMod.init("neoforge", container.getModInfo().getVersion().toString(), FMLPaths.CONFIGDIR.get(),
                (player, permission) -> PermissionAPI.getPermission(player, nodes.get(permission)));
    }

    /**
     * NeoForge 26.4 changed the first parameter of this interface from a player to anything with permissions.
     * A proxy fits both versions, a lambda only the one it was compiled against.
     */
    @SuppressWarnings("unchecked")
    private static PermissionNode.PermissionResolver<Boolean> defaultFor(String permission) {
        return (PermissionNode.PermissionResolver<Boolean>) Proxy.newProxyInstance(NeoForgeEntry.class.getClassLoader(),
                new Class<?>[]{PermissionNode.PermissionResolver.class}, (proxy, method, args) -> {
                    if (method.isDefault()) return InvocationHandler.invokeDefault(proxy, method, args);
                    return switch (method.getName()) {
                        case "resolve" -> ModPermissions.byDefault(permissionsOf(args[0]), permission);
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> "default for " + permission;
                    };
                });
    }

    private static PermissionSet permissionsOf(Object holder) {
        if (holder instanceof ServerPlayer player) return player.permissions();
        return holder instanceof PermissionSetSupplier supplier ? supplier.permissions() : PermissionSet.NO_PERMISSIONS;
    }
}
