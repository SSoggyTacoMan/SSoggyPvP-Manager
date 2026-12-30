package org.SSoggy.SSoggyPvP.mod.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** Splash and lingering potions end up here, together with the entity they came from. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true)
    private void ssoggypvp$blockEffect(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> info) {
        if ((Object) this instanceof ServerPlayer player && PvPMod.blocksEffect(player, effect, source)) info.setReturnValue(false);
    }

    @Inject(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("RETURN"))
    private void ssoggypvp$afterEffect(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> info) {
        if (info.getReturnValueZ() && (Object) this instanceof ServerPlayer player) {
            PvPMod.onEffectApplied(player, effect, source);
        }
    }
}
