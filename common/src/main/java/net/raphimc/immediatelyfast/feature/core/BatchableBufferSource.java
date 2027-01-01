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

import com.google.common.collect.ImmutableMap;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.item.HorseArmorItem;
import net.minecraft.util.Identifier;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfast.compat.IrisCompat;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class BatchableBufferSource extends VertexConsumerProvider.Immediate implements AutoCloseable {

    /**
     * A fallback buffer has to be defined because Iris tries to release that buffer, so it can't be null. It should be fine
     * to reuse/release the buffer multiple times, as it won't ever be written into by minecraft or Iris.
     */
    private final static BufferBuilder FALLBACK_BUFFER = new BufferBuilder(0);

    protected final Map<RenderLayer, ReferenceSet<BufferBuilder>> fallbackBuffers = IrisCompat.IRIS_LOADED ? new Object2ObjectLinkedOpenHashMap<>() : new Reference2ObjectLinkedOpenHashMap<>();
    protected final Set<RenderLayer> activeLayers = IrisCompat.IRIS_LOADED ? new ObjectLinkedOpenHashSet<>() : new ReferenceLinkedOpenHashSet<>();

    protected boolean drawFallbackLayersFirst = false;

    public BatchableBufferSource() {
        this(ImmutableMap.of());
    }

    public BatchableBufferSource(final Map<RenderLayer, BufferBuilder> layerBuffers) {
        this(FALLBACK_BUFFER, layerBuffers);
    }

    public BatchableBufferSource(final BufferBuilder fallbackBuffer, final Map<RenderLayer, BufferBuilder> layerBuffers) {
        super(fallbackBuffer, layerBuffers);
    }

    @Override
    public VertexConsumer getBuffer(final RenderLayer layer) {
        final Optional<RenderLayer> newLayer = layer.asOptional();
        if (!this.drawFallbackLayersFirst) {
            if (!this.currentLayer.equals(newLayer)) {
                if (this.currentLayer.isPresent() && !this.layerBuffers.containsKey(this.currentLayer.get())) {
                    this.drawFallbackLayersFirst = true;
                }
            }
        }
        this.currentLayer = newLayer;

        final BufferBuilder bufferBuilder = this.getOrCreateBufferBuilder(layer);
        if (bufferBuilder.isBuilding() && !layer.areVerticesNotShared()) {
            throw new IllegalStateException("Tried to write shared vertices into the same buffer");
        }

        if (!bufferBuilder.isBuilding()) {
            if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
                IrisCompat.iris$beginWithoutExtending.accept(bufferBuilder, layer.getDrawMode(), layer.getVertexFormat());
            } else {
                bufferBuilder.begin(layer.getDrawMode(), layer.getVertexFormat());
            }
            this.activeLayers.add(layer);
        } else if ((ImmediatelyFast.config.debug_only_use_last_usage_for_batch_ordering || layer.name.contains("immediatelyfast:renderlast")) && this.activeLayers.contains(layer)) { // Fix for https://github.com/RaphiMC/ImmediatelyFast/issues/181
            this.activeLayers.remove(layer);
            this.activeLayers.add(layer);
        }
        return bufferBuilder;
    }

    @Override
    public void drawCurrentLayer() {
        this.currentLayer = Optional.empty();
        this.drawFallbackLayersFirst = false;

        int sortedLayersLength = 0;
        final RenderLayer[] sortedLayers = new RenderLayer[this.activeLayers.size()];
        for (RenderLayer layer : this.activeLayers) {
            if (!this.layerBuffers.containsKey(layer)) {
                sortedLayers[sortedLayersLength++] = layer;
            }
        }
        if (sortedLayersLength == 0) {
            return;
        }

        Arrays.sort(sortedLayers, (l1, l2) -> Integer.compare(this.getLayerOrder(l1), this.getLayerOrder(l2)));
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
            this.drawCurrentLayer();
        }

        if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
            IrisCompat.renderWithExtendedVertexFormat.accept(false);
        }

        this.activeLayers.remove(layer);
        for (BufferBuilder bufferBuilder : this.getBufferBuilder(layer)) {
            if (bufferBuilder != null) {
                layer.draw(bufferBuilder, RenderSystem.getVertexSorting());
            }
        }
        this.fallbackBuffers.remove(layer);

        if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
            IrisCompat.renderWithExtendedVertexFormat.accept(true);
        }
    }

    @Override
    public void close() {
        this.currentLayer = Optional.empty();
        this.drawFallbackLayersFirst = false;

        for (RenderLayer layer : this.activeLayers) {
            for (BufferBuilder bufferBuilder : this.getBufferBuilder(layer)) {
                final BufferBuilder.BuiltBuffer builtBuffer = bufferBuilder.endNullable();
                if (builtBuffer != null) {
                    builtBuffer.release();
                }
            }
        }

        this.activeLayers.clear();
        this.fallbackBuffers.clear();
    }

    public boolean hasActiveLayers() {
        return !this.activeLayers.isEmpty();
    }

    protected BufferBuilder getOrCreateBufferBuilder(final RenderLayer layer) {
        if (!layer.areVerticesNotShared()) {
            return this.addNewFallbackBuffer(layer);
        } else if (this.layerBuffers.containsKey(layer)) {
            return this.layerBuffers.get(layer);
        } else if (this.fallbackBuffers.containsKey(layer)) {
            return this.fallbackBuffers.get(layer).iterator().next();
        } else {
            return this.addNewFallbackBuffer(layer);
        }
    }

    protected Set<BufferBuilder> getBufferBuilder(final RenderLayer layer) {
        if (this.fallbackBuffers.containsKey(layer)) {
            return this.fallbackBuffers.get(layer);
        } else if (this.layerBuffers.containsKey(layer)) {
            return Collections.singleton(this.layerBuffers.get(layer));
        } else {
            return Collections.emptySet();
        }
    }

    protected BufferBuilder addNewFallbackBuffer(final RenderLayer layer) {
        final BufferBuilder bufferBuilder = BufferBuilderPool.get();
        this.fallbackBuffers.computeIfAbsent(layer, k -> new ReferenceLinkedOpenHashSet<>()).add(bufferBuilder);
        return bufferBuilder;
    }

    protected int getLayerOrder(final RenderLayer layer) {
        if (layer == null) {
            return Integer.MAX_VALUE;
        }

        int order = 0;
        if (layer instanceof RenderLayer.MultiPhase multiPhase) {
            final Identifier textureId = multiPhase.getPhases().texture.getId().orElse(null);
            if (textureId != null) {
                if (textureId.getPath().startsWith(HorseArmorItem.ENTITY_TEXTURE_PREFIX)) {
                    final String horseTexturePath = textureId.getPath().substring(HorseArmorItem.ENTITY_TEXTURE_PREFIX.length());
                    if (horseTexturePath.startsWith("horse_markings")) {
                        return 2;
                    } else if (horseTexturePath.startsWith("armor/")) {
                        return 3;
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
                } else if (textureId.getNamespace().equals("alexscaves")) { // https://github.com/RaphiMC/ImmediatelyFast/issues/454
                    if (textureId.getPath().equals("textures/entity/hullbreaker_glow.png")) {
                        return 2;
                    } else if (textureId.getPath().equals("textures/entity/hullbreaker.png")) {
                        return 1;
                    }
                    if (textureId.getPath().equals("textures/entity/tremorzilla/tremorzilla_glow_powered.png")) {
                        return 2;
                    } else if (textureId.getPath().equals("textures/entity/tremorzilla/tremorzilla.png")) {
                        return 1;
                    }
                }
            }
        }

        boolean translucent = layer.translucent;
        if (!translucent && isTextLayer(layer)) {
            translucent = true; // Text layers should be ordered as translucent, even if they are marked as non-translucent by ImmediatelyFast's mixins
        }

        if (!translucent) {
            return order;
        } else {
            return 100_000_000 + order;
        }
    }

    private static boolean isTextLayer(final RenderLayer layer) {
        return layer.name.equals("text") || layer.name.startsWith("text_")
            || layer.name.equals("forge_text") || layer.name.startsWith("forge_text_")
            || layer.name.equals("neoforge_text") || layer.name.startsWith("neoforge_text_");
    }

}
