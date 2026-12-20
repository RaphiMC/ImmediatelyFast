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
package net.raphimc.immediatelyfast.feature.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugGroup;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfast.feature.batch_animated_item_updates.AnimatedItemAtlas;
import net.raphimc.immediatelyfast.feature.map_atlas_generation.MapAtlas;
import net.raphimc.immediatelyfast.feature.scrapedtv.AdaptiveFrameThrottle;
import net.raphimc.immediatelyfast.feature.scrapedtv.RenderPerformanceTelemetry;
import net.raphimc.immediatelyfast.feature.scrapedtv.TextWidthCache;
import net.raphimc.immediatelyfast.injection.interfaces.IGuiRenderer;
import net.raphimc.immediatelyfast.injection.interfaces.IMapTextureManager;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ImmediatelyFastDebugScreenEntry implements DebugScreenEntry {

    public static final Identifier ENTRY_ID = Identifier.fromNamespaceAndPath("immediatelyfast", "immediatelyfast");
    private static final DebugGroup GROUP = DebugGroup.Builder.titled("ImmediatelyFast " + ImmediatelyFast.VERSION).build();

    @Override
    public void display(final DebugScreenDisplayer displayer, final Level level, final LevelChunk clientChunk, final LevelChunk serverChunk) {
        final List<String> lines = new ArrayList<>();
        if (Minecraft.getInstance().getMapTextureManager() instanceof IMapTextureManager mapTextureManager) {
            final Collection<MapAtlas> atlasTextures = mapTextureManager.immediatelyFast$getAtlases();
            final int totalMapCount = atlasTextures.stream().mapToInt(MapAtlas::getMapCount).sum();
            lines.add("Map Atlas: " + atlasTextures.size() + "x" + MapAtlas.ATLAS_SIZE + "x" + MapAtlas.ATLAS_SIZE + " (" + totalMapCount + " maps)");
        }
        if (Minecraft.getInstance().gameRenderer.guiRenderer instanceof IGuiRenderer guiRenderer) {
            final AnimatedItemAtlas animatedItemAtlas = guiRenderer.immediatelyFast$getAnimatedItemAtlas();
            if (animatedItemAtlas != null) {
                lines.add("Animated Item Atlas: " + animatedItemAtlas.textureSize() + "x" + animatedItemAtlas.textureSize() + " (" + animatedItemAtlas.getLastUsedSlotCount() + " items)");
            } else {
                lines.add("Animated Item Atlas: Not allocated");
            }
        }
        if (ImmediatelyFast.signTextCache != null) {
            lines.add("Sign Text Cache: " + ImmediatelyFast.signTextCache.slotCache.size() + " entries");
        }
        if (ImmediatelyFast.config.telemetry_debug_overlay) {
            final RenderPerformanceTelemetry.Snapshot snapshot = RenderPerformanceTelemetry.snapshot();
            if (snapshot.sampleCount() > 0) {
                lines.add(String.format("Frame Telemetry: %.2fms avg | %.2fms max | %.0f 1%%low | %d spikes", snapshot.averageFrameMs(), snapshot.maxFrameMs(), snapshot.onePercentLowFps(), snapshot.spikeCount()));
            }
        }
        if (ImmediatelyFast.runtimeConfig.fast_text_width_cache) {
            final long hits = TextWidthCache.getTotalHits();
            final long total = hits + TextWidthCache.getTotalMisses();
            final double hitRate = total > 0L ? (hits * 100.0D) / total : 0.0D;
            lines.add(String.format("Text Width Cache: %.1f%% hit (%d/%d)", hitRate, hits, total));
        }
        if (AdaptiveFrameThrottle.isThrottled()) {
            lines.add("Unfocused Throttle: " + AdaptiveFrameThrottle.getActiveLimit() + " FPS");
        }
        displayer.addToGroup(GROUP, lines);
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }

}
