package dev.chestlog;

import dev.chestlog.network.LogS2C;
import dev.chestlog.network.RequestLogC2S;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;

import java.util.List;

public class ChestLogMod implements ModInitializer {
    public static final String MOD_ID = "chestlog";

    private int saveCounter = 0;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(RequestLogC2S.TYPE, RequestLogC2S.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LogS2C.TYPE, LogS2C.STREAM_CODEC);

        // Client klickt auf das Buch-Icon -> Server schickt das Protokoll der geoeffneten Truhe
        ServerPlayNetworking.registerGlobalReceiver(RequestLogC2S.TYPE, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayer player = context.player();
                    LogS2C answer = new LogS2C(false, List.of());
                    if (player.containerMenu instanceof ChestMenu menu) {
                        String key = ChestLogHelper.keyOf(menu.getContainer());
                        if (key != null) {
                            answer = new LogS2C(true, ChestLogManager.snapshot(key));
                        }
                    }
                    ServerPlayNetworking.send(player, answer);
                }));

        // Speichern / Laden (Datei "chestlog.json" im Weltordner)
        ServerLifecycleEvents.SERVER_STARTED.register(ChestLogManager::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(ChestLogManager::save);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++saveCounter >= 6000) { // ca. alle 5 Minuten
                saveCounter = 0;
                ChestLogManager.saveIfDirty(server);
            }
        });

        // Wird eine Truhe/ein Fass abgebaut, wird ihr Protokoll geloescht
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world.isClientSide()) return;
            if (!(state.getBlock() instanceof ChestBlock) && !(state.getBlock() instanceof BarrelBlock)) return;

            BlockPos normalized = pos;
            if (state.getBlock() instanceof ChestBlock
                    && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                if (other.asLong() < pos.asLong()) normalized = other;
            }
            ChestLogManager.remove(ChestLogHelper.key(world, normalized));
        });
    }
}
