package org.SSoggy.SSoggyPvP.mod.mixin;

import java.util.function.Predicate;

import com.mojang.brigadier.tree.CommandNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import org.SSoggy.SSoggyPvP.mod.CommandTypes;

/** 26.4 only accepts vanilla permission levels as a requirement, which would leave out permission mods. */
@Pseudo
@Mixin(targets = "net.minecraft.commands.CommandBox")
abstract class CommandBoxMixin {

    @Inject(method = "convertNodePermissionCheck", at = @At("HEAD"), cancellable = true, remap = false)
    private static void ssoggypvp$keepRequirement(Predicate<?> requirement, CallbackInfoReturnable<Predicate<?>> result) {
        if (requirement instanceof CommandTypes.Requirement<?>) result.setReturnValue(requirement);
    }

    /** Asked with no permissions at all, to tell clients which commands need any. */
    @Inject(method = "canNodeRun", at = @At("HEAD"), cancellable = true, remap = false)
    private static void ssoggypvp$isOpenToEveryone(CommandNode<?> node, @Coerce Object source, CallbackInfoReturnable<Boolean> result) {
        if (node.getRequirement() instanceof CommandTypes.Requirement<?> requirement) result.setReturnValue(requirement.everyone());
    }
}
