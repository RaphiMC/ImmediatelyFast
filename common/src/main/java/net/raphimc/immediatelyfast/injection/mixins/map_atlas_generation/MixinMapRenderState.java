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
package net.raphimc.immediatelyfast.injection.mixins.map_atlas_generation;

import net.minecraft.client.renderer.state.MapRenderState;
import net.raphimc.immediatelyfast.feature.map_atlas_generation.MapAtlasTexture;
import net.raphimc.immediatelyfast.injection.interfaces.IMapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MapRenderState.class)
public abstract class MixinMapRenderState implements IMapRenderState {

    @Unique
    private int immediatelyFast$atlasX;

    @Unique
    private int immediatelyFast$atlasY;

    @Unique
    private MapAtlasTexture immediatelyFast$atlasTexture;

    @Override
    public int immediatelyFast$getAtlasX() {
        return this.immediatelyFast$atlasX;
    }

    @Override
    public void immediatelyFast$setAtlasX(final int x) {
        this.immediatelyFast$atlasX = x;
    }

    @Override
    public int immediatelyFast$getAtlasY() {
        return this.immediatelyFast$atlasY;
    }

    @Override
    public void immediatelyFast$setAtlasY(final int y) {
        this.immediatelyFast$atlasY = y;
    }

    @Override
    public MapAtlasTexture immediatelyFast$getAtlasTexture() {
        return this.immediatelyFast$atlasTexture;
    }

    @Override
    public void immediatelyFast$setAtlasTexture(final MapAtlasTexture atlasTexture) {
        this.immediatelyFast$atlasTexture = atlasTexture;
    }

}
