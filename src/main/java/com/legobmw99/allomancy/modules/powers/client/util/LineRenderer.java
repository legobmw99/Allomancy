package com.legobmw99.allomancy.modules.powers.client.util;

import com.legobmw99.allomancy.Allomancy;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.Vec3i;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

public final class LineRenderer implements SubmitNodeCollector.CustomGeometryRenderer {


    // TODO(valhalla): value
    public record Line(Vec3 target, int color, float width) {
        public Line(Entity entity, int color, float width) {
            this(entity.position(), color, width);
        }

        public Line(Vec3i block, int color, float width) {
            this(Vec3.atCenterOf(block), color, width);
        }
    }

    public static final ContextKey<Vec3> SOURCE_CTX = new ContextKey<>(Allomancy.id("source_ctx"));
    public static final ContextKey<List<Line>> LINES_CTX = new ContextKey<>(Allomancy.id("lines_ctx"));

    private static final RenderPipeline METAL_LINES =
            // uses quads rather than .lines() for better width control and clipping
            RenderPipelines.dynamicPipeline(null, Allomancy.id("lines"), parameters -> RenderPipeline
                    .builder(RenderPipelines.MATRICES_FOG_SNIPPET)
                    .withLocation(Allomancy.id("lines"))
                    .withVertexShader("core" + "/position_color")
                    .withFragmentShader("core" + "/position_color")
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withCull(false)
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                    .build());

    public static final RenderType METAL_LINES_TYPE =
            // TODO crashes with "Improved Transparency" is enabled.
            RenderType.create("allomancy_metal_lines", RenderSetup.nonOitBuilder(METAL_LINES).createRenderSetup());

    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerDynamicPipelines((registrar, _) -> {
            registrar.register(METAL_LINES, RenderPassLayouts.COLOR_DEPTH);
        });
    }

    /**
     * undoes the math from  the {@link GameRenderer#bobView}
     */
    private static Vector3f getUnbobbedStart(CameraRenderState cameraState, Vector3f camRelWorldPos) {
        Vector3f pos = new Vector3f(camRelWorldPos);

        if (Minecraft.getInstance().options.bobView().get() && cameraState.entityRenderState.isPlayer) {
            // World space -> Camera view space
            Quaternionf invOrientation = new Quaternionf(cameraState.orientation).invert();
            invOrientation.transform(pos);

            // Undo bobView
            PoseStack poseStack = new PoseStack();
            Minecraft.getInstance().gameRenderer.bobView(cameraState, poseStack);
            poseStack.last().pose().invert().transformPosition(pos);

            // Camera view space -> World space
            cameraState.orientation.transform(pos);
        }

        return pos;
    }


    private final List<Line> lines;
    private final Vec3 camera;
    private final Vector3f source;

    private final Vector3f dir = new Vector3f();
    private final Vector3f toCam = new Vector3f();
    private final Vector3f side = new Vector3f();

    public LineRenderer(LevelRenderState state) {
        lines = state.getRenderDataOrThrow(LINES_CTX);
        camera = state.cameraRenderState.pos;
        source = getUnbobbedStart(state.cameraRenderState,
                                  state.getRenderDataOrThrow(SOURCE_CTX).subtract(camera).toVector3f());
    }

    @Override
    public void render(PoseStack.Pose pose, VertexConsumer consumer) {
        for (var line : lines) {
            Vector3f dest = line.target().subtract(camera).toVector3f();

            dir.set(dest).sub(source);
            toCam.set(source).add(dest).mul(-0.5f);
            dir.cross(toCam, side);
            // side is perpendicular to screen
            side.normalize();
            side.mul(line.width() * 0.005f);

            consumer.addVertex(pose, source.x - side.x, source.y - side.y, source.z - side.z).setColor(line.color());
            consumer.addVertex(pose, source.x + side.x, source.y + side.y, source.z + side.z).setColor(line.color());
            consumer.addVertex(pose, dest.x + side.x, dest.y + side.y, dest.z + side.z).setColor(line.color());
            consumer.addVertex(pose, dest.x - side.x, dest.y - side.y, dest.z - side.z).setColor(line.color());
        }
    }

}
