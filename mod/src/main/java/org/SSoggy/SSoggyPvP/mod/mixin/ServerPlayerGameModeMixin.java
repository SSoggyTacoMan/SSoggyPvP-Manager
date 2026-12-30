package org.SSoggy.SSoggyPvP.mod.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

@Mixin(ServerPlayerGameMode.class)
abstract class ServerPlayerGameModeMixin {

    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"), cancellable = true)
    private void ssoggypvp$leftClick(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction side, int maxY,
                                     int sequence, CallbackInfo info) {
        if (action == ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK
                && player.level().isLoaded(pos)
                && player.isWithinBlockInteractionRange(pos, 1.0)
                && PvPMod.onBlockClick(player, true, pos.getX(), pos.getY(), pos.getZ())) {
            player.connection.send(new ClientboundBlockUpdatePacket(pos, player.level().getBlockState(pos)));
            info.cancel();
        }
    }

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void ssoggypvp$rightClick(ServerPlayer clicker, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit,
                                      CallbackInfoReturnable<InteractionResult> info) {
        BlockPos pos = hit.getBlockPos();
        if (hand == InteractionHand.MAIN_HAND && PvPMod.onBlockClick(clicker, false, pos.getX(), pos.getY(), pos.getZ())) {
            info.setReturnValue(InteractionResult.CONSUME);
        }
    }
}
