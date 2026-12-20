package westeroscraft.web;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.types.InheritanceNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Applies a website rank to a player's LuckPerms groups. Only the groups
 * named in website.json's rankGroups are touched; any other group a player
 * has, set by hand in game, is left alone.
 */
public final class RankSync {
    private static final Logger LOGGER = LoggerFactory.getLogger("westeroscraft-essentials");

    private RankSync() {
    }

    public static CompletableFuture<Void> apply(UUID uuid, String rank, Map<String, String> rankGroups) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        String mapped = rankGroups.get(rank);
        String target = mapped != null && luckPerms.getGroupManager().getGroup(mapped) == null ? null : mapped;
        if (mapped != null && target == null) {
            LOGGER.warn("[WCE] Rank {} maps to LuckPerms group {}, which doesn't exist. Create it or fix rankGroups in website.json. {} keeps no rank group for now.",
                rank, mapped, uuid);
        }
        return luckPerms.getUserManager().modifyUser(uuid, user -> {
            for (String group : rankGroups.values()) {
                if (!group.equals(target)) user.data().remove(InheritanceNode.builder(group).build());
            }
            if (target != null) user.data().add(InheritanceNode.builder(target).build());
        });
    }
}
