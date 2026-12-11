package dev.vitrail.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Empty on 26.4: the builder there no longer refuses a pipeline whose colour targets name
 * different blend functions (its {@code build} compares no blend state at all), so the lift this
 * mixin applied on the older games has nothing to lift. The device half of the permission,
 * {@code independentBlend}, is still asked for in {@code VulkanBackendMixin} and still answered
 * to {@code BufferBlending}, which is what {@code GeometryProgram} reads when it parts one
 * program's targets.
 */
@Mixin(RenderPipeline.Builder.class)
public abstract class RenderPipelineBuilderMixin {
}
