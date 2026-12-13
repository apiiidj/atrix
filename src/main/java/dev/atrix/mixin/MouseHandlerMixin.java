/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Injection : MouseHandler#onButton(long, MouseButtonInfo, int)
 * Rôle : publier les clics (y compris les boutons 3+) pour les keybinds.
 */
package dev.atrix.mixin;

import dev.atrix.AtrixClient;
import dev.atrix.core.event.Events;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "onButton(JLnet/minecraft/client/input/MouseButtonInfo;I)V", at = @At("HEAD"))
    private void atrix$onButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        AtrixClient client = AtrixClient.get();
        if (client != null) {
            client.bus().post(new Events.Mouse(info.button(), action));
        }
    }
}
