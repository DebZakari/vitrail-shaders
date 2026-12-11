package dev.vitrail.mixin.game;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.frontend.FrontendGpuDevice;
import com.mojang.renderpearl.util.ShaderCompileException;
import dev.vitrail.render.PackNames;
import dev.vitrail.render.RawLocals;
import dev.vitrail.render.SamplerReach;
import org.spongepowered.asm.mixin.Mixin;

import java.nio.ByteBuffer;

/**
 * Between the compiler and the module, on the words the module is made of: every variable the
 * pack can read before writing gets the zero it reads under Iris, and the names MoltenVK chokes
 * on go. {@link RawLocals} and {@link PackNames} carry the switches and the why. Each pass frees
 * the buffer it replaces, so one buffer reaches the module, which frees it.
 * <p>
 * The sampler reach is read off the module just made, before anything has asked for its
 * reflection, as the older games read it at the same instant inside their compiler.
 */
@Mixin(FrontendGpuDevice.class)
public abstract class FrontendGpuDeviceMixin {

	@WrapMethod(method = "createSpvModule", require = 1)
	private SpvModule vitrail$patch(String name, ByteBuffer spirv, ShaderType type,
			String entryPoint, Operation<SpvModule> original) throws ShaderCompileException {
		String filename = name.replace('/', '_').replace(':', '_');
		ByteBuffer patched = PackNames.patch(filename, RawLocals.patch(filename, spirv));
		SpvModule module = original.call(name, patched, type, entryPoint);
		SamplerReach.narrow(filename, patched, module);

		return module;
	}
}
