/*
 * SPDX-FileCopyrightText: 2026 movblock <admin@movblock.mov>
 * SPDX-FileCopyrightText: 2024-2026 George Paton
 * SPDX-License-Identifier: LGPL-3.0-only
 *
 * Copyright (C) 2026 movblock. All rights reserved.
 * Copyright (C) 2024-2026 George Paton. All rights reserved.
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

package com.hbmspace.dim.orbit;

import com.hbmspace.api.tile.PropulsionHandler;
import com.hbmspace.blockentity.machine.OrbitalStationBlockEntity;
import com.hbmspace.blocks.StationBlocksSpace;
import com.hbmspace.dim.CelestialBody;
import com.hbmspace.dim.SolarSystem.AstroMetric;
import com.hbmspace.dim.SolarSystem;
import com.hbmspace.dim.SolarSystemWorldSavedData;
import com.hbmspace.dim.WorldProviderCelestial;
import com.hbmspace.entity.missile.RideableRocketEntity.RocketState;
import com.hbmspace.entity.missile.RideableRocketEntity;
import com.hbmspace.items.VOTVdriveItem.Destination;
import com.hbmspace.util.SkyColumns;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Utf8String;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

public class OrbitalStation {

    public String name = "";

    public CelestialBody orbiting;
    public CelestialBody target;

    private double eclipseAmount;

    public StationState state = StationState.ORBIT;
    public int stateTimer;
    public int maxStateTimer = 100;

    public boolean hasStation = false;

    public int dX;
    public int dZ;

    public boolean hasEngines = true;
    public List<BlockPos> errorsAt = new ArrayList<>();
    public int errorTimer;

    public float gravityMultiplier = 1;

    public enum StationState {
        ORBIT,
        LEAVING,
        TRANSFER,
        ARRIVING,
    }

    private @Nullable OrbitalStationBlockEntity mainPort;
    private final LinkedHashMap<BlockPos, OrbitalStationBlockEntity> ports = new LinkedHashMap<>();
    private int portIndex = 0;

    private final Set<PropulsionHandler> engines = new LinkedHashSet<>();

    public static OrbitalStation clientStation =
            new OrbitalStation(CelestialBody.getBody(Level.OVERWORLD));
    public static List<OrbitalStation> orbitingStations = new ArrayList<>();

    public static final int STATION_SIZE = 1024;
    public static final int BUFFER_SIZE = 256;
    public static final int WARNING_SIZE = 32;

    private static final int SHIP_MASS = 200_000;

    public OrbitalStation(CelestialBody orbiting) {
        this.orbiting = orbiting;
        this.target = orbiting;
    }

    public OrbitalStation(CelestialBody orbiting, int x, int z) {
        this(orbiting);
        this.dX = x;
        this.dZ = z;
    }

    public void travelTo(CelestialBody target) {
        if (state != StationState.ORBIT) return;
        if (!canTravel(orbiting, target)) return;

        setState(StationState.LEAVING, getLeaveTime());
        this.target = target;
    }

    public void update(Level level) {
        if (!level.isClientSide()) {
            eclipseAmount = -1;

            if (state == StationState.LEAVING) {
                if (stateTimer > maxStateTimer) {
                    setState(StationState.TRANSFER, getTransferTime());
                }
            } else if (state == StationState.TRANSFER) {
                if (stateTimer > maxStateTimer) {
                    setState(StationState.ARRIVING, getArriveTime());
                    orbiting = target;
                }
            } else if (state == StationState.ARRIVING) {
                if (stateTimer > maxStateTimer) {
                    setState(StationState.ORBIT, 0);
                }
            }

            SolarSystemWorldSavedData.get(level).setDirty();

            hasEngines = !engines.isEmpty();

            errorTimer--;
            if (errorTimer <= 0) {
                errorsAt = new ArrayList<>();
                errorTimer = 0;
            }
        }

        stateTimer++;
    }

    private boolean canTravel(CelestialBody from, CelestialBody to) {
        if (engines.isEmpty()) return false;

        double deltaV = SolarSystem.getDeltaVBetween(from, to);
        float totalThrust = getTotalThrust();

        boolean canTravel = true;
        errorsAt = new ArrayList<>();

        for (PropulsionHandler engine : engines) {
            float massPortion = engine.getThrust() / totalThrust;
            if (!engine.canPerformBurn(Math.round(SHIP_MASS * massPortion), deltaV)) {
                canTravel = false;
                errorsAt.add(engine.getBlockEntity().getBlockPos());
                errorTimer = 100;
            }
        }

        return canTravel;
    }

    private float getTotalThrust() {
        float thrust = 0;
        for (PropulsionHandler engine : engines) {
            thrust += engine.getThrust();
        }
        return thrust;
    }

    private int getLeaveTime() {
        int leaveTime = 20;
        for (PropulsionHandler engine : engines) {
            int time = engine.startBurn();
            if (time > leaveTime) leaveTime = time;
        }
        return leaveTime;
    }

    private int getArriveTime() {
        int arriveTime = 20;
        for (PropulsionHandler engine : engines) {
            int time = engine.endBurn();
            if (time > arriveTime) arriveTime = time;
        }
        return arriveTime;
    }

    private int getTransferTime() {
        if (mainPort == null) return -1;

        int size = calculateSize();
        double distance =
                SolarSystem.calculateDistanceBetweenTwoBodies(
                        mainPort.getLevel(), orbiting, target);
        float thrust = getTotalThrust();

        return calculateTransferTime(distance, size, thrust);
    }

    public static int calculateTransferTime(double distance, int size, float thrust) {
        return (int) (Math.log(1 + (distance * size / thrust * 100)) * 150);
    }

    public void setState(StationState state, int timeUntilNext) {
        this.state = state;
        stateTimer = 0;
        maxStateTimer = timeUntilNext;
    }

    public int engineCount() {
        return engines.size();
    }

    public boolean recallPod(Destination destination) {
        if (!hasStation) return false;
        if (destination.body().getBody() != orbiting) return false;

        for (OrbitalStationBlockEntity port : ports.values()) {
            RideableRocketEntity rocket = port.getDocked();

            if (rocket == null || rocket.isRemoved() || !rocket.isReusable()) continue;

            RocketState state = rocket.getState();
            if (state != RocketState.AWAITING && state != RocketState.LANDED) continue;
            if (rocket.getFirstPassenger() != null) continue;

            rocket.recallPod(destination);
            return true;
        }

        return false;
    }

    public static void addPropulsion(PropulsionHandler propulsion) {
        BlockEntity be = propulsion.getBlockEntity();
        BlockPos pos = be.getBlockPos();
        getStationFromPosition(be.getLevel(), pos.getX(), pos.getZ()).engines.add(propulsion);
    }

    public static void removePropulsion(PropulsionHandler propulsion) {
        BlockEntity be = propulsion.getBlockEntity();
        BlockPos pos = be.getBlockPos();
        getStationFromPosition(be.getLevel(), pos.getX(), pos.getZ()).engines.remove(propulsion);
    }

    public void addPort(OrbitalStationBlockEntity port) {
        ports.put(port.getBlockPos(), port);
        if (port.isCore()) mainPort = port;
    }

    public void removePort(OrbitalStationBlockEntity port) {
        ports.remove(port.getBlockPos());
        if (mainPort == port) mainPort = null;
    }

    public @Nullable OrbitalStationBlockEntity getPort() {
        if (ports.isEmpty()) return null;

        int index = 0;
        for (OrbitalStationBlockEntity port : ports.values()) {
            if (!port.hasDocked && !port.isReserved) {
                portIndex = index;
                return port;
            }
            index++;
        }

        portIndex++;
        if (portIndex >= ports.size()) portIndex = 0;

        return new ArrayList<>(ports.values()).get(portIndex);
    }

    public static @Nullable OrbitalStationBlockEntity getPort(Level level, int x, int z) {
        return getStationFromPosition(level, x, z).getPort();
    }

    private static final Direction[] HORIZONTALS = {
        Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };

    public int calculateSize() {
        if (mainPort == null) return 0;
        Level level = mainPort.getLevel();
        BlockPos origin = mainPort.getBlockPos();

        int minX, maxX;
        int minZ, maxZ;
        minX = maxX = origin.getX();
        minZ = maxZ = origin.getZ();

        ArrayDeque<BlockPos> stack = new ArrayDeque<>();
        stack.push(origin);

        HashSet<BlockPos> visited = new HashSet<>();

        while (!stack.isEmpty()) {
            BlockPos pos = stack.pop();
            visited.add(pos);

            if (pos.getX() < minX) minX = pos.getX();
            if (pos.getX() > maxX) maxX = pos.getX();
            if (pos.getZ() < minZ) minZ = pos.getZ();
            if (pos.getZ() > maxZ) maxZ = pos.getZ();

            for (Direction dir : HORIZONTALS) {
                BlockPos nextPos = pos.relative(dir);

                if (!visited.contains(nextPos) && isInStation(level, origin, nextPos)) {
                    stack.push(nextPos);
                }
            }
        }

        return (maxX - minX + 1) * (maxZ - minZ + 1);
    }

    private static boolean isInStation(Level level, BlockPos origin, BlockPos pos) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
        if (chunk != null
                && SkyColumns.lowestSourceY(chunk, pos.getX(), pos.getZ()) > level.getMinY() + 1) {
            return true;
        }
        return Math.abs(pos.getX() - origin.getX()) < 5 && Math.abs(pos.getZ() - origin.getZ()) < 5;
    }

    public double getUnscaledProgress(float partialTicks) {
        if (state == StationState.ORBIT) return 0;
        return Mth.clamp(((double) stateTimer + partialTicks) / (double) maxStateTimer, 0, 1);
    }

    public double getTransferProgress(float partialTicks) {
        if (state != StationState.TRANSFER) return 0;
        return easeInOutCirc(getUnscaledProgress(partialTicks));
    }

    public double getEclipseAmount(Level level) {
        if (eclipseAmount > -1) return eclipseAmount;

        double sunSize = SolarSystem.calculateSunSize(orbiting);

        double progress = getTransferProgress(0);

        List<AstroMetric> metrics;

        if (state == StationState.ORBIT) {
            double altitude = WorldProviderOrbit.getOrbitalAltitude(orbiting);
            metrics = SolarSystem.calculateMetricsFromSatellite(level, 0, orbiting, altitude);
        } else {
            double fromAlt = WorldProviderOrbit.getOrbitalAltitude(orbiting);
            double toAlt = WorldProviderOrbit.getOrbitalAltitude(target);
            metrics =
                    SolarSystem.calculateMetricsBetweenSatelliteOrbits(
                            level, 0, orbiting, target, fromAlt, toAlt, progress);

            double sunTargetSize = SolarSystem.calculateSunSize(target);
            sunSize = sunSize + progress * (sunTargetSize - sunSize);
        }

        eclipseAmount =
                WorldProviderCelestial.getEclipseFactor(
                        metrics, sunSize, SolarSystem.MAX_APPARENT_SIZE_ORBIT);

        return eclipseAmount;
    }

    private static double easeInOutCirc(double t) {
        return t < 0.5
                ? (1 - Math.sqrt(1 - Math.pow(2 * t, 3))) / 2
                : (Math.sqrt(1 - Math.pow(-2 * t + 2, 3)) + 1) / 2;
    }

    public static OrbitalStation getStationFromPosition(Level level, int x, int z) {
        SolarSystemWorldSavedData data = SolarSystemWorldSavedData.get(level);
        OrbitalStation station = data.getStationFromPosition(x, z);

        if (station == null) {
            station =
                    data.addStation(
                            Mth.floor((float) x / STATION_SIZE),
                            Mth.floor((float) z / STATION_SIZE),
                            CelestialBody.getBody(Level.OVERWORLD));
        }

        return station;
    }

    public static OrbitalStation getStation(Level level, int x, int z) {
        return getStationFromPosition(level, x * STATION_SIZE, z * STATION_SIZE);
    }

    public void serialize(ByteBuf buf) {
        Utf8String.write(buf, orbiting.name, Short.MAX_VALUE);
        Utf8String.write(buf, target.name, Short.MAX_VALUE);
        buf.writeInt(state.ordinal());
        buf.writeInt(stateTimer);
        buf.writeInt(maxStateTimer);
        buf.writeBoolean(hasEngines);
        buf.writeFloat(gravityMultiplier);

        Utf8String.write(buf, name, Short.MAX_VALUE);

        buf.writeInt(errorsAt.size());
        for (BlockPos error : errorsAt) {
            buf.writeLong(error.asLong());
        }
    }

    public static OrbitalStation deserialize(ByteBuf buf) {
        OrbitalStation station =
                new OrbitalStation(CelestialBody.getBody(Utf8String.read(buf, Short.MAX_VALUE)));
        station.target = CelestialBody.getBody(Utf8String.read(buf, Short.MAX_VALUE));
        int stateId = buf.readInt();
        if (stateId < 0 || stateId >= StationState.values().length) {
            throw new DecoderException("Invalid orbital station state: " + stateId);
        }
        station.state = StationState.values()[stateId];
        station.stateTimer = buf.readInt();
        station.maxStateTimer = buf.readInt();
        station.hasEngines = buf.readBoolean();
        station.gravityMultiplier = buf.readFloat();

        station.name = Utf8String.read(buf, Short.MAX_VALUE);

        int count = buf.readInt();
        if (count < 0 || count > buf.readableBytes() / Long.BYTES) {
            throw new DecoderException("Invalid orbital station error count: " + count);
        }
        for (int i = 0; i < count; i++) {
            station.errorsAt.add(BlockPos.of(buf.readLong()));
        }

        return station;
    }

    public static void spawn(ServerLevel level, int x, int z) {
        BlockPos core = new BlockPos(x, 127, z);
        if (level.getBlockState(core).is(StationBlocksSpace.ORBITAL_STATION.get())) return;

        StationBlocksSpace.ORBITAL_STATION.get().placeAssembled(level, core, Direction.NORTH);
    }

    public static void addStation(Level level, int x, int z, CelestialBody body) {
        SolarSystemWorldSavedData data = SolarSystemWorldSavedData.get(level);
        OrbitalStation station = data.getStationFromPosition(x * STATION_SIZE, z * STATION_SIZE);

        if (station == null) {
            station = data.addStation(x, z, body);
        }

        station.orbiting = station.target = body;
        station.hasStation = true;
    }
}
