package dev.vitrail.mixin.game;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The pipeline a render type draws with outside order independent transparency, read off the
 * type itself: preparing the type instead would read the frame's model view, which only the
 * render thread may do, and the pack-load worker resolves these off-thread.
 */
@Mixin(RenderType.class)
public interface RenderTypeAccessor {

	@Accessor("nonOitPipeline")
	RenderPipeline vitrail$nonOitPipeline();
}
