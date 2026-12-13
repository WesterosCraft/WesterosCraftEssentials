package westeroscraft.restriction;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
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

    /**
     * Load the rules file, creating it if missing.
     *
     * @return the rules, or null if the file exists but cannot be read or parsed
     */
    public static ItemRestrictionConfig load() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());

            if (Files.exists(CONFIG_PATH)) {
                String json = Files.readString(CONFIG_PATH);
                ItemRestrictionConfig config = GSON.fromJson(json, ItemRestrictionConfig.class);
                if (config == null) config = new ItemRestrictionConfig();
                if (config.rules == null) config.rules = new ArrayList<>();
                config.removeNulls();
                return config;
            } else {
                return createDefault();
            }
        } catch (IOException | JsonParseException e) {
            LOGGER.error("Failed to load item-restrictions.json: {}", e.getMessage());
            return null;
        }
    }

    /** Gson reads a trailing comma in a list as a null entry, so drop those. */
    private void removeNulls() {
        rules.removeIf(Objects::isNull);
        for (ItemRestrictionRule rule : rules) {
            if (rule.items != null) rule.items.removeIf(Objects::isNull);
            if (rule.blocks != null) rule.blocks.removeIf(Objects::isNull);
            if (rule.container_menu_except != null) rule.container_menu_except.removeIf(Objects::isNull);
            if (rule.modes != null) rule.modes.removeIf(Objects::isNull);
        }
    }

    private static ItemRestrictionConfig createDefault() {
        ItemRestrictionConfig config = new ItemRestrictionConfig();

        // Example: block specific items. Inactive until items are added.
        ItemRestrictionRule itemExample = new ItemRestrictionRule();
        itemExample.items = new ArrayList<>();   // empty — inactive until items are added
        itemExample.modes = new ArrayList<>(List.of("use", "interact"));
        itemExample.denied_groups = new ArrayList<>(List.of("default"));
        itemExample.allowed_groups = new ArrayList<>(List.of("moderator", "admin"));
        itemExample.message = "You don't have permission to use this item.";
        config.rules.add(itemExample);

        // Example: block guests from opening any container (chest, furnace, barrel, etc.)
        // EXCEPT chests, which stay openable. Set denied_groups to activate (e.g. ["default"]).
        ItemRestrictionRule containerExample = new ItemRestrictionRule();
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
