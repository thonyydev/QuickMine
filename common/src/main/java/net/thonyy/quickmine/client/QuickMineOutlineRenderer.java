package net.thonyy.quickmine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.thonyy.quickmine.QuickMineScanner;
import net.thonyy.quickmine.QuickMinePlanner;
import net.thonyy.quickmine.config.QuickMineConfig;
import net.thonyy.quickmine.config.QuickMineClientConfig;
import net.thonyy.quickmine.network.QuickMinePreviewRules;

import java.util.ArrayList;
import java.util.List;

/** Shared client renderer. The loaders only supply their vanilla outline render hook. */
public final class QuickMineOutlineRenderer {
    private static QuickMinePreviewRules serverRules;
    private static ClientPacketListener rulesConnection;
    private static int previewCount;

    /** Reset before each frame, including frames with no block-outline event. */
    public static void beginFrame() {
        previewCount = 0;
    }

    public static int getPreviewCount() {
        return previewCount;
    }

    public static void receiveRules(QuickMinePreviewRules rules) {
        rulesConnection = Minecraft.getInstance().getConnection();
        serverRules = rules;
    }

    public static void clearServerRules() {
        beginFrame();
        serverRules = null;
        rulesConnection = null;
    }

    /** Integrated server shares this config. Remote servers must explicitly provide their rules; null until then. */
    public static QuickMinePreviewRules activeRules(Minecraft client) {
        return client.hasSingleplayerServer() ? QuickMinePreviewRules.current()
                : rulesConnection == client.getConnection() ? serverRules : null;
    }

    public static void render(PoseStack poses, MultiBufferSource buffers, Camera camera,
                              BlockPos target, boolean translucentPass) {
        Minecraft client = Minecraft.getInstance();
        if (!QuickMineClientConfig.showOutline() && !QuickMineClientConfig.showPreviewCount()) {
            return;
        }
        if (poses == null || buffers == null || client.level == null || client.player == null
                || client.gameMode == null || client.screen != null || client.options.hideGui
                || !client.isWindowActive() || !client.player.isAlive() || client.player.isSpectator()
                || camera.entity() != client.player || !KeyBindings.isActive()
                || (!QuickMineConfig.isToggleMode() && !KeyBindings.QUICKMINE_KEY.isDown())
                || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !hit.getBlockPos().equals(target)) {
            return;
        }

        var level = client.level;
        var player = client.player;
        var mode = client.gameMode.getPlayerMode();
        if (!level.isLoaded(target) || !level.getWorldBorder().isWithinBounds(target)) {
            return;
        }
        var targetState = level.getBlockState(target);
        if (targetState.isAir()
                || client.getModelManager().getBlockStateModelSet().get(targetState)
                        .hasMaterialFlag(BakedQuad.FLAG_TRANSLUCENT) != translucentPass) {
            return;
        }

        QuickMinePreviewRules rules = activeRules(client);
        if (rules == null) {
            return;
        }
        var budget = new PreviewToolBudget(player.getMainHandItem(), player.getAbilities().instabuild,
                rules.protectTool());
        // The server's planner, with the tool budget as stop rule. Leaves cleared by tree felling
        // and replanted crops or saplings are not previewed.
        QuickMinePlanner.Plan plan = QuickMinePlanner.plan(level, player, target, targetState, rules,
                QuickMineClientConfig.shape(), pos -> {
                    if (!QuickMineScanner.canAttemptBreak(player, level, pos, mode)) {
                        return false;
                    }
                    budget.acceptBlock(level.getBlockState(pos).getDestroySpeed(level, pos));
                    return true;
                }, budget::canContinue);
        if (plan == null) {
            return;
        }
        List<BlockPos> blocks = plan.blocks();

        // Share this scan with the HUD; never traverse a second time just to count blocks.
        previewCount = blocks.size();
        if (!QuickMineClientConfig.showOutline()) {
            return;
        }

        var outlines = new ArrayList<Outline>(blocks.size());
        CollisionContext collision = CollisionContext.of(camera.entity());
        for (BlockPos pos : blocks) {
            // Keep the original target outline untouched and avoid drawing it twice.
            if (!pos.equals(target)) {
                VoxelShape shape = level.getBlockState(pos).getShape(level, pos, collision);
                if (!shape.isEmpty()) {
                    outlines.add(new Outline(pos, shape));
                }
            }
        }
        if (outlines.isEmpty()) {
            return;
        }
        Vec3 eye = camera.position();
        boolean highContrast = client.options.highContrastBlockOutline().get();
        if (highContrast) {
            draw(outlines, poses, buffers.getBuffer(RenderTypes.secondaryBlockOutline()), eye, 0xFF000000, 7.0F);
        }
        draw(outlines, poses, buffers.getBuffer(RenderTypes.lines()), eye,
                QuickMineClientConfig.outlineColor(highContrast), client.getWindow().getAppropriateLineWidth());
        // The vanilla render pass owns buffer flushing, depth state and camera matrices.
    }

    // Line widths match vanilla: 7 for the high-contrast backing, the window's line width otherwise.
    private static void draw(List<Outline> outlines, PoseStack poses, VertexConsumer vertices, Vec3 eye, int color,
                             float lineWidth) {
        for (Outline outline : outlines) {
            BlockPos pos = outline.pos();
            ShapeRenderer.renderShape(poses, vertices, outline.shape(),
                    pos.getX() - eye.x, pos.getY() - eye.y, pos.getZ() - eye.z, color, lineWidth);
        }
    }

    private record Outline(BlockPos pos, VoxelShape shape) {
    }

    private QuickMineOutlineRenderer() {
    }
}
