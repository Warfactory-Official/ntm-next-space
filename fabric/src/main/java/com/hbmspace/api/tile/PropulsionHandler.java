/*
 * SPDX-FileCopyrightText: 2026 movblock <admin@movblock.mov>
 * SPDX-FileCopyrightText: 2024 George Paton
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 movblock. All rights reserved.
 * Copyright (C) 2024 George Paton. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License version 3 only,
 * as published by the Free Software Foundation.
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 * 
 * You should have received a copy of the GNU Lesser General Public License
 * along with this code. If not, see <https://www.gnu.org/licenses/>.
 *
 * Under GPLv3 §7(c) and §7(e), these additional terms apply to LGPL-covered
 * material authored by movblock:
 *
 * - the license grants no rights to the name "NTM NEXT: Space";
 * - a modified version must not be named NTM NEXT: Space or presented as
 *   the official release, and must be marked as different from it.
 *
 * Accurately identifying a work as derived from NTM NEXT: Space does not
 * violate these additional terms, provided it is clearly distinguished from
 * the official release and does not imply endorsement. Ports are encouraged
 * to acknowledge NTM NEXT: Space as their upstream project and provide a
 * link to it.
 */

package com.hbmspace.api.tile;

import com.hbm.capability.Binding;
import com.hbm.capability.ForeignBridges;
import com.hbmspace.dim.CelestialBody;
import com.hbmspace.dim.orbit.OrbitalStation;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;

public interface PropulsionHandler {
    final class Attachment implements Binding {
        private final PropulsionHandler engine;
        private boolean attached;

        public Attachment(PropulsionHandler engine) {
            this.engine = engine;
            ForeignBridges.of(engine.getBlockEntity()).bind(this);
        }

        public void decide() {
            BlockEntity be = engine.getBlockEntity();
            boolean wanted = CelestialBody.inOrbit(be.getLevel()) && engine.isFacingPrograde();
            if (wanted && !attached) OrbitalStation.addPropulsion(engine);
            if (!wanted && attached) OrbitalStation.removePropulsion(engine);
            attached = wanted;
        }

        @Override
        public void sever() {
            if (attached) OrbitalStation.removePropulsion(engine);
            attached = false;
        }

        @Override
        public void rearm(BlockEntity be) {
            decide();
        }
    }

    BlockEntity getBlockEntity();

    boolean isFacingPrograde();

    boolean canPerformBurn(int shipMass, double deltaV);

    void addErrors(List<Component> errors);

    float getThrust();

    int startBurn();

    int endBurn();
}
