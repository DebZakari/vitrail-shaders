package dev.vitrail.mixin.game;

import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Opens one register entry of the 26.4 texture manager: the handle it currently holds and the
 * provider that made it, which between them say what image the game loaded under a name and
 * whether it read that image from a resource.
 */
@Mixin(targets = "net.minecraft.client.renderer.texture.TextureManager$Entry")
public interface TextureManagerEntryAccessor {

	@Accessor("current")
	TextureHandle vitrail$current();

	@Accessor("provider")
	TextureProvider<?, ?> vitrail$provider();
}
