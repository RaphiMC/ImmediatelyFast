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
package net.raphimc.immediatelyfast.feature.scrapedtv;

import java.util.Arrays;

public final class RenderPerformanceTelemetry {

    private static final int SAMPLE_CAPACITY = 120;
    private static final long[] FRAME_TIMES_NS = new long[SAMPLE_CAPACITY];
    private static final long[] SORT_SCRATCH = new long[SAMPLE_CAPACITY];

    private static int writeIndex;
    private static int sampleCount;
    private static long totalSpikes;
    private static long frameStartNs;

    private RenderPerformanceTelemetry() {
    }

    public static void beginFrame() {
        frameStartNs = System.nanoTime();
    }

    public static void endFrame(final int spikeThresholdMs) {
        if (frameStartNs <= 0L) {
            return;
        }
        final long durationNs = Math.max(1L, System.nanoTime() - frameStartNs);
        frameStartNs = 0L;

        FRAME_TIMES_NS[writeIndex] = durationNs;
        writeIndex = (writeIndex + 1) % SAMPLE_CAPACITY;
        if (sampleCount < SAMPLE_CAPACITY) {
            sampleCount++;
        }
        if (spikeThresholdMs > 0 && durationNs > spikeThresholdMs * 1_000_000L) {
            totalSpikes++;
        }
    }

    public static Snapshot snapshot() {
        final int count = sampleCount;
        if (count == 0) {
            return new Snapshot(0, 0D, 0D, 0D, totalSpikes);
        }
        long sumNs = 0L;
        long maxNs = 0L;
        for (int i = 0; i < count; i++) {
            final long sample = FRAME_TIMES_NS[i];
            SORT_SCRATCH[i] = sample;
            sumNs += sample;
            if (sample > maxNs) {
                maxNs = sample;
            }
        }
        Arrays.sort(SORT_SCRATCH, 0, count);
        final int onePercentIndex = Math.min(count - 1, Math.max(0, (int) Math.floor(count * 0.99D)));
        final long p99Ns = SORT_SCRATCH[onePercentIndex];
        final double avgMs = (sumNs / (double) count) / 1_000_000D;
        final double maxMs = maxNs / 1_000_000D;
        final double onePercentLowFps = p99Ns > 0L ? 1_000_000_000D / p99Ns : 0D;
        return new Snapshot(count, avgMs, maxMs, onePercentLowFps, totalSpikes);
    }

    public static void reset() {
        writeIndex = 0;
        sampleCount = 0;
        totalSpikes = 0L;
        frameStartNs = 0L;
    }

    public record Snapshot(int sampleCount, double averageFrameMs, double maxFrameMs, double onePercentLowFps, long spikeCount) {
    }

}
