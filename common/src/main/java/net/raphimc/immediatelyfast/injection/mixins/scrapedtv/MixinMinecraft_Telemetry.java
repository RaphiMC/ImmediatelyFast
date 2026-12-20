/*
 * This file is part of ImmediatelyFast - https://github.com/RaphiMC/ImmediatelyFast
 * Copyright (C) 2023-2026 RK_01/RaphiMC and contributors
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation; either
 * version 3 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package net.raphimc.immediatelyfast.injection.mixins.scrapedtv;

import net.minecraft.client.Minecraft;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfast.feature.scrapedtv.RenderPerformanceTelemetry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinMinecraft_Telemetry {

    @Inject(method = "renderFrame", at = @At("HEAD"))
    private void beginFrameTelemetry(final boolean renderLevel, final CallbackInfo ci) {
        RenderPerformanceTelemetry.beginFrame();
    }

    @Inject(method = "renderFrame", at = @At("RETURN"))
    private void endFrameTelemetry(final boolean renderLevel, final CallbackInfo ci) {
        RenderPerformanceTelemetry.endFrame(ImmediatelyFast.config.telemetry_spike_threshold_ms);
    }

}
