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

public final class AdaptiveFrameThrottle {

    private static volatile boolean throttled;
    private static volatile int activeLimit;

    private AdaptiveFrameThrottle() {
    }

    public static int applyLimit(final int originalLimit, final boolean windowActive, final boolean enabled, final int unfocusedLimit) {
        if (!enabled || windowActive || unfocusedLimit <= 0) {
            throttled = false;
            activeLimit = originalLimit;
            return originalLimit;
        }
        final int effectiveLimit = Math.min(originalLimit, unfocusedLimit);
        throttled = effectiveLimit < originalLimit;
        activeLimit = effectiveLimit;
        return effectiveLimit;
    }

    public static boolean isThrottled() {
        return throttled;
    }

    public static int getActiveLimit() {
        return activeLimit;
    }

}
