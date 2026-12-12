package com.legobmw99.allomancy.modules.world.block;

import com.legobmw99.allomancy.modules.world.WorldSetup;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import org.jspecify.annotations.Nullable;

public class LerasiumFluid extends BaseFlowingFluid {

    public LerasiumFluid() {
        super(Fluid.Properties.of().fogType(FogType.ATMOSPHERIC).explosionResistance(100).fallDistanceMultiplier(0),
              WorldSetup.LIQUID_LERASIUM);
    }


    @Override
    protected void spread(ServerLevel level, BlockPos pos, BlockState blockState, FluidState fluidState) {

    }

    @Override
    protected int getSlopeFindDistance(LevelReader level) {
        return 0;
    }

    @Override
    protected boolean canBeReplacedWith(FluidState state,
                                        BlockGetter level,
                                        BlockPos pos,
                                        FluidState other,
                                        Direction direction) {
        return false;
    }


    @Override
    public int getTickDelay(LevelReader level) {
        return 0;
    }

    @Override
    protected boolean isRandomlyTicking() {
        return false;
    }

    @Override
    public boolean canDrownIn(LivingEntity entity) {
        return false;
    }

    @Override
    public boolean supportsBoating(AbstractBoat boat) {
        return false;
    }

    @Override
    public boolean move(LivingEntity entity, Vec3 movementVector, double gravity) {

        // based on LivingEntity#travelInWater
        boolean isFalling = entity.getDeltaMovement().y <= 0.0;
        double oldY = entity.getY();

        float slowDown = entity.isSprinting() ? 0.9F : 0.8F;
        float speed = 0.02F;
        float waterWalker = (float) entity.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (!entity.onGround()) {
            waterWalker *= 0.5F;
        }

        if (waterWalker > 0.0F) {
            slowDown += (0.54600006F - slowDown) * waterWalker;
            speed += (entity.getSpeed() - speed) * waterWalker;
        }

        if (entity.hasEffect(MobEffects.DOLPHINS_GRACE)) {
            slowDown = 0.96F;
        }

        speed *= (float) entity.getAttributeValue(net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED);
        entity.moveRelative(speed, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 movement = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.onClimbable()) {
            movement = new Vec3(movement.x, 0.2, movement.z);
        }

        movement = movement.multiply(slowDown, 0.8F, slowDown);
        entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(gravity, isFalling, movement));
        Vec3 movement2 = entity.getDeltaMovement();
        if (entity.horizontalCollision &&
            entity.isFree(movement2.x, movement2.y + 0.6F - entity.getY() + oldY, movement2.z)) {
            entity.setDeltaMovement(movement2.x, 0.3F, movement2.z);
        }

        return true;
    }

    @Override
    public int getLightEmission() {
        return 14;
    }

    @Override
    protected boolean canConvertToSource(ServerLevel level) {
        return false;
    }

    @Override
    protected int getDropOff(LevelReader worldIn) {
        return 8;
    }

    @Override
    public Rarity getRarity() {
        return Rarity.EPIC;
    }

    @Override
    public @Nullable PathType getBlockPathType(FluidState state,
                                               BlockGetter level,
                                               BlockPos pos,
                                               @Nullable Mob mob,
                                               boolean canFluidLog) {
        return PathType.LAVA;
    }

    @Override
    public boolean canHydrate(FluidState state, BlockGetter getter, BlockState source, BlockPos sourcePos) {
        return false;
    }
}
