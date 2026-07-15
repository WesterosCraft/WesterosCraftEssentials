package westeroscraft.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import westeroscraft.LuckPermsIntegration;

public class HatCommand {
    public static final String PERMISSION = "westeroscraft.hat";

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            Commands.literal("hat")
                .requires(source -> source.hasPermission(2)
                    || (source.getEntity() instanceof ServerPlayer player
                        && LuckPermsIntegration.hasPermissionStrict(player, PERMISSION)))
                .executes(HatCommand::setHat)
        );
    }

    private static int setHat(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Inventory inventory = player.getInventory();
        ItemStack selected = inventory.getSelected();
        ItemStack head = inventory.getArmor(EquipmentSlot.HEAD.getIndex());

        if (EnchantmentHelper.has(head, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
            context.getSource().sendFailure(Component.literal("Your helmet is cursed and cannot be removed."));
            return 0;
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, head);
        inventory.armor.set(EquipmentSlot.HEAD.getIndex(), selected);
        context.getSource().sendSuccess(() -> Component.literal("Enjoy your new hat!"), false);
        return 1;
    }
}
