void torexVacuumGrowth() {
    precise double coreGrowth = 0.15LF / 1.5LF * parameters.scale;
    precise double torusGrowth = 0.05LF / 1.5LF * parameters.scale;
    control.coreHeight += coreGrowth;
    control.torusWidth += torusGrowth;
    control.rollerSize = control.torusWidth * 0.8LF;
    control.convectionHeight = control.coreHeight + control.rollerSize;
    int maxHeat = 75;
    int remaining = maxHeat - (maxHeat * int(flw_tick)) / parameters.maxAge;
    precise double heat = double(remaining) * parameters.scale * parameters.scale;
    control.heat = heat;
    control.tick = flw_tick;
}
