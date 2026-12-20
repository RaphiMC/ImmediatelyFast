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

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfast.feature.scrapedtv.TextWidthCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.class)
public abstract class MixinFont_WidthCache {

    @Unique
    private TextWidthCache immediatelyFast$textWidthCache;

    @Inject(method = "width(Ljava/lang/String;)I", at = @At("HEAD"), cancellable = true)
    private void lookupCachedWidth(final String text, final CallbackInfoReturnable<Integer> cir) {
        if (!ImmediatelyFast.runtimeConfig.fast_text_width_cache || !RenderSystem.isOnRenderThread()) {
            return;
        }
        if (this.immediatelyFast$textWidthCache == null) {
            this.immediatelyFast$textWidthCache = new TextWidthCache(ImmediatelyFast.config.text_width_cache_size);
        }
        final int cached = this.immediatelyFast$textWidthCache.get(text);
        if (cached >= 0) {
            cir.setReturnValue(cached);
        }
    }

    @Inject(method = "width(Ljava/lang/String;)I", at = @At("RETURN"))
    private void storeComputedWidth(final String text, final CallbackInfoReturnable<Integer> cir) {
        if (this.immediatelyFast$textWidthCache != null && ImmediatelyFast.runtimeConfig.fast_text_width_cache && RenderSystem.isOnRenderThread()) {
            this.immediatelyFast$textWidthCache.put(text, cir.getReturnValueI());
        }
    }

}
