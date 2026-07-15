package westeroscraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class WesterosCraftConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_FILE = Path.of("config/westeros-essentials/westeroscraft-essentials.json");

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

    public static void load() {
        try {
            Files.createDirectories(CONFIG_FILE.getParent());

            ConfigData data;
            if (Files.exists(CONFIG_FILE)) {
                String json = Files.readString(CONFIG_FILE);
                data = GSON.fromJson(json, ConfigData.class);
                save(data);
            } else {
                data = new ConfigData();
                Files.writeString(CONFIG_FILE, GSON.toJson(data));
                LOGGER.info("Created default config file");
            }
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
            if (data.autoRestore != null) {
                autoRestore = data.autoRestore;
            }
            LOGGER.info("Loaded config: disableIceMelt={}, disableSnowMelt={}, snowLayerSurviveAny={}, doPreventLeafDecay={}, disableCropGrowth={}, cropSurviveAny={}, disableBambooSpread={}, bambooSurviveAny={}, disableGrassSpread={}, disableFluidTicking={}, blockWitherSpawn={}, disableMushroomGrowFade={}, mushroomSurviveAny={}, forceAdventureMode={}",
                disableIceMelt, disableSnowMelt, snowLayerSurviveAny, doPreventLeafDecay, disableCropGrowth, cropSurviveAny, disableBambooSpread, bambooSurviveAny, disableGrassSpread, disableFluidTicking, blockWitherSpawn, disableMushroomGrowFade, mushroomSurviveAny, forceAdventureMode);
            LOGGER.info("AutoRestore config: enabled={}, delaySeconds={}, permission={}",
                autoRestore.enabled, autoRestore.delaySeconds, autoRestore.permission);
        } catch (IOException e) {
            LOGGER.error("Failed to load config", e);
        }
    }

    private static void save(ConfigData data) {
        try {
            String json = GSON.toJson(data);
            Files.writeString(CONFIG_FILE, json);
            LOGGER.info("Updated config file with current defaults");
        } catch (IOException e) {
            LOGGER.error("Failed to save config", e);
        }
    }
}
