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

import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;

public final class TextWidthCache {

    public static final int MAX_STRING_LENGTH = 256;

    private static volatile int globalEpoch;
    private static long totalHits;
    private static long totalMisses;

    private final Object2IntLinkedOpenHashMap<String> entries = new Object2IntLinkedOpenHashMap<>();
    private final int maxEntries;
    private int localEpoch;

    public static void invalidateAll() {
        globalEpoch++;
    }

    public static long getTotalHits() {
        return totalHits;
    }

    public static long getTotalMisses() {
        return totalMisses;
    }

    public static void resetStats() {
        totalHits = 0L;
        totalMisses = 0L;
    }

    public TextWidthCache(final int maxEntries) {
        this.maxEntries = Math.max(64, maxEntries);
        this.localEpoch = globalEpoch;
    }

    public int get(final String text) {
        if (text == null || text.length() > MAX_STRING_LENGTH) {
            return -1;
        }
        this.syncEpoch();
        final int cached = this.entries.getAndMoveToFirst(text);
        if (cached != 0 || this.entries.containsKey(text)) {
            totalHits++;
            return cached;
        }
        totalMisses++;
        return -1;
    }

    public void put(final String text, final int width) {
        if (text == null || text.length() > MAX_STRING_LENGTH) {
            return;
        }
        this.syncEpoch();
        this.entries.putAndMoveToFirst(text, width);
        while (this.entries.size() > this.maxEntries) {
            this.entries.removeLastInt();
        }
    }

    public int size() {
        this.syncEpoch();
        return this.entries.size();
    }

    private void syncEpoch() {
        final int epoch = globalEpoch;
        if (this.localEpoch != epoch) {
            this.entries.clear();
            this.localEpoch = epoch;
        }
    }

}
