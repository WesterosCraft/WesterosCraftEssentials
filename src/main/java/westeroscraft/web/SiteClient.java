package westeroscraft.web;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Talks to the website's /api/mc/v1 endpoints. Every call is signed and
 * runs on OkHttp's own threads, never the game thread.
 */
public final class SiteClient {
    public static final String API = "/api/mc/v1/";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final Gson GSON = new Gson();

    private final OkHttpClient http;
    private final String siteUrl;
    private final String secret;

    public SiteClient(String siteUrl, String secret) {
        this.siteUrl = siteUrl;
        this.secret = secret;
        this.http = new OkHttpClient.Builder()
            .callTimeout(Duration.ofSeconds(10))
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    }

    public static JsonObject envelope(String id, String type, JsonObject data) {
        JsonObject message = new JsonObject();
        message.addProperty("v", 1);
        message.addProperty("id", id);
        message.addProperty("type", type);
        message.addProperty("at", Instant.now().toString());
        message.add("data", data);
        return message;
    }

    public static JsonObject envelope(String type, JsonObject data) {
        return envelope(UUID.randomUUID().toString(), type, data);
    }

    public CompletableFuture<JsonObject> send(JsonObject envelope) {
        return call("POST", "messages", GSON.toJson(envelope));
    }

    public CompletableFuture<JsonObject> outbox(long after) {
        return call("GET", "outbox?after=" + after, "");
    }

    public CompletableFuture<JsonObject> ack(long upTo) {
        JsonObject body = new JsonObject();
        body.addProperty("upTo", upTo);
        return call("POST", "ack", GSON.toJson(body));
    }

    public CompletableFuture<JsonObject> call(String method, String route, String body) {
        String path = API + route;
        String time = Long.toString(Instant.now().getEpochSecond());
        String nonce = Signer.nonce();
        String sig = Signer.sign(secret, Signer.base(time, nonce, method, path, body));
        Request.Builder request = new Request.Builder()
            .url(siteUrl + path)
            .header(Signer.TIME_HEADER, time)
            .header(Signer.NONCE_HEADER, nonce)
            .header(Signer.SIG_HEADER, sig)
            .header("User-Agent", "WesterosCraftEssentials");
        if (method.equals("POST")) {
            request.post(RequestBody.create(body, JSON));
        } else {
            request.get();
        }

        CompletableFuture<JsonObject> result = new CompletableFuture<>();
        http.newCall(request.build()).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                result.completeExceptionally(new SiteException("The website isn't answering", 0, e));
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (ResponseBody responseBody = response.body()) {
                    String text = responseBody == null ? "" : responseBody.string();
                    if (!response.isSuccessful()) {
                        result.completeExceptionally(new SiteException(describe(response.code(), text), response.code(), null));
                        return;
                    }
                    JsonElement parsed = JsonParser.parseString(text.isEmpty() ? "{}" : text);
                    result.complete(parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject());
                } catch (Exception e) {
                    result.completeExceptionally(new SiteException("The website sent something unreadable", 0, e));
                }
            }
        });
        return result;
    }

    private static String describe(int code, String text) {
        if (code == 401) {
            String reason = "";
            try {
                JsonObject body = JsonParser.parseString(text).getAsJsonObject();
                if (body.has("reason")) reason = body.get("reason").getAsString();
            } catch (Exception ignored) {
            }
            return reason.equals("stale")
                ? "Signature refused: the server clock is more than 5 minutes off"
                : "Signature refused: check the secret in website.json matches the site";
        }
        if (code == 404) return "The website has the link switched off (no secret set there)";
        return "The website answered " + code;
    }

    public void close() {
        http.dispatcher().executorService().shutdown();
        http.connectionPool().evictAll();
    }

    public static final class SiteException extends RuntimeException {
        public final int status;

        public SiteException(String message, int status, Throwable cause) {
            super(message, cause);
            this.status = status;
        }

        public boolean retryable() {
            return status == 0 || status >= 500 || status == 429;
        }
    }

    public static UUID parseUuid(String raw) {
        String hex = raw.replace("-", "");
        if (hex.length() != 32) throw new IllegalArgumentException("not a UUID: " + raw);
        return UUID.fromString(hex.substring(0, 8) + "-" + hex.substring(8, 12) + "-" + hex.substring(12, 16)
            + "-" + hex.substring(16, 20) + "-" + hex.substring(20));
    }

    public static List<String> handledTypes() {
        return List.of("rank.set");
    }
}
