package com.starphone.mod.client;

import com.starphone.mod.client.screen.StarOSHomeScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Ponte entre o item (que roda nos dois lados) e a tela (que só existe no
 * cliente). Mantemos essa classe separada do StarPhoneItem para o jogo nunca
 * tentar carregar classes de renderização no servidor dedicado.
 */
public class ClientHandler {

    public static void openStarOS(ItemStack phoneStack) {
        Minecraft.getInstance().setScreen(new StarOSHomeScreen(phoneStack));
    }
}
