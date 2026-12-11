package dev.vitrail.mixin.sodium;

import dev.vitrail.sodium.SodiumPasses;
import dev.vitrail.pack.program.TerrainPass;
import dev.vitrail.render.TerrainDraw;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.caffeinemc.mods.sodium.client.gpu.device.backend.DrawBackend;
import net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import org.jspecify.annotations.Nullable;

/**
 * Hands Sodium the pack's own programs in place of its chunk shader, one per pass.
 * <p>
 * The head of {@code begin} is the whole hook: it is the one point that ends with the renderer's
 * program chosen, and short circuiting it there leaves Sodium's own compilation untouched, so
 * nothing of ours is ever handed back once this is turned off.
 * <p>
 * The three passes are told apart by identity against {@code DefaultTerrainRenderPasses}, and a pass
 * that is none of the three is left to Sodium. That is not defensive: {@code TerrainRenderPass} is a
 * plain class and not an enum, so a mod adding one is a thing the type allows, and drawing it with a
 * program written for another pass would be silently wrong.
 * <p>
 * It is also the last point before Sodium opens its render pass, which is why the pipeline is
 * compiled, the buffers made and this frame's uniform block written from here rather than from the
 * bind: creating a texture or a buffer records a barrier into the very command buffer a pass would
 * be recording into, and a clear refuses outright while one is open.
 * <p>
 * The vertex format is shadowed rather than looked up. It is the one the renderer will really bind,
 * whereas {@code ChunkMeshFormats.getCurrent()} is what it would have chosen, and the two parting
 * company would be a mismatch nothing reports: an element the shader does not declare shifts the
 * location of every element after it in silence.
 * <p>
 * <strong>The 26.4 half</strong>, against Sodium 0.9.4 for that game. There is no
 * {@code compileProgram} here any more: {@code begin} builds a {@code ShaderCompilationParameters}
 * and asks {@code SodiumTerrainPipelines} for the pipeline, memoised there keyed by those
 * parameters, vertex type included. So the format-memo question the older games needed answered
 * here cannot arise, the parameters carry the type themselves, and the pack's pipeline is put in
 * {@code activeProgram} at the head of {@code begin} instead, on the classic road alone: an order
 * independent stage asks for one of Sodium's own sets, which no pack answers for, and the third
 * argument is the improved-transparency road's own flag, which no pack's program is built for
 * either.
 */
@Mixin(value = ShaderChunkRenderer.class, remap = false)
public abstract class MixinShaderChunkRenderer {

	@Shadow
	protected VertexFormat vertexFormat;

	@Shadow
	protected RenderPipeline activeProgram;

	@Inject(method = "begin", at = @At("HEAD"), cancellable = true)
	private void vitrail$terrain(TerrainRenderPass pass, @Nullable OitStage stage, boolean third,
			CallbackInfo callback) {
		// The region offset arrives through push constants, which only the Vulkan backend pushes at
		// all: under OpenGL Sodium sets it as an ordinary uniform and our shader would read nothing.
		// An order independent stage asks for one of Sodium's own sets, which no pack answers for.
		if (DrawBackend.BACKEND == DrawBackend.OPENGL || stage != null) {
			return;
		}

		TerrainPass ours = SodiumPasses.of(pass);
		if (ours == null) {
			return;
		}

		RenderPipeline pipeline = TerrainDraw.pipeline(ours, this.vertexFormat, pass.getAtlas());
		if (pipeline != null) {
			this.activeProgram = pipeline;
			callback.cancel();
		}
	}
}
