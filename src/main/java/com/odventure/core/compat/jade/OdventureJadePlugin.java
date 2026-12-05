package com.odventure.core.compat.jade;

import com.odventure.core.OdventureCore;
import com.odventure.core.block.MedalBlock;
import com.odventure.core.block.TrophyBaseBlock;
import com.odventure.core.block.entity.MedalBlockEntity;
import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.Identifiers;
import snownee.jade.api.ITooltip;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

/** Optional Jade integration: shows the displayed content (via the item model) and the custom name. */
@WailaPlugin(OdventureCore.MODID)
public class OdventureJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        OdventureBlockProvider provider = new OdventureBlockProvider();
        registration.registerBlockComponent(provider, TrophyBaseBlock.class);
        registration.registerBlockComponent(provider, MedalBlock.class);
        registration.registerBlockIcon(provider, TrophyBaseBlock.class);
        registration.registerBlockIcon(provider, MedalBlock.class);
    }

    static final class OdventureBlockProvider implements IBlockComponentProvider {
        private static final ResourceLocation UID = new ResourceLocation(OdventureCore.MODID, "display_name");

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            String name = customName(accessor);
            if (name != null && !name.isEmpty()) {
                tooltip.remove(Identifiers.CORE_OBJECT_NAME);
                tooltip.add(0, Component.literal(name));
            }
        }

        @Override
        public IElement getIcon(BlockAccessor accessor, IPluginConfig config, IElement currentIcon) {
            // Carry the block entity data so the item's custom renderer draws the stored content
            // (creature / item / block), i.e. exactly what the trophy/medal actually displays.
            ItemStack stack = new ItemStack(accessor.getBlock().asItem());
            BlockEntity be = accessor.getBlockEntity();
            CompoundTag data = new CompoundTag();
            boolean hasData = false;
            if (be instanceof TrophyBaseBlockEntity trophy) {
                trophy.getData().save(data);
                hasData = true;
            } else if (be instanceof MedalBlockEntity medal) {
                medal.getData().save(data);
                hasData = true;
            }
            if (hasData && !data.isEmpty()) {
                stack.addTagElement("BlockEntityTag", data);
            }
            return IElementHelper.get().item(stack);
        }

        private String customName(BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be instanceof TrophyBaseBlockEntity trophy) {
                return trophy.getData().isNameLocked() ? trophy.getData().getCustomName() : null;
            }
            if (be instanceof MedalBlockEntity medal) {
                return medal.getData().isNameLocked() ? medal.getData().getCustomName() : null;
            }
            return null;
        }
    }
}
