package com.chigusa.jsnboss.client;

import com.chigusa.jsnboss.network.AltarSummonPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** 終焉の祭壇：どちらのドラゴンを呼ぶか選ぶ画面 */
public class AltarScreen extends Screen {
    private final BlockPos pos;

    public AltarScreen(BlockPos pos) {
        super(Component.translatable("screen.jsnboss.altar.title"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        int cx = width / 2, y = height / 2 - 20;
        addRenderableWidget(Button.builder(Component.translatable("screen.jsnboss.altar.normal"), b -> send(false))
                .bounds(cx - 110, y, 220, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.jsnboss.altar.ascended").withStyle(ChatFormatting.LIGHT_PURPLE), b -> confirm())
                .bounds(cx - 110, y + 26, 220, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(cx - 50, y + 62, 100, 20).build());
    }

    private void confirm() {
        minecraft.setScreen(new ConfirmScreen(ok -> {
            if (ok) send(true);
            else minecraft.setScreen(this);
        }, Component.translatable("screen.jsnboss.altar.confirm_title").withStyle(ChatFormatting.LIGHT_PURPLE),
                Component.translatable("screen.jsnboss.altar.confirm_body")));
    }

    private void send(boolean ascended) {
        PacketDistributor.sendToServer(new AltarSummonPayload(pos, ascended));
        minecraft.setScreen(null);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - 62, 0xE8D0FF);
        g.drawCenteredString(font, Component.translatable("screen.jsnboss.altar.hint", AltarSummonPayload.CRYSTALS), width / 2, height / 2 - 44, 0xAAAAAA);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
