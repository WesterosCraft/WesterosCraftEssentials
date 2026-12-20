package westeroscraft.web;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * config/westeros-essentials/website.json. Only the build server has this
 * file; it holds the secret, so it is kept apart from the main config that
 * people paste when asking for help.
 */
public final class WebConfig {
    public static final Path FILE = Path.of("config/westeros-essentials/website.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public boolean enabled = false;
    public String siteUrl = "https://westeroscraft.com";
    public String secret = "";
    public int outboxSeconds = 15;
    public boolean trustProxyLogins = false;
    public Map<String, String> rankGroups = defaultRankGroups();

    private static Map<String, String> defaultRankGroups() {
        Map<String, String> groups = new LinkedHashMap<>();
        groups.put("admin", "admin");
        groups.put("maester", "maester");
        groups.put("warden", "warden");
        groups.put("steward", "steward");
        groups.put("builder", "builder");
        groups.put("apprentice", "apprentice");
        return groups;
    }

    public static WebConfig load(Path file) throws IOException, JsonParseException {
        if (!Files.exists(file)) {
            WebConfig fresh = new WebConfig();
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(fresh));
            return fresh;
        }
        WebConfig loaded = GSON.fromJson(Files.readString(file), WebConfig.class);
        if (loaded == null) loaded = new WebConfig();
        if (loaded.rankGroups == null) loaded.rankGroups = new LinkedHashMap<>();
        if (loaded.siteUrl == null) loaded.siteUrl = "";
        if (loaded.secret == null) loaded.secret = "";
        loaded.siteUrl = loaded.siteUrl.replaceAll("/+$", "");
        loaded.outboxSeconds = Math.max(5, loaded.outboxSeconds);
        return loaded;
    }

    public String problem() {
        if (!enabled) return "switched off in website.json";
        if (secret.isBlank()) return "no secret in website.json";
        if (!siteUrl.startsWith("https://") && !siteUrl.startsWith("http://localhost")
            && !siteUrl.startsWith("http://127.0.0.1")) {
            return "siteUrl must start with https://";
        }
        return null;
    }
}
