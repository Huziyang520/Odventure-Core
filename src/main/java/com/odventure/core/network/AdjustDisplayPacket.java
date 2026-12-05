package com.odventure.core.network;

import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import com.odventure.core.data.TrophyData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Carries the trophy's full data NBT. The NBT box on the client is the single source of truth, so the
 * server re-loads display params, name and content NBT straight from it. The displayed content identity
 * (type + id) is protected: it must match what the block already holds, so this screen can tune but never
 * swap or clear the displayed thing.
 */
public class AdjustDisplayPacket {
    private final BlockPos pos;
    private final String dataNbt;

    public AdjustDisplayPacket(BlockPos pos, String dataNbt) {
        this.pos = pos;
        this.dataNbt = dataNbt == null ? "" : dataNbt;
    }

    public static void encode(AdjustDisplayPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeUtf(msg.dataNbt, 262144);
    }

    public static AdjustDisplayPacket decode(FriendlyByteBuf buf) {
        return new AdjustDisplayPacket(buf.readBlockPos(), buf.readUtf(262144));
    }

    public static void handle(AdjustDisplayPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || !player.isCreative()) return;
            Level level = player.level();
            if (!level.isLoaded(msg.pos)) return;
            if (player.distanceToSqr(Vec3.atCenterOf(msg.pos)) > 64.0) return;

            BlockEntity be = level.getBlockEntity(msg.pos);
            if (!(be instanceof TrophyBaseBlockEntity trophy)) return;
            TrophyData existing = trophy.getData();
            if (!existing.isContentLocked()) return;

            CompoundTag tag;
            try {
                tag = TagParser.parseTag(msg.dataNbt);
            } catch (Exception e) {
                return;
            }
            TrophyData parsed = TrophyData.load(tag);

            // Never let this screen change which content is displayed.
            if (parsed.getContentType() != existing.getContentType()) return;
            if (existing.getContentId() == null || parsed.getContentId() == null
                    || !existing.getContentId().equals(parsed.getContentId())) return;

            existing.setDisplayScale(clamp(parsed.getDisplayScale(), 0.05f, 10f));
            existing.setDisplayYaw(parsed.getDisplayYaw() % 360f);
            existing.setDisplayY(clamp(parsed.getDisplayY(), -1f, 2f));
            existing.setCustomName(parsed.getCustomName());
            existing.setNameLocked(true);
            existing.setContentNbt(parsed.getContentNbt() != null ? parsed.getContentNbt().copy() : null);
            trophy.setData(existing);
        });
        ctx.get().setPacketHandled(true);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
