package org.SSoggy.SSoggyPvP.mod.loader;

import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import org.SSoggy.SSoggyPvP.mod.ModPermissions;
import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** Entry point on Fabric and Quilt. */
public final class FabricEntry implements ModInitializer {

    /** In its own class, because LuckPerms and its API are optional. */
    private static final class WithPermissionsApi {
        private static ModPermissions create() {
            return (player, permission) -> Permissions.getPermissionValue(player, permission)
                    .orElseGet(() -> ModPermissions.byDefault(player, permission));
        }
    }

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        String version = loader.getModContainer(PvPMod.ID).orElseThrow().getMetadata().getVersion().getFriendlyString();
        boolean hasApi = loader.isModLoaded("fabric-permissions-api-v0");
        PvPMod.init("fabric", version, loader.getConfigDir(), hasApi ? WithPermissionsApi.create() : ModPermissions::byDefault);
    }
}
