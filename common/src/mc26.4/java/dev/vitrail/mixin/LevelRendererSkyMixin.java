package dev.vitrail.mixin;

import dev.vitrail.render.SkyDraw;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the sky out of a frame drawn from inside a fluid, where the game's own is what draws it.
 * <p>
 * Sodium takes the whole sky pass out under water, so that the sky cannot be seen through the chunks
 * its fog occlusion culled, and it does that by answering yes to the question
 * {@code Camera.extractRenderState} asks about blindness, which is the one {@code addSkyPass} reads
 * before it builds anything. With a pack drawing the sky that costs everything and buys nothing:
 * none of the six elements is drawn, so none of the pack's sky programs runs, nothing opens its
 * colour targets and a head under water is a frame with no sky in it at all.
 * <p>
 * <strong>So that mixin is switched off in this mod's own metadata, and this is the copy that
 * answers in its place</strong>, conditioned on which engine draws the sky. A copy and not a wrap of
 * Sodium's own: the {@code sodium:options} block is a whole feature package at a time, which is the
 * only granularity offered, and leaving it on would leave nothing here to condition. Iris takes the
 * same two steps for the same reason.
 * <p>
 * The condition is asked of this engine and not of the pack, unlike Iris, which has no such switch
 * to ask about: with the sky left to the game in {@code options.txt} there is no pack sky for the
 * suppression to be taking away, and the frame should look as Sodium alone draws it.
 * <p>
 * On 26.4 {@code addSkyPass} takes no camera state, so the fluid is asked of the camera itself:
 * water is the whole of what Sodium's own answer adds to the cases the game refuses a sky for
 * (powder snow, lava and the blinding mob effect), which the head of the method already leaves out.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererSkyMixin {

	@Inject(method = "addSkyPass(Lcom/mojang/blaze3d/framegraph/FrameGraphBuilder;"
			+ "Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;)V",
			require = 1, at = @At("HEAD"), cancellable = true)
	private void vitrail$sky(CallbackInfo callback) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft != null && minecraft.gameRenderer.mainCamera().getFogType() == FogType.WATER
				&& !SkyDraw.serves()) {
			callback.cancel();
		}
	}
}
