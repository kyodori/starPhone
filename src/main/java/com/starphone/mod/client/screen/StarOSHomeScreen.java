package com.starphone.mod.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Tela inicial do Star-OS: desenha o "corpo" do celular, a barra de status
 * com a bateria, e uma grade de ícones de apps.
 *
 * Por enquanto a bateria é um valor fixo (100) e os apps só mostram uma
 * mensagem "em breve" quando clicados — isso é a Fase 1. Nas próximas fases
 * dá pra: guardar a carga real da bateria dentro do item, e trocar cada botão
 * por uma tela de app de verdade (calculadora funcionando, etc).
 */
public class StarOSHomeScreen extends Screen {

    private static final int PHONE_WIDTH = 140;
    private static final int PHONE_HEIGHT = 200;

    private final ItemStack phoneStack;
    private final int battery = 100; // placeholder fixo por enquanto

    private int phoneX;
    private int phoneY;

    public StarOSHomeScreen(ItemStack phoneStack) {
        super(Component.literal("Star-OS"));
        this.phoneStack = phoneStack;
    }

    @Override
    protected void init() {
        super.init();
        this.phoneX = (this.width - PHONE_WIDTH) / 2;
        this.phoneY = (this.height - PHONE_HEIGHT) / 2;

        String[] appNames = {"Ajustes", "Calculadora", "Mensagens", "Camera"};
        int cols = 2;
        int iconWidth = 54;
        int iconHeight = 20;
        int gapX = 8;
        int gapY = 10;
        int startX = phoneX + 16;
        int startY = phoneY + 34;

        for (int i = 0; i < appNames.length; i++) {
            String appName = appNames[i];
            int col = i % cols;
            int row = i / cols;
            int bx = startX + col * (iconWidth + gapX);
            int by = startY + row * (iconHeight + gapY);

            this.addRenderableWidget(Button.builder(Component.literal(appName), btn -> openApp(appName))
                    .bounds(bx, by, iconWidth, iconHeight)
                    .build());
        }
    }

    private void openApp(String appName) {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.displayClientMessage(
                    Component.literal("[Star-OS] Abrindo " + appName + "... (em breve)"), true);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);

        // Corpo do celular (moldura + "tela")
        graphics.fill(phoneX, phoneY, phoneX + PHONE_WIDTH, phoneY + PHONE_HEIGHT, 0xFF1A1A1A);
        graphics.fill(phoneX + 4, phoneY + 4, phoneX + PHONE_WIDTH - 4, phoneY + PHONE_HEIGHT - 4, 0xFF0D0D12);

        // Barra de status: nome do sistema + bateria
        graphics.drawString(this.font, "Star-OS", phoneX + 10, phoneY + 10, 0xFFFFFF, false);
        String batteryText = battery + "%";
        int batteryX = phoneX + PHONE_WIDTH - 10 - this.font.width(batteryText);
        graphics.drawString(this.font, batteryText, batteryX, phoneY + 10, 0x55FF55, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
