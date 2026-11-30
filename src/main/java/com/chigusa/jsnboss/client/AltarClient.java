package com.chigusa.jsnboss.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** 祭壇の画面を開く（クライアントだけ） */
public final class AltarClient {
    private AltarClient() {}

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new AltarScreen(pos));
    }
}
