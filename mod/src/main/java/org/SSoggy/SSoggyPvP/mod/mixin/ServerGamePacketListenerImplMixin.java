package org.SSoggy.SSoggyPvP.mod.mixin;

import net.minecraft.network.chat.LastSeenMessages;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** Commands typed by a player arrive here, signed when they contain a message such as /msg. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "performUnsignedChatCommand", at = @At("HEAD"), cancellable = true)
    private void ssoggypvp$onCommand(String command, CallbackInfo info) {
        if (PvPMod.blocksCommand(player, command)) info.cancel();
    }

    // run after collectSignedArguments so blocking a signed command never desyncs the chat signature chain
    @Inject(method = "performSignedChatCommand",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/commands/Commands;performCommand(Lcom/mojang/brigadier/ParseResults;Ljava/lang/String;)V"),
            cancellable = true)
    private void ssoggypvp$onSignedCommand(ServerboundChatCommandSignedPacket packet, LastSeenMessages lastSeen, CallbackInfo info) {
        if (PvPMod.blocksCommand(player, packet.command())) info.cancel();
    }
}
