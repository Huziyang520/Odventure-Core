package com.odventure.core.network;

import com.odventure.core.block.entity.TrophyBaseBlockEntity;
import com.odventure.core.data.TrophyData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/** Cycles a common integer/byte variant field of the displayed entity's NBT. */
public class VariantSwitchPacket {
    private static final List<String> INT_KEYS = List.of(
            "Variant", "variant", "Color", "color", "Type", "type", "Pattern", "pattern", "Coat", "coat");

    private final BlockPos pos;
    private final int direction;

    public VariantSwitchPacket(BlockPos pos, int direction) {
        this.pos = pos;
        this.direction = direction;
    }

    public static void encode(VariantSwitchPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.direction);
    }

    public static VariantSwitchPacket decode(FriendlyByteBuf buf) {
        return new VariantSwitchPacket(buf.readBlockPos(), buf.readVarInt());
    }

    public static void handle(VariantSwitchPacket msg, Supplier<NetworkEvent.Context> ctx) {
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

            CompoundTag tag = d.getContentNbt() != null ? d.getContentNbt().copy() : entity.saveWithoutId(new CompoundTag());

            boolean changed = false;
            for (String key : INT_KEYS) {
                if (!tag.contains(key)) continue;
                int v;
                if (tag.getTagType(key) == 99) {           // numeric tag (byte/short/int/etc.)
                    v = tag.getInt(key);
                    int next = ((v + msg.direction) % 16 + 16) % 16;
                    tag.putInt(key, next);
                    changed = true;
                    break;
                }
            }
            if (!changed) return;
            d.setContentNbt(tag);
            trophy.setData(d);
        });
        ctx.get().setPacketHandled(true);
    }
}
