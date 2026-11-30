package ru.mipt.bit.platformer.model;

public final class HeavyTankState implements TankState {
    @Override
    public float movementSpeedMultiplier() { return 1f / 3f; }

    @Override
    public float reloadSpeedMultiplier() { return 1f; }

    @Override
    public boolean canShoot() { return false; }
}
