package ru.mipt.bit.platformer.model;

public final class MediumTankState implements TankState {
    @Override
    public float movementSpeedMultiplier() { return 0.5f; }

    @Override
    public float reloadSpeedMultiplier() { return 1f; }

    @Override
    public boolean canShoot() { return true; }
}
