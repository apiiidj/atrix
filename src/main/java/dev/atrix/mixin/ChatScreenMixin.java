/*
 * This file is part of Atrix (GPL-3.0).
 *
 * Injection : ChatScreen#handleChatInput(String, boolean)
 * Rôle : intercepter les commandes préfixées par « . » pour qu'elles ne
 * partent jamais au serveur.
 */
package dev.atrix.mixin;

import dev.atrix.AtrixClient;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Inject(method = "handleChatInput(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true)
    private void atrix$handleChatInput(String message, boolean addToHistory, CallbackInfo ci) {
        AtrixClient client = AtrixClient.get();
        if (client == null) {
            return;
        }
        if (message.startsWith(".") && message.length() > 1) {
            if (client.commands().handle(message)) {
                ci.cancel();
            }
        }
    }
}
