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

package com.hbmspace.mixin;

import com.hbmspace.dim.CelestialHandler;
import com.hbmspace.dim.SolarSystemWorldSavedData;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer implements SolarSystemWorldSavedData.Carrier {
    @Unique private SolarSystemWorldSavedData hbmspace$solarSystem;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void hbmspace$loadSolarSystem(CallbackInfo ci) {
        hbmspace$solarSystem =
                ((MinecraftServer) (Object) this)
                        .getDataStorage()
                        .computeIfAbsent(SolarSystemWorldSavedData.TYPE);
    }

    @Override
    public SolarSystemWorldSavedData hbmspace$solarSystem() {
        return hbmspace$solarSystem;
    }

    @Inject(
            method = "tickServer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/server/MinecraftServer;tickChildren(Ljava/util/function/BooleanSupplier;)V"),
            require = 1)
    private void hbmspace$simulationTickStart(BooleanSupplier haveTime, CallbackInfo ci) {
        CelestialHandler.onSimulationTickStart((MinecraftServer) (Object) this);
    }
}
