package com.legobmw99.allomancy.modules.combat.client;

import com.legobmw99.allomancy.Allomancy;
import com.legobmw99.allomancy.modules.combat.CombatSetup;
import com.legobmw99.allomancy.modules.combat.entity.ProjectileNuggetEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class CombatClientSetup {


    private static final DependentDeferredRegister.EntityRenderers ENTITY_RENDERERS =
            DependentDeferredRegister.createEntityRenderers(Allomancy.MODID);
    private static final DeferredHolder<EntityRendererProvider<?>, EntityRendererProvider<ProjectileNuggetEntity>>
            THROWN_ITEM_RENDERER =
            ENTITY_RENDERERS.registerRenderer(CombatSetup.NUGGET_PROJECTILE, ThrownItemRenderer::new);

    public static void register(IEventBus bus) {
        ENTITY_RENDERERS.register(bus);
    }


    private CombatClientSetup() {}
}
