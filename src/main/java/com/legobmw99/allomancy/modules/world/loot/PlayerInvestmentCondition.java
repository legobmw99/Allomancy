package com.legobmw99.allomancy.modules.world.loot;

import com.legobmw99.allomancy.api.enums.Metal;
import com.legobmw99.allomancy.modules.powers.data.AllomancerAttachment;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jspecify.annotations.Nullable;

public record PlayerInvestmentCondition(Metal power) implements LootItemCondition {

    public static final MapCodec<PlayerInvestmentCondition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(Metal.CODEC.fieldOf("power").forGetter(PlayerInvestmentCondition::power))
            .apply(instance, PlayerInvestmentCondition::new));


    @Override
    public boolean test(LootContext lootContext) {
        if (lootContext.getOptional(LootContextParams.THIS_ENTITY) instanceof Player player) {
            return AllomancerAttachment.get(player).hasPower(this.power);
        }
        if (lootContext.getOptional(LootContextParams.ATTACKING_ENTITY) instanceof Player player) {
            return AllomancerAttachment.get(player).hasPower(this.power);
        }

        return false;
    }

    @Override
    public MapCodec<? extends LootItemCondition> codec() {
        return CODEC;
    }

    @Override
    public @Nullable Boolean constantValue(ConstantConditionEvaluationContext constantConditionEvaluationContext) {
        return null;
    }

    @Override
    public void validate(ValidationContext validationContext) {

    }

    public static class Builder implements LootItemCondition.Builder {
        private final Metal metal;

        public Builder(Metal metal) {
            this.metal = metal;
        }

        public PlayerInvestmentCondition build() {
            return new PlayerInvestmentCondition(this.metal);
        }
    }
}
