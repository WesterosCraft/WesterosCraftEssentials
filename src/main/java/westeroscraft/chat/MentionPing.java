package westeroscraft.chat;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import westeroscraft.config.WesterosCraftConfig;

import java.util.Locale;
import java.util.regex.Pattern;

/** Plays a short sound to each online player whose name appears in a chat message (any capitals, whole word). */
public final class MentionPing {
    private MentionPing() {}

    public static void init() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            if (!WesterosCraftConfig.mentionPing) return;
            String text = message.signedContent().toLowerCase(Locale.ROOT);
            for (ServerPlayer player : sender.server.getPlayerList().getPlayers()) {
                if (player == sender) continue;
                String name = Pattern.quote(player.getGameProfile().getName().toLowerCase(Locale.ROOT));
                if (Pattern.compile("(^|[^a-z0-9_])@?" + name + "($|[^a-z0-9_])").matcher(text).find()) {
                    player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.6f, 1.2f);
                }
            }
        });
    }
}
