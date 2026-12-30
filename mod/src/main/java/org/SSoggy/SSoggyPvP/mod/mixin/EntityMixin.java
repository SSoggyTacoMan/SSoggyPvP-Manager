package org.SSoggy.SSoggyPvP.mod.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** Channeling trident lightning clears its attacker before hurtServer, so check LightningBolt#getCause here. */
@Mixin(Entity.class)
abstract class EntityMixin {

    @Inject(method = "thunderHit", at = @At("HEAD"), cancellable = true)
    private void ssoggypvp$blockLightning(ServerLevel level, LightningBolt bolt, CallbackInfo info) {
        if ((Object) this instanceof ServerPlayer player && PvPMod.blocksLightning(player, level, bolt)) info.cancel();
    }

    @Inject(method = "thunderHit", at = @At("RETURN"))
    private void ssoggypvp$afterLightning(ServerLevel level, LightningBolt bolt, CallbackInfo info) {
        if ((Object) this instanceof ServerPlayer player) PvPMod.endLightning(player);
    }
}
