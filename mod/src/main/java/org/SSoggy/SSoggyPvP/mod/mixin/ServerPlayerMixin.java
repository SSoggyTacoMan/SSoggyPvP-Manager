package org.SSoggy.SSoggyPvP.mod.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void ssoggypvp$blockDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> info) {
        if (PvPMod.blocksDamage((ServerPlayer) (Object) this, level, source)) info.setReturnValue(false);
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void ssoggypvp$afterDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ()) PvPMod.onDamaged((ServerPlayer) (Object) this, source);
    }

    // run at getKillCredit so NeoForge/Forge LivingDeathEvent cancellation skips death tracking
    @Inject(method = "die",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/level/ServerPlayer;getKillCredit()Lnet/minecraft/world/entity/LivingEntity;"))
    private void ssoggypvp$onDeath(DamageSource source, CallbackInfo info) {
        PvPMod.onDeath((ServerPlayer) (Object) this, source);
    }
}
