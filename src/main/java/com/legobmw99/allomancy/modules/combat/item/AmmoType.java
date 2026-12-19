package com.legobmw99.allomancy.modules.combat.item;

import com.legobmw99.allomancy.Allomancy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;

import java.util.Locale;

public enum AmmoType implements StringRepresentable {
    HEAVY(5.0F, 2.25F, 2.5F),
    MAGIC(5.5F, 4.0F, 1.0F),
    LIGHT(4.0F, 4.0F, 1.0F);

    final float damage;
    final float velocity;
    final float inaccuracy;
    public final ResourceKey<DamageType> type;

    @SuppressWarnings("SameParameterValue")
    AmmoType(float damage, float velocity, float inaccuracy) {
        this.damage = damage;
        this.velocity = velocity;
        this.inaccuracy = inaccuracy;
        this.type = ResourceKey.create(Registries.DAMAGE_TYPE, Allomancy.id(this.getSerializedName() + "_coin"));
    }

    public static AmmoType fromItem(Item itemIn) {
        return switch (BuiltInRegistries.ITEM.getKey(itemIn).getPath()) {
            case "iron_nugget", "steel_nugget", "bronze_nugget", "copper_nugget", "nickel_nugget" -> HEAVY;
            case "bendalloy_nugget", "nicrosil_nugget", "electrum_nugget", "platinum_nugget" -> MAGIC;
            default -> LIGHT;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
