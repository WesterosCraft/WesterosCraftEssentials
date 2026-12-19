package westeroscraft.web;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.types.InheritanceNode;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Applies a website rank to a player's LuckPerms groups. Only the groups
 * named in website.json's rankGroups are touched; any other group a player
 * has, set by hand in game, is left alone.
 */
public final class RankSync {
    private RankSync() {
    }

    public static CompletableFuture<Void> apply(UUID uuid, String rank, Map<String, String> rankGroups) {
        LuckPerms luckPerms = LuckPermsProvider.get();
        String target = rankGroups.get(rank);
        return luckPerms.getUserManager().modifyUser(uuid, user -> {
            for (String group : rankGroups.values()) {
                if (!group.equals(target)) user.data().remove(InheritanceNode.builder(group).build());
            }
            if (target != null) user.data().add(InheritanceNode.builder(target).build());
        });
    }
}
