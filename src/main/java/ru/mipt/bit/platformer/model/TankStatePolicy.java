package ru.mipt.bit.platformer.model;

public interface TankStatePolicy {
    TankState resolve(int health, int maxHealth, TankState previous);
}
