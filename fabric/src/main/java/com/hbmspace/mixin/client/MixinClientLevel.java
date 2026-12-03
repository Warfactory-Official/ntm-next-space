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

package com.hbmspace.mixin.client;

import com.hbmspace.client.sky.Meteors;
import com.hbmspace.client.sky.SkyWeather;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ClientLevel.class)
public abstract class MixinClientLevel implements SkyWeather {
    @Unique private float hbmspace$storm;
    @Unique private float hbmspace$flash;
    @Unique private final List<Meteors.Meteor> hbmspace$meteors = new ArrayList<>();

    @Override
    public float hbmspace$storm() {
        return hbmspace$storm;
    }

    @Override
    public void hbmspace$storm(float smoothed) {
        hbmspace$storm = smoothed;
    }

    @Override
    public float hbmspace$flash() {
        return hbmspace$flash;
    }

    @Override
    public void hbmspace$flash(float flash) {
        hbmspace$flash = flash;
    }

    @Override
    public List<Meteors.Meteor> hbmspace$meteors() {
        return hbmspace$meteors;
    }
}
