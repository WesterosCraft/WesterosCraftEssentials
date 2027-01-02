package westeroscraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class WesterosCraftConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = Path.of("config/westeros-essentials/westeroscraft-essentials.json");

    public static boolean disableRandomTicks = false;
    public static boolean disableCoralDeath = false;
    public static boolean disableEggHatching = false;
    public static boolean disableIceMelt = false;
    public static boolean disableSnowMelt = false;
    public static boolean snowLayerSurviveAny = false;
    public static boolean doPreventLeafDecay = false;
    public static boolean disableCropGrowth = false;
    public static boolean cropSurviveAny = false;
    public static boolean disableBambooSpread = false;
    public static boolean bambooSurviveAny = false;
    public static boolean disableCactusGrowth = false;
    public static boolean cactusSurviveAny = false;
    public static boolean disableFallingBlocks = false;
    public static boolean disableFarmStomping = false;
    public static boolean disableHunger = false;
    public static boolean disablePlantGrowFade = false;
    public static boolean blockHangingItemChanges = false;
    public static boolean disableTNTExplode = false;
    public static boolean disableNetherWartGrowFade = false;
    public static boolean disableStemGrowFade = false;
    public static boolean disableSugarCaneGrowFade = false;
    public static boolean sugarCaneSurviveAny = false;
    public static boolean disableVineGrowFade = false;
    public static boolean vineSurviveAny = false;
    public static boolean disableDripstoneTransfer = false;
    public static boolean disableGrassSpread = false;
    public static boolean disableFluidTicking = false;
    public static boolean blockWitherSpawn = false;
    public static boolean disableMushroomGrowFade = false;
    public static boolean mushroomSurviveAny = false;
    public static boolean disableSaplingGrowth = false;
    public static boolean disableSweetBerryGrowth = false;
    public static boolean disableCocoaGrowth = false;
    public static boolean disableChorusGrowth = false;
    public static boolean disablePitcherCropGrowth = false;
    public static AutoRestoreConfig autoRestore = new AutoRestoreConfig();
    public static boolean disableItemDrops = true;
    public static boolean forceAdventureMode = true;
    public static boolean protectFromAdventurePlayers = true;
    public static RankTeamsConfig rankTeams = new RankTeamsConfig();
    public static boolean mentionPing = false;

    public static class RankTeamsConfig {
        public boolean enabled = false;
        public String badgeFont = "westeroscraft:ranks";
        public String nameColor = "white";
    }

    public static class AutoRestoreConfig {
        public boolean enabled = true;
        public int delaySeconds = 30;
        public String permission = "wcessentials.autorestore";
        public boolean allDoors = false;
        public boolean allGates = false;
        public boolean allTrapDoors = false;
        public List<String> doors = new ArrayList<>();
        public List<String> gates = new ArrayList<>();
        public List<String> trapDoors = new ArrayList<>();
    }

    private static class ConfigData {
        boolean disableRandomTicks = true;
        boolean disableCoralDeath = true;
        boolean disableEggHatching = true;
        boolean disableIceMelt = true;
        boolean disableSnowMelt = true;
        boolean snowLayerSurviveAny = true;
        boolean doPreventLeafDecay = true;
        boolean disableCropGrowth = true;
        boolean cropSurviveAny = true;
        boolean disableBambooSpread = true;
        boolean bambooSurviveAny = true;
        boolean disableGrassSpread = true;
        boolean disableFluidTicking = true;
        boolean blockWitherSpawn = true;
        boolean disableMushroomGrowFade = true;
        boolean mushroomSurviveAny = true;
        boolean disableItemDrops = true;
        boolean forceAdventureMode = true;
        boolean protectFromAdventurePlayers = true;
        RankTeamsConfig rankTeams = new RankTeamsConfig();
        boolean mentionPing = false;
        boolean disableCactusGrowth = true;
        boolean cactusSurviveAny = true;
        boolean disableFallingBlocks = true;
        boolean disableFarmStomping = true;
        boolean disableHunger = true;
        boolean disablePlantGrowFade = true;
        boolean blockHangingItemChanges = true;
        boolean disableTNTExplode = true;
        boolean disableNetherWartGrowFade = true;
        boolean disableStemGrowFade = true;
        boolean disableSugarCaneGrowFade = true;
        boolean sugarCaneSurviveAny = true;
        boolean disableVineGrowFade = true;
        boolean vineSurviveAny = true;
        boolean disableDripstoneTransfer = true;
        boolean disableSaplingGrowth = true;
        boolean disableSweetBerryGrowth = true;
        boolean disableCocoaGrowth = true;
        boolean disableChorusGrowth = true;
        boolean disablePitcherCropGrowth = true;
        AutoRestoreConfig autoRestore = new AutoRestoreConfig();
    }

    /** False until a config has been applied, so a bad file at startup falls back to the defaults. */
    private static boolean applied = false;

    private static volatile List<String> problems = List.of();

    /** Mistakes found the last time the file was loaded. Everything else in the file still applies. */
    public static List<String> getProblems() {
        return problems;
    }

    /**
     * Load the config file and apply it. Safe to call again at runtime.
     * A file that cannot be read or parsed is left untouched: the settings already in use are
     * kept, or the defaults are used if nothing has been loaded yet.
     * Settings missing from the file are added to it, and capital letters in their names don't matter. Names the mod doesn't know are reported and
     * left in the file, so a misspelled setting can be found and corrected.
     *
     * @return true if the file was loaded (or created)
     */
    public static boolean load() {
        ConfigData data;
        List<String> found = new ArrayList<>();
        try {
            Files.createDirectories(CONFIG_FILE.getParent());

            if (Files.exists(CONFIG_FILE)) {
                JsonElement json = JsonParser.parseString(Files.readString(CONFIG_FILE));
                if (!json.isJsonObject()) {
                    throw new JsonParseException(json.isJsonNull() ? "file is empty" : "file is not a list of settings in { }");
                }
                JsonObject file = json.getAsJsonObject();
                JsonObject defaults = GSON.toJsonTree(new ConfigData()).getAsJsonObject();
                JsonObject complete = withDefaults(file, defaults);
                data = GSON.fromJson(check(complete, defaults, found), ConfigData.class);
                if (!complete.equals(file)) {
                    save(complete);
                }
            } else {
                data = new ConfigData();
                Files.writeString(CONFIG_FILE, GSON.toJson(data));
                LOGGER.info("Created default config file");
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Failed to load {}, using {}: {}", CONFIG_FILE,
                applied ? "the settings already loaded" : "default settings", e.getMessage());
            if (!applied) {
                apply(new ConfigData());
            }
            problems = List.of();
            return false;
        }
        apply(data);
        problems = List.copyOf(found);
        for (String problem : problems) {
            LOGGER.warn("westeroscraft-essentials.json: {}", problem);
        }
        return true;
    }

    /** The file's settings in the usual order, with missing ones added and unknown ones kept at the end. */
    private static JsonObject withDefaults(JsonObject original, JsonObject defaults) {
        JsonObject file = ConfigCheck.ignoreCase(original, defaults.keySet());
        JsonObject result = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
            JsonElement value = file.get(entry.getKey());
            if (value == null || value.isJsonNull()) {
                value = entry.getValue();
            } else if (value.isJsonObject() && entry.getValue().isJsonObject()) {
                value = withDefaults(value.getAsJsonObject(), entry.getValue().getAsJsonObject());
            }
            result.add(entry.getKey(), value);
        }
        for (Map.Entry<String, JsonElement> entry : file.entrySet()) {
            if (!defaults.has(entry.getKey())) result.add(entry.getKey(), entry.getValue());
        }
        return result;
    }

    /** Report mistakes, and return the settings with any unusable true/false value replaced by its default. */
    private static JsonObject check(JsonObject complete, JsonObject defaults, List<String> problems) {
        // Groups of settings inside the file, such as autoRestore and rankTeams
        List<String> groups = defaults.keySet().stream().filter(name -> defaults.get(name).isJsonObject()).toList();
        Map<String, String> inGroup = new LinkedHashMap<>();
        for (String group : groups) {
            defaults.getAsJsonObject(group).keySet().forEach(name -> inGroup.putIfAbsent(name, "inside " + group));
        }
        ConfigCheck.findUnknown(complete, "", defaults.keySet(), inGroup, problems);

        JsonObject usable = complete.deepCopy();
        checkBooleans(usable, defaults, "", problems);
        for (String group : groups) {
            if (!usable.get(group).isJsonObject()) continue;
            Map<String, String> atTop = new LinkedHashMap<>();
            defaults.keySet().forEach(name -> atTop.put(name, "outside " + group));
            JsonObject settings = usable.getAsJsonObject(group);
            JsonObject groupDefaults = defaults.getAsJsonObject(group);
            ConfigCheck.findUnknown(settings, " in " + group, groupDefaults.keySet(), atTop, problems);
            checkBooleans(settings, groupDefaults, " in " + group, problems);
        }
        return usable;
    }

    private static void checkBooleans(JsonObject settings, JsonObject defaults, String where, List<String> problems) {
        for (Map.Entry<String, JsonElement> entry : defaults.entrySet()) {
            JsonElement value = settings.get(entry.getKey());
            if (ConfigCheck.isBoolean(entry.getValue()) && !ConfigCheck.isBoolean(value)) {
                problems.add("\"" + entry.getKey() + "\"" + where + " must be true or false, not " + value
                    + ", so the default (" + entry.getValue() + ") is used");
                settings.add(entry.getKey(), entry.getValue());
            }
        }
    }

    private static void apply(ConfigData data) {
        disableRandomTicks = data.disableRandomTicks;
        disableCoralDeath = data.disableCoralDeath;
        disableEggHatching = data.disableEggHatching;
        disableIceMelt = data.disableIceMelt;
        disableSnowMelt = data.disableSnowMelt;
        snowLayerSurviveAny = data.snowLayerSurviveAny;
        doPreventLeafDecay = data.doPreventLeafDecay;
        disableCropGrowth = data.disableCropGrowth;
        cropSurviveAny = data.cropSurviveAny;
        disableBambooSpread = data.disableBambooSpread;
        bambooSurviveAny = data.bambooSurviveAny;
        disableCactusGrowth = data.disableCactusGrowth;
        cactusSurviveAny = data.cactusSurviveAny;
        disableFallingBlocks = data.disableFallingBlocks;
        disableFarmStomping = data.disableFarmStomping;
        disableHunger = data.disableHunger;
        disablePlantGrowFade = data.disablePlantGrowFade;
        blockHangingItemChanges = data.blockHangingItemChanges;
        disableTNTExplode = data.disableTNTExplode;
        disableNetherWartGrowFade = data.disableNetherWartGrowFade;
        disableStemGrowFade = data.disableStemGrowFade;
        disableSugarCaneGrowFade = data.disableSugarCaneGrowFade;
        sugarCaneSurviveAny = data.sugarCaneSurviveAny;
        disableVineGrowFade = data.disableVineGrowFade;
        vineSurviveAny = data.vineSurviveAny;
        disableDripstoneTransfer = data.disableDripstoneTransfer;
        disableGrassSpread = data.disableGrassSpread;
        disableFluidTicking = data.disableFluidTicking;
        blockWitherSpawn = data.blockWitherSpawn;
        disableMushroomGrowFade = data.disableMushroomGrowFade;
        mushroomSurviveAny = data.mushroomSurviveAny;
        disableSaplingGrowth = data.disableSaplingGrowth;
        disableSweetBerryGrowth = data.disableSweetBerryGrowth;
        disableCocoaGrowth = data.disableCocoaGrowth;
        disableChorusGrowth = data.disableChorusGrowth;
        disablePitcherCropGrowth = data.disablePitcherCropGrowth;
        disableItemDrops = data.disableItemDrops;
        forceAdventureMode = data.forceAdventureMode;
        protectFromAdventurePlayers = data.protectFromAdventurePlayers;
        rankTeams = data.rankTeams == null ? new RankTeamsConfig() : data.rankTeams;
        mentionPing = data.mentionPing;
        autoRestore = sanitize(data.autoRestore);
        LOGGER.info("Loaded config: disableRandomTicks={}, disableCoralDeath={}, disableEggHatching={}, disableIceMelt={}, disableSnowMelt={}, snowLayerSurviveAny={}, doPreventLeafDecay={}, disableCropGrowth={}, cropSurviveAny={}, disableBambooSpread={}, bambooSurviveAny={}, disableGrassSpread={}, disableFluidTicking={}, blockWitherSpawn={}, disableMushroomGrowFade={}, mushroomSurviveAny={}, forceAdventureMode={}, protectFromAdventurePlayers={}",
            disableRandomTicks, disableCoralDeath, disableEggHatching, disableIceMelt, disableSnowMelt, snowLayerSurviveAny, doPreventLeafDecay, disableCropGrowth, cropSurviveAny, disableBambooSpread, bambooSurviveAny, disableGrassSpread, disableFluidTicking, blockWitherSpawn, disableMushroomGrowFade, mushroomSurviveAny, forceAdventureMode, protectFromAdventurePlayers);
        LOGGER.info("AutoRestore config: enabled={}, delaySeconds={}, permission={}",
            autoRestore.enabled, autoRestore.delaySeconds, autoRestore.permission);
        if (autoRestore.enabled && !autoRestore.allDoors && !autoRestore.allGates && !autoRestore.allTrapDoors
                && autoRestore.doors.isEmpty() && autoRestore.gates.isEmpty() && autoRestore.trapDoors.isEmpty()) {
            LOGGER.warn("autoRestore is enabled but no blocks are selected, so it does nothing. Set allDoors, allGates or allTrapDoors to true, or list block IDs.");
        }
        applied = true;
    }

    /** Replace anything explicitly set to null in the file with its default. */
    private static AutoRestoreConfig sanitize(AutoRestoreConfig config) {
        if (config == null) return new AutoRestoreConfig();
        if (config.permission == null) config.permission = new AutoRestoreConfig().permission;
        if (config.doors == null) config.doors = new ArrayList<>();
        if (config.gates == null) config.gates = new ArrayList<>();
        if (config.trapDoors == null) config.trapDoors = new ArrayList<>();
        return config;
    }

    private static void save(JsonObject data) {
        try {
            String json = GSON.toJson(data);
            Files.writeString(CONFIG_FILE, json);
            LOGGER.info("Updated the config file with missing settings or corrected names");
        } catch (IOException e) {
            LOGGER.error("Failed to save config", e);
        }
    }
}
