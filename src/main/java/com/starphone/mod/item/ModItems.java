package com.starphone.mod.item;

import com.starphone.mod.StarPhoneMod;
import com.starphone.mod.block.ModBlocks;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registro central de itens do mod. Para adicionar um novo item no futuro
 * (um segundo modelo de celular, um carregador, etc.), basta copiar uma das
 * linhas abaixo e trocar o nome/classe.
 */
public class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(StarPhoneMod.MODID);

    public static final DeferredItem<Item> STAR_PHONE = ITEMS.registerItem(
            "star_phone",
            StarPhoneItem::new,
            new Item.Properties().stacksTo(1)
    );

    // Item do notebook: ao usar, coloca o bloco do notebook no chao.
    public static final DeferredItem<BlockItem> LAPTOP = ITEMS.registerSimpleBlockItem(
            "laptop",
            ModBlocks.LAPTOP,
            new Item.Properties()
    );
}
