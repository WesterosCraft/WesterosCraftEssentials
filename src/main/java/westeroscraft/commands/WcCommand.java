package westeroscraft.commands;

import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import westeroscraft.LuckPermsIntegration;
import westeroscraft.web.WebLink;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * /wc verify CODE links the player's Minecraft name to their website account.
 * /wc web status and /wc web test are for operators.
 */
public class WcCommand {
    public static final String ADMIN_PERMISSION = "westeroscraft.web.admin";
    private static final String DASHBOARD = "https://westeroscraft.com/dashboard";

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("wc")
                .then(Commands.literal("verify")
                    .then(Commands.argument("code", StringArgumentType.greedyString())
                        .executes(WcCommand::verify)))
                .then(Commands.literal("web")
                    .requires(source -> source.hasPermission(2)
                        || (source.getEntity() instanceof ServerPlayer player
                            && LuckPermsIntegration.hasPermissionStrict(player, ADMIN_PERMISSION)))
                    .then(Commands.literal("status").executes(WcCommand::status))
                    .then(Commands.literal("test").executes(WcCommand::test)))
        );
    }

    private static int verify(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        WebLink link = WebLink.current();
        if (link == null) {
            context.getSource().sendFailure(Component.literal(
                "Linking in game isn't switched on yet. Ask for your name on the website instead."));
            return 0;
        }
        String code = StringArgumentType.getString(context, "code");
        UUID uuid = player.getUUID();
        String name = player.getGameProfile().getName();
        MinecraftServer server = context.getSource().getServer();

        CompletableFuture<JsonObject> reply = link.verify(uuid, name, code);
        CompletableFuture.delayedExecutor(1, TimeUnit.SECONDS).execute(() -> {
            if (!reply.isDone()) {
                server.execute(() -> tell(server, uuid, Component.literal("Checking with the website…").withStyle(ChatFormatting.GRAY)));
            }
        });
        reply.whenComplete((answer, error) -> server.execute(() -> {
            if (error != null) {
                tell(server, uuid, Component.literal("The website isn't answering. Try again in a minute.").withStyle(ChatFormatting.RED));
                return;
            }
            boolean ok = answer.has("ok") && answer.get("ok").getAsBoolean();
            String message = answer.has("message")
                ? answer.get("message").getAsString()
                : "Something went wrong. Try again in a minute.";
            MutableComponent line = Component.literal(message).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.RED);
            tell(server, uuid, line);
            if (ok) {
                tell(server, uuid, Component.literal("Open your dashboard: ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(DASHBOARD).withStyle(Style.EMPTY
                        .withColor(ChatFormatting.AQUA)
                        .withUnderlined(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, DASHBOARD)))));
            }
        }));
        return 1;
    }

    private static void tell(MinecraftServer server, UUID uuid, Component message) {
        ServerPlayer player = server.getPlayerList().getPlayer(uuid);
        if (player != null) player.sendSystemMessage(message);
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        WebLink link = WebLink.current();
        if (link == null) {
            context.getSource().sendFailure(Component.literal("[WCE] Website link is off: " + WebLink.offReason()));
            return 0;
        }
        for (String line : link.status()) {
            context.getSource().sendSuccess(() -> Component.literal("[WCE] " + line), false);
        }
        return 1;
    }

    private static int test(CommandContext<CommandSourceStack> context) {
        WebLink link = WebLink.current();
        if (link == null) {
            context.getSource().sendFailure(Component.literal("[WCE] Website link is off: " + WebLink.offReason()));
            return 0;
        }
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        link.test().whenComplete((answer, error) -> server.execute(() -> {
            if (error != null) {
                source.sendFailure(Component.literal("[WCE] " + WebLink.message(error)));
            } else {
                source.sendSuccess(() -> Component.literal("[WCE] The website accepted a signed message."), false);
            }
        }));
        return 1;
    }
}
