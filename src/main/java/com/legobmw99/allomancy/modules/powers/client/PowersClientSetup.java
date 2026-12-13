package com.legobmw99.allomancy.modules.powers.client;

import com.legobmw99.allomancy.Allomancy;
import com.legobmw99.allomancy.modules.powers.client.gui.MetalOverlay;
import com.legobmw99.allomancy.modules.powers.client.gui.MetalSelectScreen;
import com.legobmw99.allomancy.modules.powers.client.network.ClientPayloadHandler;
import com.legobmw99.allomancy.modules.powers.client.particle.SoundParticle;
import com.legobmw99.allomancy.modules.powers.client.particle.SoundParticleData;
import com.legobmw99.allomancy.modules.powers.client.util.Inputs;
import com.legobmw99.allomancy.modules.powers.client.util.LineRenderer;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class PowersClientSetup {
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, Allomancy.MODID);

    public static final DeferredHolder<ParticleType<?>, ? extends ParticleType<SoundParticleData>>
            SOUND_PARTICLE_TYPE =
            PARTICLES.register("sound_particle", () -> new ParticleType<SoundParticleData>(true) {

                @Override
                public MapCodec<SoundParticleData> codec() {
                    return SoundParticleData.CODEC;
                }

                @Override
                public StreamCodec<? super RegistryFriendlyByteBuf, SoundParticleData> streamCodec() {
                    return SoundParticleData.STREAM_CODEC;
                }
            });

    private static final DependentDeferredRegister.ParticleProviders PARTICLE_PROVIDERS =
            DependentDeferredRegister.createParticleProviders(Allomancy.MODID);

    private static final Supplier<ParticleProvider<SoundParticleData>> SOUND_PARTICLE_PROVIDER =
            PARTICLE_PROVIDERS.registerSpriteRegistration(SOUND_PARTICLE_TYPE, SoundParticle.Provider::new);


    private PowersClientSetup() {}

    public static void register(IEventBus bus) {
        PARTICLES.register(bus);
        PARTICLE_PROVIDERS.register(bus);

        bus.addListener(ClientPayloadHandler::registerClientPayloadHandlers);
        bus.addListener(MetalOverlay::registerGUI);
        bus.addListener(Inputs::registerKeyBinding);
        bus.addListener(LineRenderer::registerPipeline);
        bus.addListener(MetalSelectScreen.SelectionWheelRenderer::registerPipeline);
        bus.addListener(MetalSelectScreen.SelectionWheelRenderer::registerPiP);
    }
}
