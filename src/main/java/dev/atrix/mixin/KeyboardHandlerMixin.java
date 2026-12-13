/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Injection : KeyboardHandler#keyPress(long, int, KeyEvent)
 * Rôle : publier les appuis de touches sur le bus. Aucune annulation :
 * les contrôles vanilla restent intacts.
 */
package dev.atrix.mixin;

import dev.atrix.AtrixClient;
import dev.atrix.core.event.Events;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {
    @Inject(method = "keyPress(JILnet/minecraft/client/input/KeyEvent;)V", at = @At("HEAD"))
    private void atrix$keyPress(long window, int action, KeyEvent event, CallbackInfo ci) {
        AtrixClient client = AtrixClient.get();
        if (client != null) {
            client.bus().post(new Events.Key(event.key(), event.scancode(), action,
                    event.modifiers()));
        }
    }
}
