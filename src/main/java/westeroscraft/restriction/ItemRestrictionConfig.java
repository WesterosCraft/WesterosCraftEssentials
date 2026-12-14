package westeroscraft.restriction;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import westeroscraft.config.ConfigCheck;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Root POJO for config/westeros-essentials/item-restrictions.json.
 * Loaded and reloaded by ItemRestrictionManager.
 */
public class ItemRestrictionConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = Path.of("config/westeros-essentials/item-restrictions.json");

    public List<ItemRestrictionRule> rules = new ArrayList<>();

    /** Names in the file that the mod doesn't know. */
    public transient List<String> unknownNames = new ArrayList<>();

    /**
     * Load the rules file, creating it if missing.
     *
     * @return the rules, or null if the file exists but cannot be read or parsed
     */
    public static ItemRestrictionConfig load() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());

            if (Files.exists(CONFIG_PATH)) {
                JsonElement json = ignoreCase(JsonParser.parseString(Files.readString(CONFIG_PATH)));
                ItemRestrictionConfig config = GSON.fromJson(json, ItemRestrictionConfig.class);
                if (config == null) config = new ItemRestrictionConfig();
                if (config.rules == null) config.rules = new ArrayList<>();
                config.removeNulls();
                config.unknownNames = findUnknownNames(json);
                return config;
            } else {
                return createDefault();
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Failed to load item-restrictions.json: {}", e.getMessage());
            return null;
        }
    }

    private static List<String> ruleFields() {
        return Arrays.stream(ItemRestrictionRule.class.getFields()).map(Field::getName).toList();
    }

    /** Capital letters in names don't matter. */
    private static JsonElement ignoreCase(JsonElement json) {
        if (!json.isJsonObject()) return json;
        JsonObject file = ConfigCheck.ignoreCase(json.getAsJsonObject(), List.of("rules"));
        if (file.get("rules") instanceof JsonArray rules) {
            JsonArray fixed = new JsonArray();
            for (JsonElement rule : rules) {
                fixed.add(rule.isJsonObject() ? ConfigCheck.ignoreCase(rule.getAsJsonObject(), ruleFields()) : rule);
            }
            file.add("rules", fixed);
        }
        return file;
    }

    private static List<String> findUnknownNames(JsonElement json) {
        List<String> problems = new ArrayList<>();
        if (!json.isJsonObject()) return problems;
        JsonObject file = json.getAsJsonObject();
        List<String> fields = ruleFields();
        Map<String, String> inRule = new HashMap<>();
        fields.forEach(field -> inRule.put(field, "inside a rule"));
        ConfigCheck.findUnknown(file, "", List.of("rules"), inRule, problems);

        if (file.get("rules") instanceof JsonArray rules) {
            int number = 0;
            for (JsonElement rule : rules) {
                if (!rule.isJsonObject()) continue;
                ConfigCheck.findUnknown(rule.getAsJsonObject(), " in rule " + ++number, fields, Map.of(), problems);
            }
        }
        return problems;
    }

    /** Gson reads a trailing comma in a list as a null entry, so drop those. */
    private void removeNulls() {
        rules.removeIf(Objects::isNull);
        for (ItemRestrictionRule rule : rules) {
            if (rule.items != null) rule.items.removeIf(Objects::isNull);
            if (rule.blocks != null) rule.blocks.removeIf(Objects::isNull);
            if (rule.container_menu_except != null) rule.container_menu_except.removeIf(Objects::isNull);
            if (rule.modes != null) rule.modes.removeIf(Objects::isNull);
            if (rule.denied_groups != null) rule.denied_groups.removeIf(Objects::isNull);
            if (rule.denied_permissions != null) rule.denied_permissions.removeIf(Objects::isNull);
            if (rule.allowed_groups != null) rule.allowed_groups.removeIf(Objects::isNull);
            if (rule.allowed_permissions != null) rule.allowed_permissions.removeIf(Objects::isNull);
        }
    }

    private static ItemRestrictionConfig createDefault() {
        ItemRestrictionConfig config = new ItemRestrictionConfig();

        // Example: block specific items. Set denied_groups to activate (e.g. ["default"]).
        ItemRestrictionRule itemExample = new ItemRestrictionRule();
        itemExample.name = "example-items";
        itemExample.items = new ArrayList<>(List.of("minecraft:flint_and_steel", "minecraft:lava_bucket"));
        itemExample.modes = new ArrayList<>(List.of("right_click"));
        itemExample.denied_groups = new ArrayList<>();  // empty — inactive until groups are added
        itemExample.message = "You don't have permission to use this item.";
        config.rules.add(itemExample);

        // Example: block guests from opening any container (chest, furnace, barrel, etc.)
        // EXCEPT chests, which stay openable. Set denied_groups to activate (e.g. ["default"]).
        ItemRestrictionRule containerExample = new ItemRestrictionRule();
        containerExample.name = "example-containers";
        containerExample.container_menu = true;
        containerExample.container_menu_except = new ArrayList<>(List.of("minecraft:chest", "minecraft:trapped_chest", "minecraft:ender_chest"));
        containerExample.modes = new ArrayList<>(List.of("interact"));
        containerExample.denied_groups = new ArrayList<>();  // empty — inactive until groups are added
        containerExample.allowed_groups = new ArrayList<>();
        containerExample.message = "Guests cannot open containers.";
        config.rules.add(containerExample);

        try {
            Files.writeString(CONFIG_PATH, GSON.toJson(config));
            LOGGER.info("Created default item-restrictions.json");
        } catch (IOException e) {
            LOGGER.error("Failed to write default item-restrictions.json", e);
        }
        return config;
    }
}
