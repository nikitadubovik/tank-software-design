package ru.mipt.bit.platformer.model;

public final class HealthBasedTankStatePolicy implements TankStatePolicy {
    private static final TankState LIGHT = new LightTankState();
    private static final TankState MEDIUM = new MediumTankState();
    private static final TankState HEAVY = new HeavyTankState();

    @Override
    public TankState resolve(int health, int maxHealth, TankState previous) {
        if (maxHealth <= 0 || 100L * health < 15L * maxHealth) {
            return HEAVY;
        }
        if (100L * health > 70L * maxHealth) {
            return LIGHT;
        }
        return MEDIUM;
    }
}
