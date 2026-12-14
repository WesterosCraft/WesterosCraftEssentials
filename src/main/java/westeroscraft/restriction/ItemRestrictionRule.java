package westeroscraft.restriction;

import java.util.ArrayList;
import java.util.List;

/**
 * One rule entry in item-restrictions.json.
 * A rule can restrict items (by ID), specific blocks (by ID), or anything that opens a
 * container menu — mix and match as needed. All three are optional; a rule needs at
 * least one of items, blocks, or container_menu = true to be valid.
 * It must also say who it denies, with denied_groups or denied_permissions.
 */
public class ItemRestrictionRule {
    /**
     * Optional short name, used in log messages and in the LuckPerms permission that exempts a
     * player from this rule only: wcessentials.restrictions.bypass.&lt;name&gt;
     */
    public String name;

    /** Item IDs this rule applies to (e.g. "minecraft:flint_and_steel"). Prefix with "!" for regex. */
    public List<String> items = new ArrayList<>();

    /**
     * Block IDs this rule applies to on right-click (e.g. "minecraft:lever").
     * Prefix with "!" for regex. Fires regardless of what the player is holding, except when
     * sneaking to place something against the block. Only evaluated for "interact" mode.
     */
    public List<String> blocks = new ArrayList<>();

    /**
     * If true, this rule stops menus opening when the player right-clicks a block (chest, furnace,
     * ender chest, crafting table, etc.) or a container entity (chest minecart, chest boat, etc.).
     * Only evaluated for "interact" mode.
     */
    public boolean container_menu = false;

    /**
     * Block or entity IDs exempt from this container_menu rule (e.g. allow chests while blocking
     * every other container). Prefix with "!" for regex. Only meaningful when container_menu = true.
     */
    public List<String> container_menu_except = new ArrayList<>();

    /**
     * Interaction modes to restrict: "use" (right-click in air/on entity), "interact" (right-click
     * on block), "right_click" (both of those), "attack" (left-click entity), or "all".
     */
    public List<String> modes = new ArrayList<>(List.of("all"));

    /**
     * LuckPerms group names that are denied. Use "*" to deny all players.
     * Checked after the allowed lists, which always win. Null when missing from the file, so a
     * forgotten entry is reported instead of denying everyone.
     */
    public List<String> denied_groups;

    /** LuckPerms permissions whose holders are denied. */
    public List<String> denied_permissions;

    /**
     * LuckPerms group names that are exempt from this restriction.
     * If a player is in any of these groups they are always allowed, regardless of who is denied.
     */
    public List<String> allowed_groups = new ArrayList<>();

    /** LuckPerms permissions whose holders are exempt from this restriction. */
    public List<String> allowed_permissions = new ArrayList<>();

    /** Message shown above the hotbar when the action is denied. */
    public String message = "You cannot use this item.";
}
