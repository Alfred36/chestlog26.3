package dev.chestlog.client;

import dev.chestlog.mixin.client.AbstractContainerScreenAccessor;
import dev.chestlog.network.LogS2C;
import dev.chestlog.network.RequestLogC2S;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;

public class ChestLogClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Server antwortet mit dem Protokoll -> Buch oeffnen
        ClientPlayNetworking.registerGlobalReceiver(LogS2C.TYPE, (payload, context) ->
                context.client().execute(() -> {
                    Minecraft mc = context.client();
                    Screen current = mc.screen;
                    if (!(current instanceof ContainerScreen)) return; // Truhe wurde inzwischen geschlossen

                    if (!payload.tracked()) {
                        if (mc.player != null) {
                            mc.player.displayClientMessage(Component.translatable("chestlog.not_tracked"), true);
                        }
                        return;
                    }
                    mc.setScreen(new ChestLogBookScreen(current, payload.entries()));
                }));

        // Buch-Icon rechts neben jedem Truhen-GUI einfuegen
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof ContainerScreen) {
                AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
                int x = acc.chestlog$leftPos() + acc.chestlog$imageWidth() + 4;
                int y = acc.chestlog$topPos() + 6;
                Screens.getWidgets(screen).add(
                        new BookButton(x, y, () -> ClientPlayNetworking.send(new RequestLogC2S())));
            }
        });
    }
}
