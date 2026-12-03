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

import com.hbm.blocks.multiblock.MultiblockCoreBlock.PlacementTarget;
import com.hbm.blocks.multiblock.MultiblockCoreBlock;
import com.hbmspace.handler.SpaceMultiblockPlacement;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiblockCoreBlock.class)
public abstract class MixinBlockMultiblockCore {
    @ModifyReturnValue(method = "playerPlacement", at = @At("RETURN"))
    private PlacementTarget hbmspace$anchor(
            PlacementTarget original, BlockPos clicked, @Nullable Direction face, Player player) {
        if (face == null) return original;
        var block = (MultiblockCoreBlock) (Object) this;
        return SpaceMultiblockPlacement.target(block, clicked, face, player.getYRot());
    }
}
