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

import com.hbmspace.dim.SpaceDimensions;
import com.hbmspace.dim.WorldProviderCelestial;
import com.hbmspace.dim.duna.DunaDustStorm;
import com.hbmspace.handler.atmosphere.ChunkAtmosphereHandler.LevelAtmosphere;
import com.hbmspace.handler.atmosphere.ChunkAtmosphereHandler;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Level.class)
public abstract class MixinLevel
        implements WorldProviderCelestial.EclipseCache, ChunkAtmosphereHandler.Carrier {
    @Unique private long hbmspace$eclipseTime = Long.MIN_VALUE;
    @Unique private double hbmspace$eclipseAmount;
    @Unique private @Nullable LevelAtmosphere hbmspace$atmosphere;

    @Override
    public long hbmspace$eclipseTime() {
        return hbmspace$eclipseTime;
    }

    @Override
    public double hbmspace$eclipseAmount() {
        return hbmspace$eclipseAmount;
    }

    @Override
    public void hbmspace$eclipse(long time, double amount) {
        hbmspace$eclipseTime = time;
        hbmspace$eclipseAmount = amount;
    }

    @Override
    public @Nullable LevelAtmosphere hbmspace$atmosphere() {
        return hbmspace$atmosphere;
    }

    @Override
    public void hbmspace$setAtmosphere(LevelAtmosphere atmosphere) {
        hbmspace$atmosphere = atmosphere;
    }

    @ModifyReturnValue(method = "isBrightOutside", at = @At("RETURN"))
    private boolean hbmspace$stormNight(boolean bright) {
        Level level = (Level) (Object) this;
        if (!bright || level.dimension() != SpaceDimensions.DUNA) return bright;
        float intensity =
                level instanceof ServerLevel server
                        ? DunaDustStorm.get(server).intensity
                        : DunaDustStorm.clientIntensity;
        return !(intensity >= 0.2F);
    }
}
