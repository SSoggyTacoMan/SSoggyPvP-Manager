package org.SSoggy.SSoggyPvP.mod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ResultConsumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.SSoggy.SSoggyPvP.mod.PvPMod;

/** The constructor changed in 26.4, but it always ends its registrations with setConsumer. */
@Mixin(Commands.class)
abstract class CommandsMixin {

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lcom/mojang/brigadier/CommandDispatcher;setConsumer(Lcom/mojang/brigadier/ResultConsumer;)V", remap = false))
    private void ssoggypvp$register(CommandDispatcher<CommandSourceStack> dispatcher, ResultConsumer<CommandSourceStack> consumer,
                                    Operation<Void> original) {
        PvPMod.registerCommands(dispatcher);
        original.call(dispatcher, consumer);
    }
}
