package com.starphone.mod.block;

import com.starphone.mod.StarPhoneMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registro central de blocos do mod (computadores, carregadores, etc.).
 */
public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(StarPhoneMod.MODID);

    public static final DeferredBlock<Block> LAPTOP = BLOCKS.registerBlock(
            "laptop",
            LaptopBlock::new,
            BlockBehaviour.Properties.of()
                    .strength(0.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
    );
}
