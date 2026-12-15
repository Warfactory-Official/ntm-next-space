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

package com.hbmspace.fabric.mixin;

import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.impl.resource.pack.ModPackResourcesUtil;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModPackResourcesUtil.class, remap = false)
public abstract class MixinAutoEnabledPacks {
    @Inject(method = "refreshAutoEnabledPacks", at = @At("TAIL"))
    private static void hbmspace$baseOverrides(
            List<Pack> enabled, Map<String, Pack> available, CallbackInfo ci) {
        int base = -1, space = -1;
        for (int i = 0; i < enabled.size(); i++) {
            Pack pack = enabled.get(i);
            if (!((net.fabricmc.fabric.impl.resource.pack.FabricPack) (pack)).fabric$isHidden())
                continue;
            if (pack.getId().equals("hbm")) base = i;
            else if (pack.getId().equals("hbmspace")) space = i;
        }
        if (space >= 0 && base > space) {
            Pack addon = enabled.remove(space);
            enabled.add(base, addon);
        }
    }
}
