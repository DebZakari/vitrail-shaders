package dev.vitrail.render;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import org.jspecify.annotations.Nullable;

import org.joml.Vector4fc;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

/**
 * Builds the descriptor a render pass is opened from, for Minecraft 26.4.
 * <p>
 * The 26.4 descriptor is a record built against a {@link RenderPassLayout} given at construction,
 * so the attachments are collected here first and the layout is built at {@link #build} from the
 * formats of the images actually attached, in the order they were attached. An unused colour
 * slot carries no image and so no format of its own; it is laid out at the game's ordinary colour
 * format. The older games' builders took a null view for it; 26.4's reads the view's texture
 * while the descriptor is built, so {@link #build} stands a cached image of the pass's own size
 * in for it. Nothing is written there: the pipeline's state for the slot is a colour write mask
 * of nought, which is the whole point of standing for the rank rather than closing it up.
 */
public final class PassDescriptor {

	private record Attachment(GpuTextureView view, RenderPassDescriptor.Attachment.ClearValue clear,
			boolean depth) {
	}

	private final Supplier<String> label;
	private final List<Attachment> attachments = new ArrayList<>();
	private RenderPass.RenderArea area;

	/**
	 * The image stood in for an unused colour slot, at the size of the pass it stands in: every
	 * attachment of one pass shares one extent, so a placeholder of any other size is refused
	 * before the draw the mask was meant to protect. Kept across builds and remade where the
	 * size moves, as the feature layer remakes itself.
	 */
	private static @Nullable TextureTarget unusedTarget;

	private static GpuTextureView unusedView(int width, int height) {
		if (unusedTarget == null || unusedTarget.width != width || unusedTarget.height != height) {
			if (unusedTarget != null) {
				unusedTarget.destroyBuffers();
			}

			unusedTarget = GraphicsApi.textureTarget("Vitrail unused colour", width, height, false,
					GpuFormat.RGBA8_UNORM);
		}

		return unusedTarget.getColorTextureView();
	}

	private PassDescriptor(Supplier<String> label) {
		this.label = label;
	}

	/** Starts a descriptor for a pass labelled as {@code label} says. */
	public static PassDescriptor create(Supplier<String> label) {
		return new PassDescriptor(label);
	}

	/** Attaches a colour image, loaded as it stands. */
	public PassDescriptor withColorAttachment(GpuTextureView view) {
		this.attachments.add(new Attachment(view, null, false));

		return this;
	}

	/** Attaches a colour image, emptied to {@code clear} where one is given. */
	public PassDescriptor withColorAttachment(GpuTextureView view, Optional<Vector4fc> clear) {
		var clearValue = clear.isPresent()
				? new RenderPassDescriptor.Attachment.ClearValue(clear.get(), Float.NaN, (byte) 0)
				: null;
		this.attachments.add(new Attachment(view, clearValue, false));

		return this;
	}

	/** Holds a colour slot no image stands behind, so the next one keeps its index. */
	public PassDescriptor withUnusedColorAttachment() {
		this.attachments.add(new Attachment(null, null, false));

		return this;
	}

	/** Attaches a depth image, loaded as it stands. */
	public PassDescriptor withDepthAttachment(GpuTextureView view) {
		this.attachments.add(new Attachment(view, null, true));

		return this;
	}

	/** Attaches a depth image, emptied to {@code clear} where one is given. */
	public PassDescriptor withDepthAttachment(GpuTextureView view, OptionalDouble clear) {
		var clearValue = clear.isPresent()
				? new RenderPassDescriptor.Attachment.ClearValue(new org.joml.Vector4f(),
						(float) clear.getAsDouble(), (byte) 0)
				: null;
		this.attachments.add(new Attachment(view, clearValue, true));

		return this;
	}

	/** Restricts the pass to one area of its attachments. */
	public PassDescriptor withRenderArea(RenderPass.RenderArea area) {
		this.area = area;

		return this;
	}

	/** The descriptor as the game's encoder takes it. */
	public RenderPassDescriptor build() {
		String name = this.label.get();
		List<GpuFormat> colours = new ArrayList<>();
		GpuFormat depth = null;
		for (Attachment attachment : this.attachments) {
			if (attachment.depth()) {
				depth = attachment.view().texture().getFormat();
			} else {
				colours.add(attachment.view() == null
						? GpuFormat.RGBA8_UNORM
						: attachment.view().texture().getFormat());
			}
		}

		var builder = RenderPassDescriptor.builder(this.label,
				GraphicsApi.layout(name, colours, depth));

		// The size an unused slot's stand-in is made at: the first real attachment's, every
		// attachment of a pass sharing one extent. One by one where nothing real is attached.
		int width = 1, height = 1;
		for (Attachment attachment : this.attachments) {
			if (attachment.view() != null) {
				width = attachment.view().texture().getWidth(0);
				height = attachment.view().texture().getHeight(0);
				break;
			}
		}

		// In the layout's own flattened order: the first subpass's colours, then the depth, then
		// the later subpasses' colours. The depth was appended after every colour here, which is
		// the same place within four attachments and the wrong one past them, where the builder
		// reads it against the format of the colour attachment standing there.
		List<Attachment> ordered = new ArrayList<>();
		List<Attachment> colourAttachments = new ArrayList<>();
		Attachment depthAttachment = null;
		for (Attachment attachment : this.attachments) {
			if (attachment.depth()) {
				if (depthAttachment == null) {
					depthAttachment = attachment;
				}
			} else {
				colourAttachments.add(attachment);
			}
		}

		int firstSubpass = Math.min(4, colourAttachments.size());
		ordered.addAll(colourAttachments.subList(0, firstSubpass));
		if (depthAttachment != null) {
			ordered.add(depthAttachment);
		}

		ordered.addAll(colourAttachments.subList(firstSubpass, colourAttachments.size()));

		for (Attachment attachment : ordered) {
			GpuTextureView view = attachment.view() != null
					? attachment.view()
					: unusedView(width, height);
			builder.withAttachment(new RenderPassDescriptor.Attachment(
					view, true, true, attachment.clear()));
		}

		return this.area == null ? builder.build() : builder.build(this.area);
	}
}
