package com.chigusa.jsnboss.network;

import com.chigusa.jsnboss.BossConstants;
import com.chigusa.jsnboss.dragon.AscendedDragon;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 終焉の祭壇の画面で「どちらを呼ぶか」を選んだときに、サーバーへ送る */
public record AltarSummonPayload(BlockPos pos, boolean ascended) implements CustomPacketPayload {
    public static final Type<AltarSummonPayload> TYPE = new Type<>(BossConstants.id("altar_summon"));
    public static final StreamCodec<ByteBuf, AltarSummonPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, AltarSummonPayload::pos,
            ByteBufCodecs.BOOL, AltarSummonPayload::ascended,
            AltarSummonPayload::new);
    public static final int CRYSTALS = 4;

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, AltarSummonPayload::handle);
    }

    private static void handle(AltarSummonPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel sl)) return;
            if (p.distanceToSqr(msg.pos().getCenter()) > 8 * 8) return;
            boolean free = p.getAbilities().instabuild;
            if (!free && p.getInventory().countItem(Items.END_CRYSTAL) < CRYSTALS) {
                p.displayClientMessage(Component.translatable("message.jsnboss.altar_need_crystals", CRYSTALS).withStyle(ChatFormatting.RED), true);
                return;
            }
            String err = AscendedDragon.summon(sl, msg.ascended());
            if (err != null) {
                p.displayClientMessage(Component.translatable(err).withStyle(ChatFormatting.RED), true);
                return;
            }
            if (!free) take(p, CRYSTALS);
            sl.playSound(null, msg.pos(), SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 1.0F, msg.ascended() ? 0.6F : 1.0F);
            p.displayClientMessage(Component.translatable(msg.ascended() ? "message.jsnboss.altar_summon_ascended" : "message.jsnboss.altar_summon_normal")
                    .withStyle(msg.ascended() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA), true);
        });
    }

    private static void take(ServerPlayer p, int n) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && n > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(Items.END_CRYSTAL)) continue;
            int k = Math.min(n, s.getCount());
            s.shrink(k);
            n -= k;
        }
    }
}
