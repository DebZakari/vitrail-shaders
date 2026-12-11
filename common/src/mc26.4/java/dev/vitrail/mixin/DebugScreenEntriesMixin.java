package dev.vitrail.mixin;

import dev.vitrail.screen.VitrailDebugEntry;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts {@link VitrailDebugEntry} into the F3 screen's registry at the end of the bootstrap that
 * registers the game's own entries, which is where 26.4 keeps them: a writable registry handed
 * to {@code DebugScreenEntries.bootstrap}, entries keyed by resource key.
 * <p>
 * require = 0 against this config's default of one, and what it tolerates is precisely the target
 * going away: what is lost is a line of the F3 overlay, the picture is drawn exactly the same
 * without it, and the absence is plain to whoever opens the screen. Refusing to start the game
 * over a debug entry would cost more than the entry.
 */
@Mixin(DebugScreenEntries.class)
public abstract class DebugScreenEntriesMixin {

	@Inject(method = "bootstrap", at = @At("RETURN"), require = 0)
	private static void vitrail$register(WritableRegistry<DebugScreenEntry> registry,
			CallbackInfo ci) {
		Registry.register(registry,
				ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, VitrailDebugEntry.ID),
				new VitrailDebugEntry());
	}
}
