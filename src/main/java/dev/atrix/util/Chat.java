/*
 * This file is part of Atrix (GPL-3.0).
 */
package dev.atrix.util;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Messages envoyés au chat <b>localement</b> (jamais au serveur).
 *
 * <p>On utilise {@code ChatComponent#addMessage} directement : rien ne
 * transite sur le réseau, et un client ne peut pas se faire repérer par
 * les messages d'Atrix.
 */
public final class Chat {
    private static final MutableComponent PREFIX = Component.literal("[")
            .withStyle(ChatFormatting.LIGHT_PURPLE)
            .append(Component.literal("Atrix").withStyle(ChatFormatting.WHITE))
            .append(Component.literal("] ").withStyle(ChatFormatting.LIGHT_PURPLE));

    private Chat() {
    }

    public static void send(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null) {
            return;
        }
        mc.gui.getChat().addMessage(PREFIX.copy().append(
                Component.literal(message).withStyle(ChatFormatting.GRAY)));
    }

    public static void info(String message) {
        send(message);
    }

    public static void success(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null) {
            return;
        }
        mc.gui.getChat().addMessage(PREFIX.copy().append(
                Component.literal(message).withStyle(ChatFormatting.GREEN)));
    }

    public static void warn(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui == null) {
            return;
        }
        mc.gui.getChat().addMessage(PREFIX.copy().append(
                Component.literal(message).withStyle(ChatFormatting.RED)));
    }
}
