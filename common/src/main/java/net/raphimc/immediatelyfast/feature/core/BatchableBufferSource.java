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
package net.raphimc.immediatelyfast.feature.core;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectSortedMaps;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.WolfCollarFeatureRenderer;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.util.Identifier;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfast.compat.IrisCompat;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;

public class BatchableBufferSource extends VertexConsumerProvider.Immediate implements AutoCloseable {

    /**
     * A fallback buffer has to be defined because Iris tries to release that buffer, so it can't be null. It should be fine
     * to reuse/release the buffer multiple times, as it won't ever be written into by minecraft or Iris.
     */
    private final static BufferAllocator FALLBACK_BUFFER = new BufferAllocator(0);

    protected final Map<RenderLayer, ReferenceSet<BufferBuilder>> pendingBuffers = IrisCompat.IRIS_LOADED ? new Object2ObjectLinkedOpenHashMap<>() : new Reference2ObjectLinkedOpenHashMap<>();
    protected final Set<RenderLayer> activeLayers = IrisCompat.IRIS_LOADED ? new ObjectLinkedOpenHashSet<>() : new ReferenceLinkedOpenHashSet<>();

    protected boolean drawFallbackLayersFirst = false;

    public BatchableBufferSource() {
        this(Object2ObjectSortedMaps.emptyMap());
    }

    public BatchableBufferSource(final SequencedMap<RenderLayer, BufferAllocator> layerBuffers) {
        this(FALLBACK_BUFFER, layerBuffers);
    }

    public BatchableBufferSource(final BufferAllocator fallbackBuffer, final SequencedMap<RenderLayer, BufferAllocator> layerBuffers) {
        super(fallbackBuffer, layerBuffers);
    }

    @Override
    public VertexConsumer getBuffer(final RenderLayer layer) {
        if (IrisCompat.IRIS_LOADED) {
            IrisCompat.skipExtension.set(!IrisCompat.isRenderingLevel.getAsBoolean());
        }

        final BufferBuilder bufferBuilder;
        final boolean hasLayerBuffer = this.layerBuffers.containsKey(layer);
        final boolean hasPendingBuffer = layer.areVerticesNotShared() && this.pendingBuffers.containsKey(layer);
        if (!layer.areVerticesNotShared()) {
            bufferBuilder = new BufferBuilder(hasLayerBuffer ? BufferAllocatorPool.borrowBufferAllocator() : this.getNextBufferAllocator(), layer.getDrawMode(), layer.getVertexFormat());
        } else if (hasPendingBuffer) {
            bufferBuilder = this.pendingBuffers.get(layer).iterator().next();
        } else if (hasLayerBuffer) {
            bufferBuilder = new BufferBuilder(this.layerBuffers.get(layer), layer.getDrawMode(), layer.getVertexFormat());
        } else {
            bufferBuilder = new BufferBuilder(this.getNextBufferAllocator(), layer.getDrawMode(), layer.getVertexFormat());
        }

        if (IrisCompat.IRIS_LOADED) {
            IrisCompat.skipExtension.set(false);
        }

        if (!hasLayerBuffer) {
            if (this.currentLayer != null && this.currentLayer != layer) {
                this.drawFallbackLayersFirst = true;
            }
            this.currentLayer = layer;
        }
        if (hasPendingBuffer) {
            if ((ImmediatelyFast.config.debug_only_use_last_usage_for_batch_ordering || layer.name.contains("immediatelyfast:renderlast")) && this.activeLayers.contains(layer)) { // Fix for https://github.com/RaphiMC/ImmediatelyFast/issues/181
                this.activeLayers.remove(layer);
                this.activeLayers.add(layer);
            }
        } else {
            this.pendingBuffers.computeIfAbsent(layer, k -> new ReferenceLinkedOpenHashSet<>(1)).add(bufferBuilder);
            this.activeLayers.add(layer);
        }

        return bufferBuilder;
    }

    @Override
    public void drawCurrentLayer() {
        this.currentLayer = null;
        this.drawDeferredFallbackLayers();
    }

    private void drawDeferredFallbackLayers() {
        this.drawFallbackLayersFirst = false;

        int sortedLayersLength = 0;
        final RenderLayer[] sortedLayers = new RenderLayer[this.activeLayers.size()];
        for (RenderLayer layer : this.activeLayers) {
            if (!layer.equals(this.currentLayer) && !this.layerBuffers.containsKey(layer)) {
                sortedLayers[sortedLayersLength++] = layer;
            }
        }
        if (sortedLayersLength == 0) {
            return;
        }

        Arrays.sort(sortedLayers, 0, sortedLayersLength, Comparator.comparingInt(this::getLayerOrder));
        for (int i = 0; i < sortedLayersLength; i++) {
            this.draw(sortedLayers[i]);
        }
    }

    @Override
    public void draw() {
        if (this.activeLayers.isEmpty()) {
            this.close();
            return;
        }

        this.drawCurrentLayer();
        for (RenderLayer layer : this.layerBuffers.keySet()) {
            this.draw(layer);
        }
    }

    @Override
    public void draw(final RenderLayer layer) {
        if (this.drawFallbackLayersFirst) {
            if (layer.equals(this.currentLayer)) {
                this.drawCurrentLayer();
            } else { // Keep the current fallback buffer open because the caller may still write to it (https://github.com/RaphiMC/ImmediatelyFast/issues/576).
                this.drawDeferredFallbackLayers();
            }
        }

        this.drawDirect(layer);
    }

    @Override
    public void close() {
        this.currentLayer = null;
        this.drawFallbackLayersFirst = false;

        for (Set<BufferBuilder> buffers : this.pendingBuffers.values()) {
            for (BufferBuilder bufferBuilder : buffers) {
                final BuiltBuffer builtBuffer = bufferBuilder.endNullable();
                if (builtBuffer != null) {
                    builtBuffer.close();
                }
                BufferAllocatorPool.returnBufferAllocatorSafe(bufferBuilder.allocator);
            }
        }

        this.activeLayers.clear();
        this.pendingBuffers.clear();
    }

    public void drawDirect(final RenderLayer layer) {
        if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
            IrisCompat.renderWithExtendedVertexFormat.accept(false);
        }

        this.activeLayers.remove(layer);
        final Set<BufferBuilder> buffers = this.pendingBuffers.remove(layer);
        if (buffers != null) {
            for (BufferBuilder bufferBuilder : buffers) {
                final BufferAllocator prevBufferAllocator = this.allocator;
                this.allocator = bufferBuilder.allocator;
                this.draw(layer, bufferBuilder);
                this.allocator = prevBufferAllocator;
                BufferAllocatorPool.returnBufferAllocatorSafe(bufferBuilder.allocator);
            }
        }
        if (this.currentLayer == layer) {
            this.currentLayer = null;
        }

        if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
            IrisCompat.renderWithExtendedVertexFormat.accept(true);
        }
    }

    public boolean hasActiveLayers() {
        return !this.activeLayers.isEmpty();
    }

    protected int getLayerOrder(final RenderLayer layer) {
        int order = 0;
        if (layer instanceof RenderLayer.MultiPhase multiPhase) {
            final Identifier textureId = multiPhase.getPhases().texture.getId().orElse(null);
            if (textureId != null) {
                if (textureId.getPath().startsWith("textures/entity/horse/")) {
                    final String horseTexturePath = textureId.getPath().substring("textures/entity/horse/".length());
                    if (horseTexturePath.startsWith("horse_markings")) {
                        return 2;
                    } else if (horseTexturePath.startsWith("armor/")) {
                        return 3;
                    } else {
                        return 1;
                    }
                } else if (textureId.toString().startsWith("minecraft:textures/entity/wolf/")) {
                    if (textureId.equals(WolfCollarFeatureRenderer.SKIN)) {
                        return 2;
                    } else {
                        return 1;
                    }
                } else if (textureId.getPath().startsWith("textures/entity/villager/")) {
                    final String villagerTexturePath = textureId.getPath().substring("textures/entity/villager/".length());
                    if (villagerTexturePath.startsWith("type/")) {
                        return 2;
                    } else if (villagerTexturePath.startsWith("profession/")) {
                        return 3;
                    } else if (villagerTexturePath.startsWith("profession_level/")) {
                        return 4;
                    } else {
                        return 1;
                    }
                } else if (textureId.equals(TexturedRenderLayers.ARMOR_TRIMS_ATLAS_TEXTURE)) {
                    order = 1;
                } else if (isTextLayer(layer)) {
                    // Draws vanilla text over custom font layers
                    // Fixes https://github.com/RaphiMC/ImmediatelyFast/issues/81, https://github.com/RaphiMC/ImmediatelyFast/issues/287, https://github.com/RaphiMC/ImmediatelyFast/issues/288
                    if (textureId.getNamespace().equals("minecraft")) {
                        order = 2;
                    } else {
                        order = 1;
                    }
                } else if (textureId.getNamespace().equals("cataclysm")) { // https://github.com/RaphiMC/ImmediatelyFast/issues/371
                    // Appears to be fixed in 3.00+
                    if (textureId.getPath().equals("textures/entity/maledictus/phantom_halberd.png")) {
                        return 2;
                    } else if (textureId.getPath().equals("textures/entity/maledictus/phantom_halberd_discard.png")) {
                        return 1;
                    }
                }
            }
        }

        boolean translucent = layer.isTranslucent();
        if (!translucent && isTextLayer(layer)) {
            translucent = true; // Text layers should be ordered as translucent, even if they are marked as non-translucent by ImmediatelyFast's mixins
        }

        if (!translucent) {
            return order;
        } else {
            return 100_000_000 + order;
        }
    }

    private BufferAllocator getNextBufferAllocator() {
        if (this.allocator != FALLBACK_BUFFER && this.currentLayer == null && this.allocator.pointer != 0L) {
            return this.allocator;
        } else {
            return BufferAllocatorPool.borrowBufferAllocator();
        }
    }

    private static boolean isTextLayer(final RenderLayer layer) {
        return layer.name.equals("text") || layer.name.startsWith("text_")
            || layer.name.equals("forge_text") || layer.name.startsWith("forge_text_")
            || layer.name.equals("neoforge_text") || layer.name.startsWith("neoforge_text_");
    }

}
