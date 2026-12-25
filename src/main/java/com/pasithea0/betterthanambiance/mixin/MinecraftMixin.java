package com.pasithea0.betterthanambiance.mixin;

import com.pasithea0.betterthanambiance.ambient.AmbientRuntime;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public class MinecraftMixin {

	@Inject(method = "runTick", at = @At("TAIL"))
	private void betterthanambiance$runTick(CallbackInfo ci) {
		AmbientRuntime.tick((Minecraft)(Object)this);
	}
}
