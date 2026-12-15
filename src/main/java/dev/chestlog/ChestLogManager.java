package dev.chestlog;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.chestlog.network.LogS2C;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/** Haelt die letzten 10 Entnahmen pro Truhe und speichert sie in "chestlog.json" im Weltordner. */
public final class ChestLogManager {
    public static final int MAX_ENTRIES = 10;

    private static final Logger LOGGER = LoggerFactory.getLogger("chestlog");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, LinkedList<Entry>> LOGS = new HashMap<>();
    private static Path file;
    private static boolean dirty;

    private ChestLogManager() {}

    public static class Entry {
        public String player;
        public long time;
        public LinkedHashMap<String, Integer> items = new LinkedHashMap<>();
    }

    public static synchronized void load(MinecraftServer server) {
        file = server.getWorldPath(LevelResource.ROOT).resolve("chestlog.json");
        LOGS.clear();
        dirty = false;
        if (!Files.exists(file)) return;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            Type type = new TypeToken<Map<String, List<Entry>>>() {}.getType();
            Map<String, List<Entry>> data = GSON.fromJson(reader, type);
            if (data != null) {
                data.forEach((key, list) -> LOGS.put(key, new LinkedList<>(list)));
            }
        } catch (Exception e) {
            LOGGER.error("chestlog.json konnte nicht gelesen werden", e);
        }
    }

    public static synchronized void save(MinecraftServer server) {
        if (file == null) return;
        try {
            Path tmp = file.resolveSibling("chestlog.json.tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                GSON.toJson(LOGS, writer);
            }
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } catch (Exception e) {
            LOGGER.error("chestlog.json konnte nicht gespeichert werden", e);
        }
    }

    public static synchronized void saveIfDirty(MinecraftServer server) {
        if (dirty) save(server);
    }

    /**
     * Traegt eine Entnahme ein. Solange ein Spieler dieselbe Truhe offen hat, wird sein Eintrag
     * fortgeschrieben (eine "Sitzung" = ein Eintrag). delta: positiv = entnommen, negativ = zurueckgelegt.
     */
    public static synchronized Entry record(String key, Entry current, String playerName, Map<String, Integer> delta) {
        LinkedList<Entry> list = LOGS.computeIfAbsent(key, k -> new LinkedList<>());

        Entry e;
        if (current != null && list.remove(current)) {
            e = current;
        } else {
            e = new Entry();
            e.player = playerName;
        }
        e.time = System.currentTimeMillis();

        for (Map.Entry<String, Integer> d : delta.entrySet()) {
            int next = e.items.getOrDefault(d.getKey(), 0) + d.getValue();
            if (next > 0) e.items.put(d.getKey(), next);
            else e.items.remove(d.getKey());
        }

        if (!e.items.isEmpty()) list.addFirst(e);
        while (list.size() > MAX_ENTRIES) list.removeLast();

        dirty = true;
        return e.items.isEmpty() ? null : e;
    }

    public static synchronized void remove(String key) {
        if (LOGS.remove(key) != null) dirty = true;
    }

    /** Neueste zuerst. */
    public static synchronized List<LogS2C.LogEntry> snapshot(String key) {
        List<LogS2C.LogEntry> out = new ArrayList<>();
        for (Entry e : LOGS.getOrDefault(key, new LinkedList<>())) {
            List<LogS2C.ItemCount> items = new ArrayList<>();
            e.items.forEach((id, count) -> items.add(new LogS2C.ItemCount(id, count)));
            items.sort((a, b) -> Integer.compare(b.count(), a.count()));
            out.add(new LogS2C.LogEntry(e.player, e.time, items));
        }
        return out;
    }
}
