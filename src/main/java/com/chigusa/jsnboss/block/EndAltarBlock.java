package com.chigusa.jsnboss.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;

/**
 * 終焉の祭壇。エンドで右クリックすると、どちらのドラゴンを呼ぶか選ぶ画面が開く。
 * 「いつものエンダードラゴン」か「五つ首の終焉竜（強化版）」。呼ぶときにエンドクリスタルを4つ使う。
 */
public class EndAltarBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public EndAltarBlock(Properties props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) com.chigusa.jsnboss.client.AltarClient.open(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        for (int i = 0; i < 2; i++) {
            level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5 + (r.nextDouble() - 0.5), pos.getY() + 0.8 + r.nextDouble() * 0.5,
                    pos.getZ() + 0.5 + (r.nextDouble() - 0.5), 0, 0.1, 0);
        }
        if (r.nextInt(4) == 0)
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.03, 0);
    }
}
