package org.SSoggy.SSoggyPvP.mod.mixin;

import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

@Mixin(PlayerList.class)
abstract class PlayerListMixin {

    @Inject(method = "placeNewPlayer", at = @At("RETURN"))
    private void ssoggypvp$onJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo info) {
        PvPMod.onJoin(player);
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void ssoggypvp$onQuit(ServerPlayer player, CallbackInfo info) {
        PvPMod.onQuit(player);
    }

    @Inject(method = "respawn", at = @At("RETURN"))
    private void ssoggypvp$onRespawn(ServerPlayer old, boolean keepAllPlayerData, Entity.RemovalReason reason,
                                     CallbackInfoReturnable<ServerPlayer> info) {
        PvPMod.onRespawn(info.getReturnValue(), keepAllPlayerData);
    }
}
