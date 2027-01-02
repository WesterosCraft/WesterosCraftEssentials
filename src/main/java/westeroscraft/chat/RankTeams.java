package westeroscraft.chat;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import westeroscraft.LuckPermsIntegration;
import westeroscraft.config.WesterosCraftConfig;

import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Puts each online player in a scoreboard team for their LuckPerms rank, so name tags show the rank badge
 * and the player list sorts by rank (the client sorts players by team name).
 * Team names are "wcr" + (9999 - group weight) + "_" + group, so higher ranks sort first.
 * The badge is the group's "badge" meta value, drawn in the font named by rankTeams.badgeFont.
 * Players already in a team that isn't one of ours are left alone.
 */
public final class RankTeams {
    private static final String PREFIX = "wcr";
    private static final Pattern TEAM_NAME = Pattern.compile(PREFIX + "\\d{4,}_.+");
    private static int ticks = 0;

    private RankTeams() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks % 40 != 0) return;
            if (WesterosCraftConfig.rankTeams.enabled) {
                update(server);
            } else {
                removeAll(server);
            }
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (WesterosCraftConfig.rankTeams.enabled) server.execute(() -> update(server));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Scoreboard sb = server.getScoreboard();
            String name = handler.getPlayer().getScoreboardName();
            PlayerTeam team = sb.getPlayersTeam(name);
            if (team != null && team.getName().startsWith(PREFIX)) sb.removePlayerFromTeam(name, team);
        });
    }

    /** Takes the badges away again after rankTeams is switched off with /wce reload. */
    private static void removeAll(MinecraftServer server) {
        Scoreboard sb = server.getScoreboard();
        for (PlayerTeam team : new ArrayList<>(sb.getPlayerTeams())) {
            if (TEAM_NAME.matcher(team.getName()).matches()) sb.removePlayerTeam(team);
        }
    }

    public static void update(MinecraftServer server) {
        if (!LuckPermsIntegration.isAvailable()) return;
        Scoreboard sb = server.getScoreboard();
        WesterosCraftConfig.RankTeamsConfig cfg = WesterosCraftConfig.rankTeams;
        ChatFormatting color = ChatFormatting.getByName(cfg.nameColor);
        ResourceLocation font = ResourceLocation.tryParse(cfg.badgeFont);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String member = player.getScoreboardName();
            PlayerTeam current = sb.getPlayersTeam(member);
            if (current != null && !current.getName().startsWith(PREFIX)) continue;
            LuckPermsIntegration.Rank rank = LuckPermsIntegration.rank(player);
            if (rank == null) continue;
            String teamName = String.format(Locale.ROOT, "%s%04d_%s", PREFIX, Math.max(0, 9999 - rank.weight()), rank.group());
            PlayerTeam team = sb.getPlayerTeam(teamName);
            if (team == null) team = sb.addPlayerTeam(teamName);
            // On by default in Minecraft, which would show spectators and invisible players to their own rank
            if (team.canSeeFriendlyInvisibles()) team.setSeeFriendlyInvisibles(false);
            Component prefix = Component.empty();
            if (rank.badge() != null && !rank.badge().isEmpty()) {
                MutableComponent badge = Component.literal(rank.badge()).withStyle(Style.EMPTY.withColor(ChatFormatting.WHITE));
                if (font != null) badge = badge.withStyle(s -> s.withFont(font));
                prefix = Component.empty().append(badge).append(Component.literal(" ").withStyle(s -> s.withFont(Style.DEFAULT_FONT)));
            }
            if (!prefix.equals(team.getPlayerPrefix())) team.setPlayerPrefix(prefix);
            ChatFormatting want = color != null && color.isColor() ? color : ChatFormatting.RESET;
            if (team.getColor() != want) team.setColor(want);
            if (current != team) sb.addPlayerToTeam(member, team);
        }
        for (PlayerTeam team : new ArrayList<>(sb.getPlayerTeams())) {
            if (team.getName().startsWith(PREFIX) && team.getPlayers().isEmpty()) sb.removePlayerTeam(team);
        }
    }
}
