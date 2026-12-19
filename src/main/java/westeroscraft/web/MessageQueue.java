package westeroscraft.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Messages waiting for the website, kept on disk so a site outage or a
 * restart doesn't lose them. Oldest first, capped; when full the oldest is
 * dropped.
 */
public final class MessageQueue {
    public static final int CAP = 1000;
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");
    private static final Gson GSON = new GsonBuilder().create();

    private final Path file;
    private final Deque<JsonObject> messages = new ArrayDeque<>();

    public MessageQueue(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.exists(file)) return;
        try {
            JsonElement parsed = JsonParser.parseString(Files.readString(file));
            if (!parsed.isJsonArray()) return;
            for (JsonElement element : parsed.getAsJsonArray()) {
                if (element.isJsonObject()) messages.addLast(element.getAsJsonObject());
            }
        } catch (Exception e) {
            LOGGER.warn("[WCE] Couldn't read {}, starting with an empty queue: {}", file, e.getMessage());
        }
    }

    public synchronized void add(JsonObject message) {
        while (messages.size() >= CAP) messages.removeFirst();
        messages.addLast(message);
        save();
    }

    public synchronized JsonObject peek() {
        return messages.peekFirst();
    }

    public synchronized void remove(JsonObject message) {
        if (messages.peekFirst() == message) {
            messages.removeFirst();
            save();
        }
    }

    public synchronized int size() {
        return messages.size();
    }

    private void save() {
        JsonArray array = new JsonArray();
        messages.forEach(array::add);
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(array));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            LOGGER.warn("[WCE] Couldn't save {}: {}", file, e.getMessage());
        }
    }
}
