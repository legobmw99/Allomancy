package com.legobmw99.allomancy.modules.powers.client.util;

import com.legobmw99.allomancy.Allomancy;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.Vec3i;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import org.joml.*;

import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

public final class Rendering {
    private Rendering() {}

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


    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerDynamicPipelines((registrar, _) -> {
            registrar.register(METAL_LINES, RenderPassLayouts.COLOR_DEPTH);
        });
    }

    private static final RenderSystem.AutoStorageIndexBuffer indices =
            RenderSystem.getSequentialBuffer(METAL_LINES.getPrimitiveTopology());

    /**
     * Move rendering to the main render target to avoid issues with "improved transparency"
     */
    public static void renderToMainTarget(Matrix4fc modelViewMatrix, LevelRenderState state) {

        RenderTarget mainTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        try (RenderPass renderPass = RenderSystem
                .getDevice()
                .createCommandEncoder()
                .createRenderPass(() -> "Allomancy Lines", RenderPassLayouts.COLOR_DEPTH,
                                  mainTarget.getColorTextureView(), Optional.empty(),
                                  mainTarget.getDepthTextureView(), OptionalDouble.empty())) {
            drawMetalLines(renderPass, modelViewMatrix, state);
        }
    }

    private static void drawMetalLines(RenderPass renderPass, Matrix4fc modelViewMatrix, LevelRenderState state) {
        List<Line> lines = state.getRenderDataOrThrow(LINES_CTX);
        Vec3 camera = state.cameraRenderState.pos;
        Vector3f source = getUnbobbedStart(state.cameraRenderState,
                                           state.getRenderDataOrThrow(SOURCE_CTX).subtract(camera).toVector3f());


        if (lines.isEmpty()) {
            return;
        }

        VertexFormat format = METAL_LINES.getVertexFormatBinding(0);
        try (ByteBufferBuilder byteBufferBuilder = ByteBufferBuilder.exactlySized(
                lines.size() * 4 * format.getVertexSize())) {

            BufferBuilder builder = new BufferBuilder(byteBufferBuilder, METAL_LINES.getPrimitiveTopology(), format);


            Vector3f dir = new Vector3f();
            Vector3f toCam = new Vector3f();
            Vector3f side = new Vector3f();

            for (var line : lines) {
                Vector3f dest = line.target.subtract(camera).toVector3f();

                dir.set(dest).sub(source);
                toCam.set(source).add(dest).mul(-0.5f);
                dir.cross(toCam, side);
                // side is perpendicular to screen
                side.normalize();
                side.mul(line.width * 0.005f);

                builder.addVertex(source.x - side.x, source.y - side.y, source.z - side.z).setColor(line.color);
                builder.addVertex(source.x + side.x, source.y + side.y, source.z + side.z).setColor(line.color);
                builder.addVertex(dest.x + side.x, dest.y + side.y, dest.z + side.z).setColor(line.color);
                builder.addVertex(dest.x - side.x, dest.y - side.y, dest.z - side.z).setColor(line.color);

            }

            var dynamic = RenderSystem
                    .getDynamicUniforms()
                    .writeTransform(new Matrix4f(modelViewMatrix), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F),
                                    new Vector3f(), new Matrix4f());

            try (MeshData meshData = builder.buildOrThrow(); GpuBuffer vertexBuffer = RenderSystem
                    .getDevice()
                    .createBuffer(() -> "Allomancy lines", GpuBuffer.USAGE_VERTEX, meshData.vertexBuffer())) {


                int indexCount = meshData.drawState().indexCount();
                GpuBuffer gpuBuffer = indices.getBuffer(indexCount);

                renderPass.setPipeline(RenderSystem.getCompiledPipeline(METAL_LINES, renderPass.activeSubpass()));
                RenderSystem.bindDefaultUniforms(renderPass);
                renderPass.setVertexBuffer(0, vertexBuffer.slice());
                renderPass.setIndexBuffer(gpuBuffer, indices.type());
                renderPass.setUniform("DynamicTransforms", dynamic);
                renderPass.drawIndexed(indexCount, 1, 0, 0, 0);
            }

        }
    }

}
