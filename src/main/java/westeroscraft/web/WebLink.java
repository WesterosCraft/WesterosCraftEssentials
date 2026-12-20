package westeroscraft.web;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The build server's line to the website. The server always makes the call:
 * it sends signed messages and picks up the site's outbox every few seconds.
 * Runs on dedicated servers only, and only with an enabled website.json.
 */
public final class WebLink {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");
    private static final Path DIR = Path.of("config/westeros-essentials");
    private static final Path STATE_FILE = DIR.resolve("website-state.json");
    private static final Path QUEUE_FILE = DIR.resolve("website-queue.json");
    private static final long MIN_BACKOFF_MS = 5_000;
    private static final long MAX_BACKOFF_MS = 300_000;

    private static volatile WebLink current;
    private static volatile String offReason = "not started";

    private final MinecraftServer server;
    private final WebConfig config;
    private final SiteClient client;
    private final MessageQueue queue;
    private final ScheduledExecutorService scheduler;
    private final AtomicBoolean polling = new AtomicBoolean(false);
    private final AtomicBoolean flushing = new AtomicBoolean(false);

    private volatile long cursor;
    private volatile long backoffMs = 0;
    private volatile long nextFlushAt = 0;
    private volatile Instant lastOk;
    private volatile String lastProblem;

    private WebLink(MinecraftServer server, WebConfig config) {
        this.server = server;
        this.config = config;
        this.client = new SiteClient(config.siteUrl, config.secret);
        this.queue = new MessageQueue(QUEUE_FILE);
        this.cursor = readCursor();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "WCE website link");
            thread.setDaemon(true);
            return thread;
        });
    }

    public static WebLink current() {
        return current;
    }

    public static String offReason() {
        return offReason;
    }

    public static synchronized void start(MinecraftServer server) {
        stop();
        if (!server.isDedicatedServer()) {
            offReason = "only runs on a dedicated server";
            return;
        }
        WebConfig config;
        try {
            config = WebConfig.load(WebConfig.FILE);
        } catch (Exception e) {
            offReason = "website.json is invalid: " + e.getMessage();
            LOGGER.warn("[WCE] Website link off: {}", offReason);
            return;
        }
        String problem = config.problem();
        if (problem != null) {
            offReason = problem;
            LOGGER.info("[WCE] Website link off: {}", problem);
            return;
        }
        if (!server.usesAuthentication() && !config.trustProxyLogins) {
            offReason = "the server isn't checking logins with Mojang (online-mode=false), so a name proves nothing. "
                + "Behind a proxy that checks logins, set trustProxyLogins to true in website.json";
            LOGGER.warn("[WCE] Website link off: {}", offReason);
            return;
        }
        WebLink link = new WebLink(server, config);
        current = link;
        offReason = null;
        link.begin();
        LOGGER.info("[WCE] Website link on: {}", config.siteUrl);
    }

    public static synchronized void stop() {
        WebLink link = current;
        current = null;
        offReason = "stopped";
        if (link != null) {
            link.scheduler.shutdownNow();
            link.client.close();
        }
    }

    private void begin() {
        queue.add(hello());
        scheduler.scheduleWithFixedDelay(this::flush, 0, 1, TimeUnit.SECONDS);
        scheduler.scheduleWithFixedDelay(this::pollOutbox, 2, config.outboxSeconds, TimeUnit.SECONDS);
    }

    private JsonObject hello() {
        JsonObject data = new JsonObject();
        data.addProperty("modVersion", FabricLoader.getInstance()
            .getModContainer("westeroscraftessentials")
            .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
            .orElse("unknown"));
        JsonArray types = new JsonArray();
        SiteClient.handledTypes().forEach(types::add);
        data.add("types", types);
        return SiteClient.envelope("server.hello", data);
    }

    public CompletableFuture<JsonObject> verify(UUID uuid, String name, String code) {
        JsonObject data = new JsonObject();
        data.addProperty("code", code);
        data.addProperty("uuid", uuid.toString());
        data.addProperty("name", name);
        return client.send(SiteClient.envelope("link.verify", data))
            .whenComplete((reply, error) -> record(error));
    }

    private void flush() {
        if (System.currentTimeMillis() < nextFlushAt || !flushing.compareAndSet(false, true)) return;
        JsonObject next = queue.peek();
        if (next == null) {
            flushing.set(false);
            return;
        }
        client.send(next).whenComplete((reply, error) -> {
            try {
                record(error);
                if (error == null || !retryable(error)) {
                    if (error != null) {
                        LOGGER.warn("[WCE] Website refused a {} message, dropped it: {}", type(next), message(error));
                    }
                    queue.remove(next);
                    backoffMs = 0;
                    nextFlushAt = 0;
                } else {
                    backoffMs = backoffMs == 0 ? MIN_BACKOFF_MS : Math.min(MAX_BACKOFF_MS, backoffMs * 2);
                    nextFlushAt = System.currentTimeMillis() + backoffMs;
                }
            } finally {
                flushing.set(false);
            }
        });
    }

    private void pollOutbox() {
        if (!polling.compareAndSet(false, true)) return;
        client.outbox(cursor).thenCompose(reply -> {
            List<CompletableFuture<Void>> work = new ArrayList<>();
            long upTo = cursor;
            JsonArray messages = reply.has("messages") && reply.get("messages").isJsonArray()
                ? reply.getAsJsonArray("messages") : new JsonArray();
            for (JsonElement element : messages) {
                if (!element.isJsonObject()) continue;
                JsonObject message = element.getAsJsonObject();
                upTo = Math.max(upTo, message.get("seq").getAsLong());
                work.add(handle(message));
            }
            long last = upTo;
            if (last == cursor) return CompletableFuture.completedFuture(null);
            return CompletableFuture.allOf(work.toArray(CompletableFuture[]::new))
                .thenCompose(done -> client.ack(last))
                .thenRun(() -> saveCursor(last));
        }).whenComplete((done, error) -> {
            record(error);
            polling.set(false);
        });
    }

    private CompletableFuture<Void> handle(JsonObject message) {
        String type = type(message);
        JsonObject data = message.has("data") && message.get("data").isJsonObject()
            ? message.getAsJsonObject("data") : new JsonObject();
        if (type.equals("rank.set")) {
            if (!luckPermsLoaded()) {
                LOGGER.warn("[WCE] Website sent a rank, but LuckPerms isn't installed");
                return CompletableFuture.completedFuture(null);
            }
            try {
                UUID uuid = SiteClient.parseUuid(data.get("uuid").getAsString());
                String rank = data.get("rank").getAsString();
                return RankSync.apply(uuid, rank, config.rankGroups).exceptionally(error -> {
                    LOGGER.warn("[WCE] Couldn't set the rank for {}: {}", uuid, message(error));
                    return null;
                });
            } catch (Exception e) {
                LOGGER.warn("[WCE] Skipped a rank.set the mod couldn't read: {}", e.getMessage());
                return CompletableFuture.completedFuture(null);
            }
        }
        LOGGER.info("[WCE] Skipped a website message of type {}", type);
        return CompletableFuture.completedFuture(null);
    }

    public CompletableFuture<JsonObject> test() {
        JsonObject data = new JsonObject();
        data.addProperty("note", "/wc web test");
        return client.send(SiteClient.envelope("server.ping", data))
            .whenComplete((reply, error) -> record(error));
    }

    public List<String> status() {
        List<String> lines = new ArrayList<>();
        lines.add("Website: " + config.siteUrl);
        lines.add(lastOk == null ? "Last answer: none yet" : "Last answer: " + ago(lastOk));
        lines.add(lastProblem == null ? "Last problem: none" : "Last problem: " + lastProblem);
        lines.add("Waiting to send: " + queue.size() + ", outbox read up to " + cursor);
        lines.add("Ranks: " + (luckPermsLoaded() ? "LuckPerms found" : "LuckPerms not installed"));
        return lines;
    }

    private void record(Throwable error) {
        if (error == null) {
            lastOk = Instant.now();
            lastProblem = null;
            return;
        }
        String problem = message(error);
        if (!problem.equals(lastProblem)) LOGGER.warn("[WCE] Website link problem: {}", problem);
        lastProblem = problem;
    }

    private static boolean luckPermsLoaded() {
        return FabricLoader.getInstance().isModLoaded("luckperms");
    }

    public String dashboardUrl() {
        return config.siteUrl + "/dashboard";
    }

    public MinecraftServer server() {
        return server;
    }

    private static boolean retryable(Throwable error) {
        Throwable cause = unwrap(error);
        return !(cause instanceof SiteClient.SiteException site) || site.retryable();
    }

    public static String message(Throwable error) {
        Throwable cause = unwrap(error);
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }

    private static Throwable unwrap(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && !(cause instanceof SiteClient.SiteException)) cause = cause.getCause();
        return cause;
    }

    private static String type(JsonObject message) {
        return message.has("type") ? message.get("type").getAsString() : "unknown";
    }

    private static String ago(Instant at) {
        long seconds = Duration.between(at, Instant.now()).toSeconds();
        if (seconds < 60) return seconds + "s ago";
        if (seconds < 3600) return (seconds / 60) + "m ago";
        return (seconds / 3600) + "h ago";
    }

    private static long readCursor() {
        try {
            if (!Files.exists(STATE_FILE)) return 0;
            JsonObject state = JsonParser.parseString(Files.readString(STATE_FILE)).getAsJsonObject();
            return state.has("outboxCursor") ? state.get("outboxCursor").getAsLong() : 0;
        } catch (Exception e) {
            LOGGER.warn("[WCE] Couldn't read {}, reading the outbox from the start: {}", STATE_FILE, e.getMessage());
            return 0;
        }
    }

    private void saveCursor(long value) {
        cursor = value;
        JsonObject state = new JsonObject();
        state.addProperty("outboxCursor", value);
        try {
            Files.createDirectories(DIR);
            Files.writeString(STATE_FILE, state.toString());
        } catch (Exception e) {
            LOGGER.warn("[WCE] Couldn't save {}: {}", STATE_FILE, e.getMessage());
        }
    }
}
