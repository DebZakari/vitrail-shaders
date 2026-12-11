package dev.vitrail.mixin.game;

import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Empty on 26.4: the weather snippet this accessor read on the older games is gone, and
 * {@code GamePipelines} answers null where it built from it.
 */
@Mixin(RenderPipelines.class)
public interface RenderPipelinesAccessor {
}
