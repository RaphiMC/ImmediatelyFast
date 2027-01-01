/*
 * This file is part of ImmediatelyFast - https://github.com/RaphiMC/ImmediatelyFast
 * Copyright (C) 2023-2027 RK_01/RaphiMC and contributors
 *
 * SPDX-License-Identifier: LGPL-3.0-or-later
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package net.raphimc.immediatelyfast.injection.mixins.font_atlas_resizing;

import net.minecraft.client.font.GlyphAtlasTexture;
import net.minecraft.client.font.TextRenderLayerSet;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Modifies the size of the glyph atlas texture to 2048x2048.
 * <p>
 * Vanilla uses a 256x256 texture, which is too small for high resolution fonts.
 * If the texture is too small, there may only be under ten glyphs per texture which causes a lot of texture switching when rendering text.
 */
@Mixin(GlyphAtlasTexture.class)
public abstract class MixinGlyphAtlasTexture {

    @Unique
    private boolean immediatelyFast$shouldResizeFontAtlas;

    @ModifyVariable(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/texture/AbstractTexture;<init>()V", shift = At.Shift.AFTER), argsOnly = true)
    private TextRenderLayerSet checkFontAtlasResizing(TextRenderLayerSet value) {
        this.immediatelyFast$shouldResizeFontAtlas = ImmediatelyFast.runtimeConfig.font_atlas_resizing;
        return value;
    }

    @ModifyConstant(method = "*", constant = @Constant(intValue = 256))
    private int modifyGlyphAtlasTextureSize(int original) {
        return this.immediatelyFast$shouldResizeFontAtlas ? 2048 : 256;
    }

    @ModifyConstant(method = "*", constant = @Constant(floatValue = 256F))
    private float modifyGlyphAtlasTextureSize(float original) {
        return this.immediatelyFast$shouldResizeFontAtlas ? 2048F : 256F;
    }

}
