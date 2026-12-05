package com.odventure.core.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Matrix4f;

/**
 * Draws the floating name as depth-tested text with a shadow and no world-space backdrop,
 * so nearby blocks are never seen through a translucent plate.
 */
public class FloatingNameRenderer {
    public static void render(String text, float height, PoseStack pose,
                              MultiBufferSource buffer, int light) {
        if (text == null || text.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;

        pose.pushPose();
        pose.translate(0.5, height, 0.5);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025f, -0.025f, 0.025f);
        Matrix4f matrix = pose.last().pose();

        float x = -font.width(text) / 2.0f;
        font.drawInBatch(text, x, 0, 0xFFFFFFFF, true, matrix, buffer,
                Font.DisplayMode.NORMAL, 0, light);
        pose.popPose();
    }
}
