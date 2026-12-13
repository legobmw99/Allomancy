package com.legobmw99.allomancy.modules.powers.client;

import com.legobmw99.allomancy.Allomancy;
import com.legobmw99.allomancy.api.enums.Metal;
import com.legobmw99.allomancy.modules.consumables.item.component.FlakeStorage;
import com.legobmw99.allomancy.modules.powers.client.gui.MetalSelectScreen;
import com.legobmw99.allomancy.modules.powers.client.network.PowerRequests;
import com.legobmw99.allomancy.modules.powers.client.util.Inputs;
import com.legobmw99.allomancy.modules.powers.client.util.Sounds;
import com.legobmw99.allomancy.modules.powers.client.util.Tracking;
import com.legobmw99.allomancy.modules.powers.data.AllomancerAttachment;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.legobmw99.allomancy.modules.consumables.ConsumeSetup.FLAKE_STORAGE;

@EventBusSubscriber(modid = Allomancy.MODID, value = Dist.CLIENT)
public final class ClientEventHandler {
    private static final Tracking tracking = new Tracking();

    private static final int IRON_STEEL_LINE_COLOR = ARGB.colorFromFloat(0.6f, 0.0F, 0.6F, 1.0F);
    private static final int BRONZE_LINE_COLOR = ARGB.colorFromFloat(0.6f, 0.7F, 0.15F, 0.15F);
    private static final int GOLD_LINE_COLOR = ARGB.colorFromFloat(0.6f, 0.9F, 0.85F, 0.0F);
    private static final int ELECTRUM_LINE_COLOR = ARGB.colorFromFloat(0.6f, 0.7F, 0.8F, 0.2F);

    private ClientEventHandler() {}

    @SubscribeEvent
    public static void onClientTick(final ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        // Run once per tick, only if in game, and only if there is a player
        if (mc.isPaused() || mc.player == null || !mc.player.isAlive()) {
            return;
        }

        Player player = mc.player;
        var data = AllomancerAttachment.get(player);
        if (data.isUninvested()) {
            return;
        }
        // Duralumin makes you move much quicker and reach much further
        int dist_modifier = data.isEnhanced() ? 2 : 1;

        // Handle our input-based powers
        if (mc.options.keyAttack.isDown()) {
            // Ray trace 20 blocks (or 40 if enhanced)
            var trace = Inputs.getMouseOverExtended(20.0F * dist_modifier);
            PowerRequests.metallicPushPull(data, trace, Metal.IRON);
            PowerRequests.emotionPushPull(data, trace, Metal.ZINC);
        }

        if (mc.options.keyUse.isDown()) {
            // Ray trace 20 blocks (or 40 if enhanced)
            var trace = Inputs.getMouseOverExtended(20.0F * dist_modifier);
            PowerRequests.metallicPushPull(data, trace, Metal.STEEL);
            PowerRequests.emotionPushPull(data, trace, Metal.BRASS);
            PowerRequests.nicrosilEnhance(data, trace);
        }

        tracking.tick();
    }


    @SubscribeEvent
    public static void onKeyInput(final InputEvent.Key event) {
        if (event.getAction() == InputConstants.PRESS) {
            Inputs.acceptAllomancyKeybinds();
        }
    }

    @SubscribeEvent
    public static void onMouseInput(final InputEvent.MouseButton.Pre event) {
        if (event.getAction() == InputConstants.PRESS) {
            Inputs.acceptAllomancyKeybinds();
        }
    }

    private static final ContextKey<Pair<Vec3, Vec3>> ALLOMANCY_SOURCE = new ContextKey<>(Allomancy.id("source_ctx"));

    // TODO(valhalla): value
    private record Line(Vec3 target, int color, float width) {
    }

    private static final ContextKey<List<Line>> ALLOMANCY_LINES = new ContextKey<>(Allomancy.id("lines_ctx"));

    @SubscribeEvent
    public static void onExtractLevelRenderState(final ExtractLevelRenderStateEvent event) {
        Minecraft mc = Minecraft.getInstance();

        float partialTicks = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 source = event.getCamera().position();
        Vec3 offset = mc.player.getPosition(partialTicks);
        if (mc.options.getCameraType().isFirstPerson()) {
            // get a point slightly in front of the player
            offset = offset.add(mc.player.getViewVector(partialTicks));
        } else {
            // get the chest
            offset = offset.add(0, mc.player.getEyeHeight() / 3 * 2, 0);
        }

        event.getRenderState().setRenderData(ALLOMANCY_SOURCE, new Pair<>(source, offset));


        Player player = mc.player;
        if (player == null || !player.isAlive()) {
            event.getRenderState().setRenderData(ALLOMANCY_LINES, List.of());
            return;
        }
        var data = AllomancerAttachment.get(player);

        if (data.isUninvested()) {
            event.getRenderState().setRenderData(ALLOMANCY_LINES, List.of());
            return;
        }

        List<Line> metalLines = new ArrayList<>();

        /*********************************************
         * IRON AND STEEL LINES                      *
         *********************************************/
        if ((data.isBurning(Metal.IRON) || data.isBurning(Metal.STEEL))) {
            tracking.forEachMetallicEntity(
                    entity -> metalLines.add(new Line(entity.position(), IRON_STEEL_LINE_COLOR, 4.5f)));

            tracking.forEachMetalBlob(blob -> metalLines.add(new Line(blob.getCenter(), IRON_STEEL_LINE_COLOR,
                                                                      Math.clamp(0.3F + blob.size() * 0.4F, 0.5F,
                                                                                 7.5F))));
        }

        /*********************************************
         * BRONZE LINES                              *
         *********************************************/
        GlobalPos seeking = data.getSpecialSeekingLoc();
        if (seeking != null && player.level().dimension() == seeking.dimension()) {
            metalLines.add(new Line(Vec3.atCenterOf(seeking.pos()), BRONZE_LINE_COLOR, 7.0F));
        }
        if ((data.isBurning(Metal.BRONZE) && (data.isEnhanced() || !data.isBurning(Metal.COPPER)))) {
            tracking.forEachSeeked(
                    playerEntity -> metalLines.add(new Line(playerEntity.position(), BRONZE_LINE_COLOR, 5.0F)));
        }

        /*********************************************
         * GOLD AND ELECTRUM LINES                   *
         *********************************************/
        if (data.isBurning(Metal.GOLD)) {
            player.getLastDeathLocation().ifPresent(death -> {
                if (player.level().dimension() == death.dimension()) {
                    metalLines.add(new Line(Vec3.atCenterOf(death.pos()), GOLD_LINE_COLOR, 3.0F));
                }
            });
        }
        if (data.isBurning(Metal.ELECTRUM)) {
            GlobalPos spawn = data.getSpawnLoc();
            if (spawn == null) { // overworld, no spawn --> use world spawn
                var globalSpawn = player.level().getLevelData().getRespawnData().globalPos();

                if (player.level().dimension() == globalSpawn.dimension()) {
                    metalLines.add(new Line(Vec3.atCenterOf(globalSpawn.pos()), ELECTRUM_LINE_COLOR, 3.0F));
                }
            } else if (player.level().dimension() == spawn.dimension()) {
                metalLines.add(new Line(Vec3.atCenterOf(spawn.pos()), ELECTRUM_LINE_COLOR, 3.0F));
            }
        }

        event.getRenderState().setRenderData(ALLOMANCY_LINES, metalLines);
    }

    private static final RenderPipeline METAL_LINES = RenderPipelines.lines(new RenderPipelines.LinesParameters(
            new LineRenderPipelineVariant("translucent_on_top", new ColorTargetState(BlendFunction.TRANSLUCENT),
                                          new DepthStencilState(CompareOp.ALWAYS_PASS, false), false), null));
    private static final RenderSetup METAL_SETUP = RenderSetup.nonOitBuilder(METAL_LINES).createRenderSetup();
    private static final RenderType METAL_LINE_TYPE = RenderType.create("allomancy_metal", METAL_SETUP);

    @SubscribeEvent
    public static void onSubmitGeometry(final SubmitCustomGeometryEvent event) {
        var data = event.getLevelRenderState().getRenderDataOrThrow(ALLOMANCY_SOURCE);
        var camera = data.getFirst();
        var source = data.getSecond();


        List<Line> lines = event.getLevelRenderState().getRenderDataOrThrow(ALLOMANCY_LINES);


        // TODO(someday): also account for view bobbing, FOV
        //  See GameRenderer#bobView
        event.getPoseStack().pushPose();
        event
                .getSubmitNodeCollector()
                .submitCustomGeometry(event.getPoseStack(), METAL_LINE_TYPE, (pose, vertexconsumer) -> {

                    Vector3f src = source.subtract(camera).toVector3f();

                    for (var line : lines) {
                        Vector3f dest = line.target().subtract(camera).toVector3f();
                        Vector3f normal = new Vector3f(dest).sub(src).normalize();
                        vertexconsumer
                                .addVertex(pose, src)
                                .setColor(line.color())
                                .setNormal(pose, normal)
                                .setLineWidth(line.width());
                        vertexconsumer
                                .addVertex(pose, dest)
                                .setColor(line.color())
                                .setNormal(pose, normal)
                                .setLineWidth(line.width());
                    }
                });

        event.getPoseStack().popPose();
    }


    @SubscribeEvent
    public static void onFovCompute(final ComputeFovModifierEvent event) {
        var data = AllomancerAttachment.get(event.getPlayer());
        // tin and duralumin give a zoom effect
        if (data.isBurning(Metal.TIN) && data.isEnhanced()) {
            event.setNewFovModifier(0.2F);
        }
    }

    @SubscribeEvent
    public static void onSound(final PlaySoundEvent event) {

        Player player = Minecraft.getInstance().player;
        SoundInstance sound = event.getSound();
        if ((player == null) || (sound == null) || !player.isAlive()) {
            return;
        }
        var data = AllomancerAttachment.get(player);

        if (data.isBurning(Metal.TIN)) {
            Sounds.spawnParticleForSound(player, sound);
        }
    }

    /**
     * Used to enable movement while the MetalSelectScreen is open
     */
    @SubscribeEvent
    public static void updateInputEvent(final MovementInputUpdateEvent event) {
        if (Minecraft.getInstance().gui.screen() instanceof MetalSelectScreen) {
            Inputs.fakeMovement(event.getInput());
        }
    }

    @SubscribeEvent
    public static void onTooltip(final ItemTooltipEvent event) {
        FlakeStorage storage = event.getItemStack().get(FLAKE_STORAGE);
        if (storage != null) {
            List<Component> components = new ArrayList<>(16);
            storage.addToTooltip(event.getContext(), components::add, event.getFlags(),
                                 event.getItemStack().getComponents());
            int len = event.getToolTip().size();
            int insertLoc = event.getFlags().isAdvanced() ? len - 2 : len;
            event.getToolTip().addAll(insertLoc, components);
        }
    }
}

