package dev.vitrail.render;


import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;

import org.jspecify.annotations.Nullable;

/**
 * The pipelines of the game's own table that Minecraft 26.2 and 26.3 name differently or keep in
 * only one of the two, one method each, so that the tables keyed on them are shared and the
 * difference lives in one file per game.
 * <p>
 * <strong>This is the 26.4 half.</strong> The game's pipelines are built from named variants
 * rather than kept as constants, and each method says how this game differs:
 * <ul>
 * <li>{@code ARMOR_TRANSLUCENT} is {@code WOLF_ARMOR_CRACKS}, the same pipeline under a name for its
 * one caller: the location is still {@code pipeline/armor_translucent} and the builder is the same
 * line for line, the cutout at a tenth, no overlay, lit per face, translucent, not culled.</li>
 * <li>The two text backgrounds are gone. 26.3 merged {@code text_background} into {@code text}, and a
 * text display submits its box as text, so the box reaches the engine on the text rows it already
 * has and these two rows are simply not made.</li>
 * <li>The weather comes from the {@code WEATHER} particle variant, a test and no write. The one
 * that wrote depth is gone with the transparency chain that picked it; under improved
 * transparency the weather is drawn through the order independent set, which does not come in by
 * the weather's door at all. This engine copies the variant with the depth write switched on,
 * for a pack asking for {@code rain.depth}.</li>
 * </ul>
 */
public final class GamePipelines {

	/** The weather that writes depth, built at the first question. */
	private static @Nullable RenderPipeline weatherDepthWrite;

	private GamePipelines() {
	}

	/** Unused on 26.4: the wolf armour cracks draw arrives under its own prepared name. */
	public static @Nullable RenderPipeline armorTranslucent() {
		return null;
	}

	/**
	 * Whether this game draws a blending pipeline among the SOLID features, before the deferred
	 * stage, where 26.2 drew it among the translucent ones.
	 * <p>
	 * The banner pattern's render type carries {@code withForcedSolidModelPhase} ({@code RenderTypes},
	 * read with javap on the 26.3 client jar), and {@code SubmitNodeCollection.submitModel} files
	 * such a type in the solid list whatever its blend. A piece bound to the translucent window alone
	 * was never served there, and the game drew every banner's colour under the pack's white cloth.
	 * Iris 26.3 keys the pattern on the program alone ({@code pipeline/IrisPipelines.java:86} on its
	 * 26.3 branch, {@code getTranslucent}) and draws it in whichever phase the game runs.
	 * <p>
	 * Two other types carry the same call and are not named here: the glint's, which come in by the
	 * glint's own door, and the wolf armour cracks, which Iris 26.3 keys through {@code getCutout}
	 * onto the opaque entity program ({@code IrisPipelines.java:63}) where 26.2 keyed it translucent,
	 * so that row owes a program of its own on this game before it owes a phase.
	 */
	public static boolean solidPhase(RenderPipeline pipeline) {
		return pipeline != null && pipeline.getLocation().getPath().equals("banner_pattern");
	}

	/** Null: this game draws a text display's box with the text pipeline. */
	public static @Nullable RenderPipeline textBackground() {
		return null;
	}

	/** Null, for the same reason as {@link #textBackground()}. */
	public static @Nullable RenderPipeline textBackgroundSeeThrough() {
		return null;
	}

	/** The weather pipeline, built from the variant the game draws rain and snow with. */
	public static RenderPipeline weather() {
		return RenderPipelines.particle(new RenderPipelines.ParticleParameters(
				ParticleRenderPipelineVariant.WEATHER, null));
	}

	/** The opaque particle pipeline, built from the variant the game draws solid particles with. */
	public static RenderPipeline particleOpaque() {
		return RenderPipelines.particle(new RenderPipelines.ParticleParameters(
				ParticleRenderPipelineVariant.OPAQUE, null));
	}

	/** The translucent particle pipeline, built from the variant the game draws the rest with. */
	public static RenderPipeline particleTranslucent() {
		return RenderPipelines.particle(new RenderPipelines.ParticleParameters(
				ParticleRenderPipelineVariant.TRANSLUCENT, null));
	}

	/**
	 * The weather that writes depth, which this game no longer keeps: the {@code WEATHER} variant
	 * copied with the write switched on and everything else (its colour state, its test, its bias
	 * and stencil) kept, under the variant name {@code weather_depth_write} so the pipeline it
	 * builds carries a location of its own. The game never draws with it; it is the pipeline a
	 * pack's weather program is made from where the pack asks for {@code rain.depth}.
	 */
	public static RenderPipeline weatherDepthWrite() {
		RenderPipeline built = weatherDepthWrite;
		if (built == null) {
			ParticleRenderPipelineVariant weather = ParticleRenderPipelineVariant.WEATHER;
			DepthStencilState state = weather.nonOitDepthStencilState();
			built = RenderPipelines.particle(new RenderPipelines.ParticleParameters(
					new ParticleRenderPipelineVariant("weather_depth_write",
							weather.nonOitColorTargetState(),
							new DepthStencilState(state.depthTest(), true,
									state.depthBiasScaleFactor(), state.depthBiasConstant(),
									state.stencilTest()),
							weather.supportsOit(), weather.cull()),
					null));
			GamePipelines.weatherDepthWrite = built;
		}

		return built;
	}
}
