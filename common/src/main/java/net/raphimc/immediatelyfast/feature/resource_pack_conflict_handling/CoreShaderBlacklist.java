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
package net.raphimc.immediatelyfast.feature.resource_pack_conflict_handling;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.Set;

public class CoreShaderBlacklist {

    private static final Set<Identifier> BLACKLIST = Set.of(
        Identifier.withDefaultNamespace("core/text")
    );

    static {
        if (false /* Set to true if updating the game version to validate the identifiers */) {
            final ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
            for (Identifier shaderIdentifier : BLACKLIST) {
                final Resource vertexShaderResource = resourceManager.getResource(new FileToIdConverter(ShaderManager.SHADER_PATH, ShaderType.VERTEX.getExtension()).idToFile(shaderIdentifier)).orElse(null);
                if (vertexShaderResource == null) {
                    throw new RuntimeException("Couldn't find vertex shader " + shaderIdentifier);
                }
                final Resource fragmentShaderResource = resourceManager.getResource(new FileToIdConverter(ShaderManager.SHADER_PATH, ShaderType.FRAGMENT.getExtension()).idToFile(shaderIdentifier)).orElse(null);
                if (fragmentShaderResource == null) {
                    throw new RuntimeException("Couldn't find fragment shader " + shaderIdentifier);
                }
            }
        }
    }

    public static Set<Identifier> getBlacklist() {
        return BLACKLIST;
    }

}
