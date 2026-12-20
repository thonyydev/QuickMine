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
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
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
                ? Component.translatableWithFallback("command.quickmine.status.all_blocks", "All")
                : Component.literal(String.join(", ", allowed));
        CommandSourceStack source = context.getSource();
        source.sendSuccess(() -> Component.literal("QuickMine:"), false);
        line(source, "max_blocks", "Max Blocks: %s", QuickMineConfig.getMaxBlocks());
        line(source, "protect_tool", "Protect Tool: %s", onOff(QuickMineConfig.isProtectTool()));
        line(source, "require_tool", "Require Correct Tool: %s", onOff(QuickMineConfig.isRequireCorrectTool()));
        line(source, "variants", "Mine Variants Together: %s", onOff(QuickMineConfig.isMatchVariants()));
        line(source, "trees", "Tree Felling: %s", onOff(QuickMineConfig.isFellTrees()));
        line(source, "saplings", "Replant Saplings: %s", onOff(QuickMineConfig.isReplantSaplings()));
        line(source, "crops", "Harvest Crops: %s", onOff(QuickMineConfig.isHarvestCrops()));
        line(source, "shapes", "Mining Shapes: %s", onOff(QuickMineConfig.isAllowShapes()));
        line(source, "xp", "XP to Player: %s", onOff(QuickMineConfig.isCollectXp()));
        line(source, "inventory", "Drops to Inventory: %s", onOff(QuickMineConfig.isDropsToInventory()));
        line(source, "hunger", "Hunger per Block: %s", QuickMineConfig.getExhaustionPerBlock());
        line(source, "allowed_blocks", "Allowed Blocks: %s", blocks);
        List<String> denied = QuickMineConfig.getDeniedBlocks();
        line(source, "denied_blocks", "Blocked Blocks: %s", denied.isEmpty()
                ? Component.translatableWithFallback("command.quickmine.status.no_blocks", "None")
                : Component.literal(String.join(", ", denied)));
        return 1;
    }

    private static void line(CommandSourceStack source, String key, String fallback, Object value) {
        source.sendSuccess(() -> Component.literal(" ")
                .append(Component.translatableWithFallback("command.quickmine.status." + key, fallback, value)), false);
    }

    private static Component onOff(boolean value) {
        return Component.translatable(value ? "options.on" : "options.off");
    }

    private QuickMineCommands() {
    }
}
