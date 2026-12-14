package westeroscraft.restriction;

import net.fabricmc.loader.api.FabricLoader;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import westeroscraft.LuckPermsIntegration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Core manager for item and block interaction restrictions.
 *
 * Rules are loaded from config/westeros-essentials/item-restrictions.json once the server has started
 * (so every mod's items exist and can be checked) and again on reload. The first rule in the file that
 * matches and applies to the player is the one used.
 *
 * LuckPerms is a soft dependency — if absent, only wildcard ("*") denied_groups rules apply.
 */
public class ItemRestrictionManager {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");

    public static final String MODE_USE = "use";
    public static final String MODE_INTERACT = "interact";
    public static final String MODE_ATTACK = "attack";
    private static final String MODE_RIGHT_CLICK = "right_click";
    private static final String MODE_ALL = "all";

    /** Holders are exempt from every rule. With ".&lt;rule name&gt;" appended, from that rule only. */
    public static final String BYPASS_PERMISSION = "wcessentials.restrictions.bypass";

    /** IDs that begin with "!" are treated as regex patterns. */
    private static final String PATTERN_PREFIX = "!";
    private static final String EVERYONE = "*";

    /** Matches registry IDs against a list of exact IDs and regex patterns. */
    private record IdMatcher(Set<String> exact, List<Pattern> patterns) {
        boolean matches(String id) {
            if (exact.contains(id)) return true;
            for (Pattern pattern : patterns) {
                if (pattern.matcher(id).matches()) return true;
            }
            return false;
        }
    }

    private record CompiledRule(ItemRestrictionRule rule, String bypassPermission, Set<String> modes,
                                IdMatcher items, IdMatcher blocks, IdMatcher containerMenuExcept) {}

    /** Result of a reload. Problems are things an admin should fix; the rest of the file still applies. */
    public record LoadResult(boolean loaded, int activeRules, List<String> problems) {}

    // Immutable list in a volatile field so a reload swaps all rules atomically
    private static volatile List<CompiledRule> rules = List.of();

    /**
     * Load the rules from disk and report any mistakes in them.
     * If the file is invalid the rules already in use are kept.
     */
    public static LoadResult reload() {
        ItemRestrictionConfig config = ItemRestrictionConfig.load();
        if (config == null) {
            LOGGER.error("item-restrictions.json is invalid; the {} rule(s) already in use are unchanged", rules.size());
            return new LoadResult(false, rules.size(), List.of());
        }

        List<String> problems = new ArrayList<>(config.unknownNames);
        List<CompiledRule> compiled = new ArrayList<>();
        for (int i = 0; i < config.rules.size(); i++) {
            CompiledRule rule = compile(config.rules.get(i), i + 1, problems);
            if (rule != null) compiled.add(rule);
        }

        rules = List.copyOf(compiled);
        for (String problem : problems) {
            LOGGER.warn("item-restrictions.json: {}", problem);
        }
        LOGGER.info("Item restrictions loaded: {} active rule(s), {} problem(s)", compiled.size(), problems.size());
        return new LoadResult(true, compiled.size(), List.copyOf(problems));
    }

    // ---- compiling and checking rules ----

    /** Returns the rule ready for matching, or null if it is inactive or unusable. */
    private static CompiledRule compile(ItemRestrictionRule rule, int number, List<String> problems) {
        boolean named = rule.name != null && !rule.name.isBlank();
        String label = named ? "rule " + number + " (" + rule.name + ")" : "rule " + number;

        boolean hasItems = !isEmpty(rule.items);
        boolean hasBlocks = !isEmpty(rule.blocks);
        if (!hasItems && !hasBlocks && !rule.container_menu) {
            problems.add(label + " skipped: it has no items, blocks or container_menu");
            return null;
        }
        if (rule.denied_groups == null && rule.denied_permissions == null) {
            problems.add(label + " skipped: add denied_groups or denied_permissions (use \"*\" in denied_groups to deny everyone)");
            return null;
        }

        Set<String> modes = compileModes(rule.modes, label, problems);
        if (modes.isEmpty()) {
            problems.add(label + " skipped: it has no valid modes");
            return null;
        }
        if ((hasBlocks || rule.container_menu) && !modes.contains(MODE_INTERACT)) {
            problems.add(label + ": blocks and container_menu need the \"interact\" mode, so they do nothing here");
        }

        IdMatcher items = compileIds(rule.items, label, "items", problems, BuiltInRegistries.ITEM);
        IdMatcher blocks = compileIds(rule.blocks, label, "blocks", problems, BuiltInRegistries.BLOCK);
        IdMatcher except = compileIds(rule.container_menu_except, label, "container_menu_except", problems,
            BuiltInRegistries.BLOCK, BuiltInRegistries.ENTITY_TYPE);
        checkLuckPerms(rule, label, problems);

        // Denying nobody is how a rule is switched off, so it isn't a mistake
        if (isEmpty(rule.denied_groups) && isEmpty(rule.denied_permissions)) return null;

        String bypass = named
            ? BYPASS_PERMISSION + "." + rule.name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "-")
            : null;
        return new CompiledRule(rule, bypass, modes, items, blocks, except);
    }

    private static Set<String> compileModes(List<String> modes, String label, List<String> problems) {
        Set<String> result = new HashSet<>();
        for (String mode : isEmpty(modes) ? List.of(MODE_ALL) : modes) {
            switch (mode.trim().toLowerCase(Locale.ROOT)) {
                case MODE_USE -> result.add(MODE_USE);
                case MODE_INTERACT -> result.add(MODE_INTERACT);
                case MODE_ATTACK -> result.add(MODE_ATTACK);
                case MODE_RIGHT_CLICK -> result.addAll(List.of(MODE_USE, MODE_INTERACT));
                case MODE_ALL -> result.addAll(List.of(MODE_USE, MODE_INTERACT, MODE_ATTACK));
                default -> problems.add(label + ": unknown mode \"" + mode
                    + "\" (expected use, interact, right_click, attack or all)");
            }
        }
        return result;
    }

    private static IdMatcher compileIds(List<String> ids, String label, String field, List<String> problems,
                                        Registry<?>... registries) {
        Set<String> exact = new HashSet<>();
        List<Pattern> patterns = new ArrayList<>();
        for (String id : ids == null ? List.<String>of() : ids) {
            if (id.startsWith(PATTERN_PREFIX)) {
                try {
                    Pattern pattern = Pattern.compile(id.substring(PATTERN_PREFIX.length()));
                    patterns.add(pattern);
                    if (!matchesAny(pattern, registries)) {
                        problems.add(label + ": \"" + id + "\" in " + field + " matches nothing");
                    }
                } catch (PatternSyntaxException e) {
                    problems.add(label + ": \"" + id + "\" in " + field + " is not a valid pattern: " + e.getDescription());
                }
                continue;
            }
            // Like vanilla commands, a missing namespace means "minecraft:"
            ResourceLocation location = ResourceLocation.tryParse(id.trim());
            if (location == null || !isRegistered(location, registries)) {
                problems.add(label + ": \"" + id + "\" in " + field + " does not exist" + hint(location, field));
            }
            if (location != null) exact.add(location.toString());
        }
        return new IdMatcher(exact, patterns);
    }

    private static boolean isRegistered(ResourceLocation id, Registry<?>... registries) {
        for (Registry<?> registry : registries) {
            if (registry.containsKey(id)) return true;
        }
        return false;
    }

    private static boolean matchesAny(Pattern pattern, Registry<?>... registries) {
        for (Registry<?> registry : registries) {
            for (ResourceLocation id : registry.keySet()) {
                if (pattern.matcher(id.toString()).matches()) return true;
            }
        }
        return false;
    }

    private static String hint(ResourceLocation id, String field) {
        if (id == null) return "";
        if (field.equals("items") && BuiltInRegistries.BLOCK.containsKey(id)) return " (it is a block without an item)";
        if (field.equals("blocks") && BuiltInRegistries.ITEM.containsKey(id)) return " (it is an item, not a block)";
        return "";
    }

    private static void checkLuckPerms(ItemRestrictionRule rule, String label, List<String> problems) {
        List<String> groups = new ArrayList<>();
        if (rule.denied_groups != null) groups.addAll(rule.denied_groups);
        if (rule.allowed_groups != null) groups.addAll(rule.allowed_groups);
        groups.removeIf(group -> group.equals(EVERYONE));

        if (!FabricLoader.getInstance().isModLoaded("luckperms")) {
            if (!groups.isEmpty() || !isEmpty(rule.denied_permissions) || !isEmpty(rule.allowed_permissions)) {
                problems.add(label + ": LuckPerms is not installed, so its groups and permissions are ignored");
            }
            return;
        }
        try {
            LuckPerms luckPerms = LuckPermsProvider.get();
            for (String group : groups) {
                if (luckPerms.getGroupManager().getGroup(group) == null) {
                    problems.add(label + ": LuckPerms has no group \"" + group + "\"");
                }
            }
        } catch (IllegalStateException e) {
            LOGGER.warn("LuckPerms is not ready, so the groups in {} were not checked", label);
        }
    }

    private static boolean isEmpty(List<String> list) {
        return list == null || list.isEmpty();
    }

    // ---- checks used by the mixins ----

    /** True if the player may not use this item in this mode. Does not tell the player. */
    public static boolean isItemDenied(ServerPlayer player, ItemStack stack, String mode) {
        return findItemRule(player, stack, mode) != null;
    }

    /** Like {@link #isItemDenied}, but also tells the player why. */
    public static boolean checkAndDenyItem(ServerPlayer player, ItemStack stack, String mode) {
        return deny(player, findItemRule(player, stack, mode));
    }

    /** Checks the "blocks" lists for a right-clicked block, and tells the player if denied. */
    public static boolean checkAndDenyBlock(ServerPlayer player, String blockId) {
        for (CompiledRule rule : rules) {
            if (rule.modes().contains(MODE_INTERACT) && rule.blocks().matches(blockId) && appliesTo(player, rule)) {
                return deny(player, rule);
            }
        }
        return false;
    }

    /** Checks container_menu rules for a block or entity about to open a menu, and tells the player if denied. */
    public static boolean checkAndDenyMenu(ServerPlayer player, String targetId) {
        for (CompiledRule rule : rules) {
            if (rule.rule().container_menu && rule.modes().contains(MODE_INTERACT)
                    && !rule.containerMenuExcept().matches(targetId) && appliesTo(player, rule)) {
                return deny(player, rule);
            }
        }
        return false;
    }

    private static CompiledRule findItemRule(ServerPlayer player, ItemStack stack, String mode) {
        if (stack.isEmpty()) return null;
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        for (CompiledRule rule : rules) {
            if (rule.modes().contains(mode) && rule.items().matches(itemId) && appliesTo(player, rule)) {
                return rule;
            }
        }
        return null;
    }

    private static boolean deny(ServerPlayer player, CompiledRule rule) {
        if (rule == null) return false;
        String message = rule.rule().message != null ? rule.rule().message : "You cannot do that.";
        // true = above the hotbar, so repeated clicks don't fill the chat
        player.displayClientMessage(Component.literal(message), true);
        // The client already assumed the click worked and may have used up the item
        player.containerMenu.sendAllDataToRemote();
        return true;
    }

    /** Whether a rule restricts this player. Being allowed always wins over being denied. */
    private static boolean appliesTo(ServerPlayer player, CompiledRule compiled) {
        ItemRestrictionRule rule = compiled.rule();
        if (LuckPermsIntegration.hasPermissionStrict(player, BYPASS_PERMISSION)) return false;
        if (compiled.bypassPermission() != null
                && LuckPermsIntegration.hasPermissionStrict(player, compiled.bypassPermission())) return false;
        if (isInAnyGroup(player, rule.allowed_groups) || hasAnyPermission(player, rule.allowed_permissions)) return false;

        // Wildcard — deny everyone regardless of LuckPerms
        if (rule.denied_groups != null && rule.denied_groups.contains(EVERYONE)) return true;
        return isInAnyGroup(player, rule.denied_groups) || hasAnyPermission(player, rule.denied_permissions);
    }

    private static boolean hasAnyPermission(ServerPlayer player, List<String> permissions) {
        if (isEmpty(permissions)) return false;
        for (String permission : permissions) {
            if (LuckPermsIntegration.hasPermissionStrict(player, permission)) return true;
        }
        return false;
    }

    /**
     * Returns true if the player belongs to any of the named LuckPerms groups, directly or inherited
     * (checked non-contextually so world/server context does not interfere).
     * Returns false if LuckPerms is not installed or the player's data is not cached.
     */
    private static boolean isInAnyGroup(ServerPlayer player, List<String> groups) {
        if (isEmpty(groups)) return false;
        if (!FabricLoader.getInstance().isModLoaded("luckperms")) return false;
        try {
            User user = LuckPermsProvider.get().getUserManager().getUser(player.getUUID());
            if (user == null) return false;
            return user.getInheritedGroups(QueryOptions.nonContextual())
                    .stream()
                    .anyMatch(g -> groups.stream().anyMatch(g.getName()::equalsIgnoreCase));
        } catch (Exception e) {
            LOGGER.warn("LuckPerms group check failed for {}: {}", player.getGameProfile().getName(), e.getMessage());
            return false;
        }
    }
}
