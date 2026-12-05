package com.odventure.core.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import com.odventure.core.data.TrophyData;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

public class TrophyBaseRenderer implements BlockEntityRenderer<TrophyBaseBlockEntity> {
    private static final float BASE_TOP = 0.25f;

    public TrophyBaseRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TrophyBaseBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int light, int overlay) {
        Level level = be.getLevel();
        if (level == null) return;
        TrophyData data = be.getData();

        if (data.getContentType() == TrophyData.ContentType.NONE || data.getContentId() == null) return;

        float yRot = facingToDegrees(be.getBlockState().getValue(HorizontalDirectionalBlock.FACING)) + data.getDisplayYaw();
        // Blocks and entities face north by default here, items (FIXED context) face south.
        if (data.getContentType() == TrophyData.ContentType.ITEM) {
            yRot += 180f;
        }
        float ds = data.getDisplayScale() <= 0 ? 1f : data.getDisplayScale();

        pose.pushPose();
        pose.translate(0.5, BASE_TOP + data.getDisplayY(), 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(yRot));
        pose.scale(ds, ds, ds);
        DisplayRenderHelper.renderTrophyContent(data, level, pose, buffer, light, overlay, be.getBlockPos());
        pose.popPose();
    }

    private float facingToDegrees(Direction facing) {
        return switch (facing) {
            case NORTH -> 0f;
            case EAST -> 270f;
            case SOUTH -> 180f;
            case WEST -> 90f;
            default -> 0f;
        };
    }
}
