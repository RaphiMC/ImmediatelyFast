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
package net.raphimc.immediatelyfast.apiimpl;

import net.raphimc.immediatelyfast.ImmediatelyFast;
import net.raphimc.immediatelyfastapi.BatchingAccess;

@Deprecated
public class BatchingAccessImpl implements BatchingAccess {

    private boolean warned = false;

    @Override
    @Deprecated
    public void beginHudBatching() {
        this.warn();
    }

    @Override
    @Deprecated
    public void endHudBatching() {
        this.warn();
    }

    @Override
    @Deprecated
    public boolean isHudBatching() {
        this.warn();
        return false;
    }

    @Override
    @Deprecated
    public boolean hasDataToDraw() {
        this.warn();
        return false;
    }

    @Override
    @Deprecated
    public void forceDrawBuffers() {
        this.warn();
    }

    private void warn() {
        if (!this.warned) {
            this.warned = true;
            ImmediatelyFast.LOGGER.error("A mod tried to use the ImmediatelyFast batching API, but it is no longer available in 1.21.");
            ImmediatelyFast.LOGGER.error("Mojang added basic batching into the DrawContext class. ImmediatelyFast now uses and extends this system, so this method is no longer needed.");
            ImmediatelyFast.LOGGER.error("To migrate your mod, simply remove all calls to the ImmediatelyFast batching API and make sure to use the DrawContext for your HUD rendering.");
            ImmediatelyFast.LOGGER.error("Here is a stack trace to help you find the offending code:", new Exception());
        }
    }

}
