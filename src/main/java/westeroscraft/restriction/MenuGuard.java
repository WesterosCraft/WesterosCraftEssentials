package westeroscraft.restriction;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.Supplier;

/**
 * Remembers which block or entity a player is right-clicking, so that container_menu rules can
 * stop the menu itself from opening. Menus opened any other way, such as by a command, are not affected.
 */
public class MenuGuard {
    // Clicks are handled one at a time on the server thread
    private static ServerPlayer player;
    private static String targetId;

    public static <T> T whileClicking(ServerPlayer clicker, String id, Supplier<T> click) {
        ServerPlayer previousPlayer = player;
        String previousId = targetId;
        player = clicker;
        targetId = id;
        try {
            return click.get();
        } finally {
            player = previousPlayer;
            targetId = previousId;
        }
    }

    /** Called when a menu is about to open. Returns true if a rule denies it. */
    public static boolean denies(ServerPlayer opener) {
        return player == opener && targetId != null && ItemRestrictionManager.checkAndDenyMenu(opener, targetId);
    }
}
