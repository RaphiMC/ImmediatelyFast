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
package net.raphimc.immediatelyfast.injection.interfaces;

import net.raphimc.immediatelyfast.feature.map_atlas_generation.MapAtlasTexture;

public interface IMapRenderState {

    int immediatelyFast$getAtlasX();

    void immediatelyFast$setAtlasX(final int x);

    int immediatelyFast$getAtlasY();

    void immediatelyFast$setAtlasY(final int y);

    MapAtlasTexture immediatelyFast$getAtlasTexture();

    void immediatelyFast$setAtlasTexture(final MapAtlasTexture atlasTexture);

}
