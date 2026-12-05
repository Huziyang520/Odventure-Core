package com.odventure.core.item;

import com.odventure.core.client.ClientItemExtensions;
import com.odventure.core.data.MedalData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public class MedalItem extends BlockItem {
    public MedalItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(ClientItemExtensions.medal());
    }

    private boolean isFinished(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        return tag != null && (tag.getBoolean("ContentLocked") || tag.getBoolean("NameLocked")
                || tag.contains("EmbeddedItem"));
    }

    @Override
    public Component getName(ItemStack stack) {
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        if (tag != null) {
            MedalData named = MedalData.load(tag);
            if (named.isNameLocked() && !named.getCustomName().isEmpty()) {
                return Component.literal(named.getCustomName());
            }
        }
        if (isFinished(stack)) {
            return Component.translatable("item.odventure_core.medal.finished");
        }
        return Component.translatable("item.odventure_core.medal.empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (!isFinished(stack)) {
            super.appendHoverText(stack, level, tooltip, flag);
            return;
        }
        CompoundTag tag = stack.getTagElement("BlockEntityTag");
        MedalData data = tag != null ? MedalData.load(tag) : new MedalData();

        if (data.isContentLocked() && !data.getEmbeddedItem().isEmpty()) {
            tooltip.add(data.getEmbeddedItem().getHoverName().copy().withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
