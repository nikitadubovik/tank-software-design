package ru.mipt.bit.platformer.model;

public interface TankState {
    float movementSpeedMultiplier();
    float reloadSpeedMultiplier();
    boolean canShoot();
}
