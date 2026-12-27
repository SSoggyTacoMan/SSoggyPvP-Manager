package org.SSoggy.SSoggyPvP.mod.mixin;

import java.util.function.BooleanSupplier;

import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void ssoggypvp$onTick(BooleanSupplier hasTimeLeft, CallbackInfo info) {
        PvPMod.onTick((MinecraftServer) (Object) this);
    }

    @Inject(method = "stopServer", at = @At("HEAD"))
    private void ssoggypvp$onStop(CallbackInfo info) {
        PvPMod.onStop((MinecraftServer) (Object) this);
    }
}
