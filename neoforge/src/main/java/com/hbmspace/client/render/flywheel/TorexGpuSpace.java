/*
 * SPDX-FileCopyrightText: 2026 movblock <admin@movblock.mov>
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright (C) 2026 movblock. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * You may not use this file under the Apache License except in
 * compliance with that License. You may obtain a copy at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the Apache License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the Apache License for the specific language governing permissions
 * and limitations under the License.
 */

package com.hbmspace.client.render.flywheel;

import com.hbm.client.render.flywheel.TorexGpuSimulation;
import com.hbm.entity.effect.NukeTorexEntity.TorexType;
import com.hbmspace.entity.effect.TorexAntimatter;
import com.hbmspace.entity.effect.TorexTypesSpace;
import com.hbmspace.entity.effect.TorexVacuum;
import java.util.List;
import net.minecraft.resources.Identifier;

public final class TorexGpuSpace {
    private TorexGpuSpace() {}

    public static void register() {
        var initialize = Identifier.fromNamespaceAndPath("hbm", "torex/initialize.comp");
        var frame = Identifier.fromNamespaceAndPath("hbm", "torex/frame.comp");
        TorexGpuSimulation.registerRecipe(
                torex -> torex.selectedSimulation() instanceof TorexVacuum,
                new TorexGpuSimulation.Recipe(
                        initialize,
                        Identifier.fromNamespaceAndPath("hbmspace", "torex/vacuum_tick.comp"),
                        frame,
                        Identifier.fromNamespaceAndPath(
                                "hbmspace", "torex/vacuum_effects_tick.comp"),
                        TorexGpuSpace::encodeKind,
                        TorexGpuSpace::decodeKind,
                        List.of(
                                "TOREX_CUSTOM_COLOUR",
                                "TOREX_CUSTOM_PREPARE",
                                "TOREX_CUSTOM_UPDATE",
                                "TOREX_CUSTOM_FINISH"),
                        true));
        TorexGpuSimulation.registerRecipe(
                torex ->
                        torex.selectedSimulation() == null
                                && torex.getTorexType() == TorexAntimatter.TYPE,
                new TorexGpuSimulation.Recipe(
                        initialize,
                        Identifier.fromNamespaceAndPath("hbmspace", "torex/antimatter_tick.comp"),
                        frame,
                        Identifier.fromNamespaceAndPath("hbm", "torex/effects_tick.comp"),
                        TorexGpuSimulation::encodeBaseKind,
                        TorexGpuSimulation::decodeBaseKind,
                        List.of("TOREX_CUSTOM_COLOUR"),
                        true));
    }

    private static int encodeKind(TorexType kind) {
        if (kind == TorexTypesSpace.STARFISH) return 4;
        return TorexGpuSimulation.encodeBaseKind(kind);
    }

    private static TorexType decodeKind(int kind) {
        if (kind == 4) return TorexTypesSpace.STARFISH;
        return TorexGpuSimulation.decodeBaseKind(kind);
    }
}
