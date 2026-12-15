package com.starphone.mod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bloco do notebook. Pode ser colocado no chao ou em cima de outros blocos e
 * fica virado na direcao do jogador. Por enquanto nao tem funcao; o clique
 * direito para abrir o Star-OS entra numa proxima versao.
 */
public class LaptopBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<LaptopBlock> CODEC = simpleCodec(LaptopBlock::new);

    // Caixa de colisao baixinha (2 pixels de altura), parecida com o modelo.
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 2, 15);

    public LaptopBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
