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

package com.hbmspace.handler;

import com.hbm.blocks.machine.MiningLaserBlock;
import com.hbm.blocks.multiblock.MultiblockCoreBlock.PlacementTarget;
import com.hbm.blocks.multiblock.MultiblockCoreBlock;
import com.hbm.blocks.multiblock.MultiblockLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

public final class SpaceMultiblockPlacement {
    private SpaceMultiblockPlacement() {}

    public static PlacementTarget target(
            MultiblockCoreBlock block, BlockPos clicked, Direction face, float yaw) {
        boolean horizontal = face.getAxis().isHorizontal();
        Direction facing = horizontal ? face : block.placementDirection(yaw);
        Direction direction = block.getDirModified(facing);
        MultiblockLayout.Placement placement = block.placement();
        if (horizontal) {
            int[] rotated =
                    MultiblockLayout.Placement.rotateDimensions(placement.dimensions(), direction);
            BlockPos core =
                    clicked.relative(face, rotated[face.getOpposite().ordinal()])
                            .above(placement.heightOffset());
            return new PlacementTarget(core, direction);
        }
        BlockPos core =
                clicked.relative(facing, -placement.offset()).above(placement.heightOffset());
        if (face == Direction.DOWN && !(block instanceof MiningLaserBlock)) {
            int[] dimensions = placement.dimensions();
            core = core.below(dimensions[0] + dimensions[1]);
        }
        return new PlacementTarget(core, direction);
    }
}
