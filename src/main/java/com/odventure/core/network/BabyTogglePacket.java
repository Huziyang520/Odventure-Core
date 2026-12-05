package com.odventure.core.network;

import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import com.odventure.core.data.TrophyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Toggles the displayed entity between adult and baby. Handles AgeableMob and IsBaby-based mobs. */
public class BabyTogglePacket {
    private final BlockPos pos;

    public BabyTogglePacket(BlockPos pos) {
        this.pos = pos;
    }

    public static void encode(BabyTogglePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
    }

    public static BabyTogglePacket decode(FriendlyByteBuf buf) {
        return new BabyTogglePacket(buf.readBlockPos());
    }

    public static void handle(BabyTogglePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isCreative()) return;
            Level level = player.level();
            if (!level.isLoaded(msg.pos)) return;
            if (player.distanceToSqr(Vec3.atCenterOf(msg.pos)) > 64.0) return;

            BlockEntity be = level.getBlockEntity(msg.pos);
            if (!(be instanceof TrophyBaseBlockEntity trophy)) return;
            TrophyData d = trophy.getData();
            if (d.getContentType() != TrophyData.ContentType.ENTITY || d.getContentId() == null) return;

            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(d.getContentId());
            Entity entity = type.create(level);
            if (entity == null) return;
            if (d.getContentNbt() != null) {
                try {
                    entity.load(d.getContentNbt().copy());
                } catch (Exception ignored) {
                }
            }

            CompoundTag tag;
            if (entity instanceof AgeableMob ageable) {
                ageable.setBaby(!ageable.isBaby());
                tag = entity.saveWithoutId(new CompoundTag());
            } else {
                // Mobs like the zombie carry their own "IsBaby" flag rather than being AgeableMob.
                CompoundTag src = d.getContentNbt() != null
                        ? d.getContentNbt().copy()
                        : entity.saveWithoutId(new CompoundTag());
                if (!src.contains("IsBaby")) {
                    src.putBoolean("IsBaby", false);
                }
                src.putBoolean("IsBaby", !src.getBoolean("IsBaby"));
                tag = src;
            }
            d.setContentNbt(tag);
            trophy.setData(d);
        });
        ctx.get().setPacketHandled(true);
    }
}
