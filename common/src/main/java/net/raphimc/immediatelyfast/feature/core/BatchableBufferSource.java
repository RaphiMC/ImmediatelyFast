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

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectSortedMaps;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.Reference2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfast.util.IrisCompat;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Map;
import java.util.SequencedMap;
import java.util.Set;

public class BatchableBufferSource extends MultiBufferSource.BufferSource implements AutoCloseable {

    /**
     * A fallback buffer has to be defined because Iris tries to release that buffer, so it can't be null. It should be fine
     * to reuse/release the buffer multiple times, as it won't ever be written into by minecraft or Iris.
     */
    private final static ByteBufferBuilder FALLBACK_BUFFER = new ByteBufferBuilder(0);

    protected final Map<RenderType, ReferenceSet<BufferBuilder>> dynamicBuffers = IrisCompat.IRIS_LOADED ? new Object2ObjectLinkedOpenHashMap<>() : new Reference2ObjectLinkedOpenHashMap<>();
    protected final Set<RenderType> activeRenderTypes = IrisCompat.IRIS_LOADED ? new ObjectLinkedOpenHashSet<>() : new ReferenceLinkedOpenHashSet<>();

    protected boolean hasDeferredDynamicBuffers = false;

    public BatchableBufferSource() {
        this(Object2ObjectSortedMaps.emptyMap());
    }

    public BatchableBufferSource(final SequencedMap<RenderType, ByteBufferBuilder> fixedBuffers) {
        this(FALLBACK_BUFFER, fixedBuffers);
    }

    public BatchableBufferSource(final ByteBufferBuilder sharedBuffer, final SequencedMap<RenderType, ByteBufferBuilder> fixedBuffers) {
        super(sharedBuffer, fixedBuffers);
    }

    @Override
    public VertexConsumer getBuffer(final RenderType renderType) {
        if (IrisCompat.IRIS_LOADED) {
            IrisCompat.skipExtension.set(!IrisCompat.isRenderingLevel.getAsBoolean());
        }

        final BufferBuilder bufferBuilder;
        final boolean hasFixedBuffer = this.fixedBuffers.containsKey(renderType);
        final boolean hasDynamicBuffer = renderType.canConsolidateConsecutiveGeometry() && this.dynamicBuffers.containsKey(renderType);
        if (!renderType.canConsolidateConsecutiveGeometry()) {
            bufferBuilder = new BufferBuilder(hasFixedBuffer ? ByteBufferBuilderPool.borrowBufferBuilder() : this.getNextByteBufferBuilder(), renderType.mode(), renderType.format());
        } else if (hasDynamicBuffer) {
            bufferBuilder = this.dynamicBuffers.get(renderType).iterator().next();
        } else if (hasFixedBuffer) {
            bufferBuilder = new BufferBuilder(this.fixedBuffers.get(renderType), renderType.mode(), renderType.format());
        } else {
            bufferBuilder = new BufferBuilder(this.getNextByteBufferBuilder(), renderType.mode(), renderType.format());
        }

        if (IrisCompat.IRIS_LOADED) {
            IrisCompat.skipExtension.set(false);
        }

        if (!hasFixedBuffer) {
            if (this.lastSharedType != null && this.lastSharedType != renderType) {
                this.hasDeferredDynamicBuffers = true;
            }
            this.lastSharedType = renderType;
        }
        if (hasDynamicBuffer) {
            if ((ImmediatelyFast.config.debug_only_use_last_usage_for_batch_ordering || renderType.name.contains("immediatelyfast:renderlast")) && this.activeRenderTypes.contains(renderType)) { // Fix for https://github.com/RaphiMC/ImmediatelyFast/issues/181
                this.activeRenderTypes.remove(renderType);
                this.activeRenderTypes.add(renderType);
            }
        } else {
            this.dynamicBuffers.computeIfAbsent(renderType, k -> new ReferenceLinkedOpenHashSet<>(1)).add(bufferBuilder);
            this.activeRenderTypes.add(renderType);
        }

        return bufferBuilder;
    }

    @Override
    public void endLastBatch() {
        this.lastSharedType = null;
        this.endDeferredDynamicBuffers();
    }

    private void endDeferredDynamicBuffers() {
        this.hasDeferredDynamicBuffers = false;

        int sortedRenderTypesLength = 0;
        final RenderType[] sortedRenderTypes = new RenderType[this.activeRenderTypes.size()];
        for (RenderType renderType : this.activeRenderTypes) {
            if (!renderType.equals(this.lastSharedType) && !this.fixedBuffers.containsKey(renderType)) {
                sortedRenderTypes[sortedRenderTypesLength++] = renderType;
            }
        }
        if (sortedRenderTypesLength == 0) {
            return;
        }

        Arrays.sort(sortedRenderTypes, 0, sortedRenderTypesLength, Comparator.comparingInt(this::getRenderTypeOrder));
        for (int i = 0; i < sortedRenderTypesLength; i++) {
            this.endBatch(sortedRenderTypes[i]);
        }
    }

    @Override
    public void endBatch() {
        if (this.activeRenderTypes.isEmpty()) {
            this.close();
            return;
        }

        this.endLastBatch();
        for (RenderType renderType : this.fixedBuffers.keySet()) {
            this.endBatch(renderType);
        }
    }

    @Override
    public void endBatch(final RenderType renderType) {
        if (this.hasDeferredDynamicBuffers) {
            if (renderType.equals(this.lastSharedType)) {
                this.endLastBatch();
            } else { // Keep the current shared buffer open because the caller may still write to it (https://github.com/RaphiMC/ImmediatelyFast/issues/576).
                this.endDeferredDynamicBuffers();
            }
        }

        this.drawDirect(renderType);
    }

    @Override
    public void close() {
        this.lastSharedType = null;
        this.hasDeferredDynamicBuffers = false;

        for (Set<BufferBuilder> buffers : this.dynamicBuffers.values()) {
            for (BufferBuilder bufferBuilder : buffers) {
                final MeshData meshData = bufferBuilder.build();
                if (meshData != null) {
                    meshData.close();
                }
                ByteBufferBuilderPool.returnBufferBuilderSafe(bufferBuilder.buffer);
            }
        }

        this.activeRenderTypes.clear();
        this.dynamicBuffers.clear();
    }

    public void drawDirect(final RenderType renderType) {
        if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
            IrisCompat.renderWithExtendedVertexFormat.accept(false);
        }

        this.activeRenderTypes.remove(renderType);
        final Set<BufferBuilder> buffers = this.dynamicBuffers.remove(renderType);
        if (buffers != null) {
            for (BufferBuilder bufferBuilder : buffers) {
                final ByteBufferBuilder prevBufferBuilder = this.sharedBuffer;
                this.sharedBuffer = bufferBuilder.buffer;
                this.endBatch(renderType, bufferBuilder);
                this.sharedBuffer = prevBufferBuilder;
                ByteBufferBuilderPool.returnBufferBuilderSafe(bufferBuilder.buffer);
            }
        }
        if (this.lastSharedType == renderType) {
            this.lastSharedType = null;
        }

        if (IrisCompat.IRIS_LOADED && !IrisCompat.isRenderingLevel.getAsBoolean()) {
            IrisCompat.renderWithExtendedVertexFormat.accept(true);
        }
    }

    public boolean hasActiveRenderTypes() {
        return !this.activeRenderTypes.isEmpty();
    }

    protected int getRenderTypeOrder(final RenderType renderType) {
        int order = 0;
        final RenderSetup.TextureBinding textureBinding = renderType.state.textures.get("Sampler0");
        if (textureBinding != null) {
            final Identifier textureId = textureBinding.location();
            if (isTextRenderType(renderType)) {
                // Draws vanilla text over custom font text
                // Fixes https://github.com/RaphiMC/ImmediatelyFast/issues/81, https://github.com/RaphiMC/ImmediatelyFast/issues/287, https://github.com/RaphiMC/ImmediatelyFast/issues/288
                if (textureId.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
                    order = 2;
                } else {
                    order = 1;
                }
            }
        }

        if (!renderType.sortOnUpload()) {
            return order;
        } else {
            return 100_000_000 + order;
        }
    }

    private ByteBufferBuilder getNextByteBufferBuilder() {
        if (this.sharedBuffer != FALLBACK_BUFFER && this.lastSharedType == null && this.sharedBuffer.pointer != 0L) {
            return this.sharedBuffer;
        } else {
            return ByteBufferBuilderPool.borrowBufferBuilder();
        }
    }

    private static boolean isTextRenderType(final RenderType renderType) {
        return renderType.name.equals("text") || renderType.name.startsWith("text_")
            || renderType.name.equals("neoforge_text") || renderType.name.startsWith("neoforge_text_");
    }

}
