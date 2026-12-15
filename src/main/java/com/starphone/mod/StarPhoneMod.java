package com.starphone.mod;

import com.starphone.mod.block.ModBlocks;
import com.starphone.mod.item.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

/**
 * Classe principal do mod Star-OS.
 *
 * Se você já tem um mod criado com outro ID/pacote, não precisa usar esta
 * classe inteira: basta copiar o CONTEÚDO do construtor (o registro dos itens
 * e o listener da aba criativa) para dentro da sua classe principal já
 * existente, e trocar o MODID abaixo para o ID do seu mod.
 */
@Mod(StarPhoneMod.MODID)
public class StarPhoneMod {

    // Se o seu projeto já tem um modid diferente, troque aqui E no arquivo
    // src/main/resources/META-INF/neoforge.mods.toml (e mova as pastas de
    // assets/starphone para assets/<seu_modid>).
    public static final String MODID = "starphone";

    public StarPhoneMod(IEventBus modEventBus) {
        // Registra os itens do mod (o celular) no barramento de eventos.
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);

        // Adiciona o celular na aba criativa "Ferramentas e Utilitários".
        modEventBus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.STAR_PHONE);
            event.accept(ModItems.LAPTOP);
        }
    }
}
