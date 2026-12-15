package dev.chestlog.network;

import dev.chestlog.ChestLogMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Server -> Client: das Protokoll einer Truhe (neueste Eintraege zuerst). */
public record LogS2C(boolean tracked, List<LogEntry> entries) implements CustomPacketPayload {

    public record ItemCount(String itemId, int count) {}

    public record LogEntry(String player, long time, List<ItemCount> items) {}

    public static final Type<LogS2C> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(ChestLogMod.MOD_ID, "log"));
    public static final StreamCodec<FriendlyByteBuf, LogS2C> STREAM_CODEC =
            StreamCodec.of((buf, msg) -> msg.write(buf), buf -> read(buf));

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(tracked);
        buf.writeVarInt(entries.size());
        for (LogEntry e : entries) {
            buf.writeUtf(e.player());
            buf.writeLong(e.time());
            buf.writeVarInt(e.items().size());
            for (ItemCount i : e.items()) {
                buf.writeUtf(i.itemId());
                buf.writeVarInt(i.count());
            }
        }
    }

    private static LogS2C read(FriendlyByteBuf buf) {
        boolean tracked = buf.readBoolean();
        int n = buf.readVarInt();
        List<LogEntry> entries = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            String player = buf.readUtf();
            long time = buf.readLong();
            int m = buf.readVarInt();
            List<ItemCount> items = new ArrayList<>(m);
            for (int j = 0; j < m; j++) {
                items.add(new ItemCount(buf.readUtf(), buf.readVarInt()));
            }
            entries.add(new LogEntry(player, time, items));
        }
        return new LogS2C(tracked, entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
