package com.starphone.mod.item;

import com.starphone.mod.client.ClientHandler;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * O item "celular". Por enquanto só abre a tela do Star-OS quando o jogador
 * usa o item (clique direito). No futuro é aqui que vamos ler/gravar a carga
 * da bateria guardada no próprio item.
 */
public class StarPhoneItem extends Item {

    public StarPhoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Só abrimos a tela no lado do cliente: no servidor não existe tela,
        // e tentar abrir uma lá derrubaria o servidor.
        if (level.isClientSide()) {
            ClientHandler.openStarOS(stack);
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
