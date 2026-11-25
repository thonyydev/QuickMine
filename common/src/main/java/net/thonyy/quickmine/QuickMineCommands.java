package net.thonyy.quickmine;

import com.mojang.brigadier.context.CommandContext;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.network.QuickMineNetworking;

import java.util.List;

/**
 * /quickmine status (everyone) and /quickmine reload (operators).
 * Messages carry English fallbacks because players without the mod have no QuickMine translations.
 */
public final class QuickMineCommands {

    public static void register() {
        CommandRegistrationEvent.EVENT.register((dispatcher, registry, selection) -> dispatcher.register(
                Commands.literal("quickmine")
                        .executes(QuickMineCommands::status)
                        .then(Commands.literal("status").executes(QuickMineCommands::status))
                        .then(Commands.literal("reload")
                                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .executes(QuickMineCommands::reload))));
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!QuickMineConfig.load()) {
            source.sendFailure(Component.translatableWithFallback("command.quickmine.reload.failed",
                    "Could not reload quickmine.json; the previous settings were kept. Check the server log."));
            return 0;
        }
        // Players see the new limits in their preview right away, not on their next activation.
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            QuickMineNetworking.sendPreviewRules(player);
        }
        source.sendSuccess(() -> Component.translatableWithFallback("command.quickmine.reload.success",
                "QuickMine settings reloaded."), true);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        List<String> allowed = QuickMineConfig.getAllowedBlocks();
        Component blocks = allowed.isEmpty()
                ? Component.translatableWithFallback("command.quickmine.status.all_blocks", "all")
                : Component.literal(String.join(", ", allowed));
        context.getSource().sendSuccess(() -> Component.translatableWithFallback("command.quickmine.status",
                "QuickMine: up to %s blocks | protect tool: %s | require correct tool: %s | variants: %s"
                        + " | tree felling: %s | XP to player: %s | drops to inventory: %s"
                        + " | hunger per block: %s | allowed blocks: %s",
                QuickMineConfig.getMaxBlocks(),
                onOff(QuickMineConfig.isProtectTool()),
                onOff(QuickMineConfig.isRequireCorrectTool()),
                onOff(QuickMineConfig.isMatchVariants()),
                onOff(QuickMineConfig.isFellTrees()),
                onOff(QuickMineConfig.isCollectXp()),
                onOff(QuickMineConfig.isDropsToInventory()),
                QuickMineConfig.getExhaustionPerBlock(),
                blocks), false);
        return 1;
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value ? "options.on" : "options.off");
    }

    private QuickMineCommands() {
    }
}
