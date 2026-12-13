package westeroscraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import westeroscraft.config.WesterosCraftConfig;
import westeroscraft.restriction.ItemRestrictionManager;

public class WceReloadCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("wce")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload")
                    .executes(context -> {
                        boolean configOk = WesterosCraftConfig.load();
                        boolean rulesOk = ItemRestrictionManager.reload();
                        if (configOk && rulesOk) {
                            context.getSource().sendSuccess(
                                () -> Component.literal("[WCE] Config and item restriction rules reloaded."),
                                true
                            );
                            return 1;
                        }
                        if (!configOk) {
                            context.getSource().sendFailure(Component.literal(
                                "[WCE] westeroscraft-essentials.json is invalid, kept the previous settings. See the server log."));
                        }
                        if (!rulesOk) {
                            context.getSource().sendFailure(Component.literal(
                                "[WCE] item-restrictions.json is invalid, kept the previous rules. See the server log."));
                        }
                        return 0;
                    })
                )
        );
    }
}
