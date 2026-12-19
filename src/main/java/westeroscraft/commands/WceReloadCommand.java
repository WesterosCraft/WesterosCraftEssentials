package westeroscraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import westeroscraft.config.WesterosCraftConfig;
import westeroscraft.restriction.ItemRestrictionManager;
import westeroscraft.web.WebLink;

import java.util.ArrayList;
import java.util.List;

public class WceReloadCommand {
    private static final int MAX_PROBLEMS_SHOWN = 8;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("wce")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("reload")
                    .executes(context -> {
                        boolean configOk = WesterosCraftConfig.load();
                        ItemRestrictionManager.LoadResult rules = ItemRestrictionManager.reload();
                        WebLink.start(context.getSource().getServer());
                        if (WebLink.current() == null) {
                            context.getSource().sendSuccess(
                                () -> Component.literal("[WCE] Website link is off: " + WebLink.offReason()), false);
                        }
                        List<String> problems = new ArrayList<>(WesterosCraftConfig.getProblems());
                        problems.addAll(rules.problems());
                        showProblems(context.getSource(), problems);
                        if (configOk && rules.loaded()) {
                            context.getSource().sendSuccess(
                                () -> Component.literal("[WCE] Config reloaded, " + rules.activeRules() + " item restriction rule(s) active."),
                                true
                            );
                            return 1;
                        }
                        if (!configOk) {
                            context.getSource().sendFailure(Component.literal(
                                "[WCE] westeroscraft-essentials.json is invalid, kept the previous settings. See the server log."));
                        }
                        if (!rules.loaded()) {
                            context.getSource().sendFailure(Component.literal(
                                "[WCE] item-restrictions.json is invalid, kept the previous rules. See the server log."));
                        }
                        return 0;
                    })
                )
        );
    }

    private static void showProblems(CommandSourceStack source, List<String> problems) {
        for (String problem : problems.subList(0, Math.min(problems.size(), MAX_PROBLEMS_SHOWN))) {
            source.sendFailure(Component.literal("[WCE] " + problem));
        }
        if (problems.size() > MAX_PROBLEMS_SHOWN) {
            source.sendFailure(Component.literal("[WCE] " + (problems.size() - MAX_PROBLEMS_SHOWN) + " more problem(s) are in the server log."));
        }
    }
}
