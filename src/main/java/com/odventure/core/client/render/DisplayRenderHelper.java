package com.odventure.core.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.odventure.core.data.TrophyData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class DisplayRenderHelper {

    public static void renderTrophyContent(TrophyData data, Level level, PoseStack pose,
                                           MultiBufferSource buffer, int light, int overlay, Object cacheKey) {
        if (data.getContentType() == TrophyData.ContentType.NONE || data.getContentId() == null) return;
        switch (data.getContentType()) {
            case BLOCK -> renderBlock(data, pose, buffer, light, overlay);
            case ITEM -> renderItem(data, level, pose, buffer, light, overlay);
            case ENTITY -> renderEntity(data, level, pose, buffer, light, cacheKey);
            default -> {}
        }
    }

    private static void renderBlock(TrophyData data, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Block block = BuiltInRegistries.BLOCK.get(data.getContentId());
        if (block == null) return;
        BlockState state = block.defaultBlockState();
        float s = 0.6f;
        pose.pushPose();
        pose.scale(s, s, s);
        pose.translate(-0.5, 0.0, -0.5);
        Minecraft.getInstance().getBlockRenderer()
                .renderSingleBlock(state, pose, buffer, light, overlay);
        pose.popPose();
    }

    private static void renderItem(TrophyData data, Level level, PoseStack pose, MultiBufferSource buffer, int light, int overlay) {
        Item item = BuiltInRegistries.ITEM.get(data.getContentId());
        if (item == null) return;
        ItemStack stack = new ItemStack(item);
        if (data.getContentNbt() != null) {
            stack.setTag(data.getContentNbt().copy());
        }
        float s = 0.6f;
        pose.pushPose();
        pose.translate(0.0, 0.35, 0.0);
        pose.scale(s, s, s);
        Minecraft.getInstance().getItemRenderer().renderStatic(
                stack, ItemDisplayContext.FIXED, light, overlay,
                pose, buffer, level, 0);
        pose.popPose();
    }

    private static void renderEntity(TrophyData data, Level level, PoseStack pose, MultiBufferSource buffer, int light, Object cacheKey) {
        try {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(data.getContentId());
            if (type == null || FakeEntityCache.isBlacklisted(type)) return;
            Entity entity = FakeEntityCache.get(level, type, cacheKey);
            if (entity == null) return;

            if (data.getContentNbt() != null) {
                try {
                    entity.load(data.getContentNbt().copy());
                } catch (Exception ignored) {
                }
            }

            entity.tickCount = 0;
            entity.xOld = entity.getX();
            entity.yOld = entity.getY();
            entity.zOld = entity.getZ();
            entity.setYRot(0f);
            entity.setXRot(0f);
            if (entity instanceof LivingEntity living) {
                living.yBodyRot = 0f;
                living.yBodyRotO = 0f;
                living.yHeadRot = 0f;
                living.yHeadRotO = 0f;
                living.walkAnimation.setSpeed(0f);
                living.walkAnimation.update(0f, 0f);
                living.attackAnim = 0f;
                living.oAttackAnim = 0f;
                living.hurtTime = 0;
            }

            // Normalize against the ADULT bounding box. A baby's own box is smaller, so using it would
            // scale the baby back up to adult size (only the head looked bigger). Against adult size the
            // baby keeps the vanilla proportion and renders smaller.
            float[] adult = FakeEntityCache.adultSize(level, type);
            float target = 0.8f;
            float scale = target / Math.max(adult[0], adult[1]);

            pose.pushPose();
            pose.scale(scale, scale, scale);
            pose.mulPose(Axis.YP.rotationDegrees(180f));

            EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
            dispatcher.setRenderShadow(false);
            dispatcher.render(entity, 0, 0, 0, 0f, 0f, pose, buffer, light);
            dispatcher.setRenderShadow(true);
            pose.popPose();
        } catch (Exception ignored) {
        }
    }
}
