package ru.mipt.bit.platformer.model;

import java.util.Objects;

public class Tank implements GameObject, Damageable {
    private static final int DEFAULT_HEALTH = 100;
    private static final BulletSettings DEFAULT_BULLET = new BulletSettings(25, 0.1f);
    private static final float DEFAULT_RELOAD_DURATION = 0.5f;

    private final float movementDuration;
    private final BulletSettings bulletSettings;
    private final float reloadDuration;
    private final int maxHealth;
    private final TankStatePolicy statePolicy;
    private TankState state;
    private GridPosition position;
    private GridPosition destination;
    private double movementProgress = 1.0;
    private Direction direction = Direction.RIGHT;
    private int health;
    private double reloadLeft;

    public Tank(GridPosition initialPosition, float movementDuration) {
        this(initialPosition, movementDuration, DEFAULT_HEALTH, DEFAULT_BULLET, DEFAULT_RELOAD_DURATION);
    }

    public Tank(GridPosition initialPosition, float movementDuration, int health,
                BulletSettings bulletSettings, float reloadDuration) {
        this(initialPosition, movementDuration, health, bulletSettings, reloadDuration,
                new HealthBasedTankStatePolicy());
    }

    public Tank(GridPosition initialPosition, float movementDuration, int health,
                BulletSettings bulletSettings, float reloadDuration, TankStatePolicy statePolicy) {
        if (!Float.isFinite(movementDuration) || movementDuration <= 0f) {
            throw new IllegalArgumentException("Время переезда должно быть положительным: " + movementDuration);
        }
        if (health < 0) {
            throw new IllegalArgumentException("Жизни не могут быть отрицательными: " + health);
        }
        if (!Float.isFinite(reloadDuration) || reloadDuration < 0f) {
            throw new IllegalArgumentException("Время перезарядки не может быть отрицательным: " + reloadDuration);
        }
        this.position = initialPosition;
        this.destination = initialPosition;
        this.movementDuration = movementDuration;
        this.health = health;
        this.maxHealth = health;
        this.bulletSettings = bulletSettings;
        this.reloadDuration = reloadDuration;
        this.statePolicy = Objects.requireNonNull(statePolicy);
        setState(statePolicy.resolve(health, maxHealth, null));
    }

    public GridPosition getPosition() { return position; }
    public GridPosition getDestination() { return destination; }
    public float getMovementProgress() { return (float) movementProgress; }
    public Direction getDirection() { return direction; }
    public TankState getState() { return state; }

    public void setState(TankState state) {
        Objects.requireNonNull(state);
        if (!Float.isFinite(state.movementSpeedMultiplier()) || state.movementSpeedMultiplier() <= 0f
                || !Float.isFinite(state.reloadSpeedMultiplier()) || state.reloadSpeedMultiplier() <= 0f) {
            throw new IllegalArgumentException("Множители скорости должны быть положительными");
        }
        this.state = state;
    }

    @Override
    public int getHealth() { return health; }
    @Override
    public int getMaxHealth() { return maxHealth; }
    public boolean isDestroyed() { return health < 0; }
    public boolean isMoving() { return movementProgress < 1.0; }
    public boolean isReloading() { return reloadLeft > 0.0; }

    @Override
    public boolean occupies(GridPosition cell) {
        return position.equals(cell) || destination.equals(cell);
    }

    public void move(Direction newDirection, ObstacleMap obstacles) {
        if (isDestroyed() || isMoving()) {
            return;
        }
        GridPosition candidate = position.move(newDirection);
        if (obstacles.isFree(candidate)) {
            destination = candidate;
            movementProgress = 0.0;
        }
        direction = newDirection;
    }

    public void shoot(GameLevel level) {
        if (isDestroyed() || isMoving() || isReloading() || !state.canShoot()) {
            return;
        }
        reloadLeft = reloadDuration;
        GridPosition start = position.move(direction);
        if (level.isInside(start)) {
            Bullet bullet = new Bullet(level, start, direction, bulletSettings);
            level.add(bullet);
            bullet.resolveContact();
        }
    }

    @Override
    public double timeUntilOccupancyChange() {
        return isMoving() ? (1.0 - movementProgress) * movementDuration / state.movementSpeedMultiplier()
                : Double.POSITIVE_INFINITY;
    }

    @Override
    public void live(float deltaTime) {
        if (isDestroyed()) {
            return;
        }
        reloadLeft = Math.max(0.0, reloadLeft - (double) deltaTime * state.reloadSpeedMultiplier());
        if (reloadLeft < 1e-7) {
            reloadLeft = 0.0;
        }
        movementProgress = Math.min(1.0, movementProgress + (double) deltaTime * state.movementSpeedMultiplier() / movementDuration);
        if (movementProgress >= 1.0 - 1e-7) {
            movementProgress = 1.0;
            position = destination;
        }
    }

    @Override
    public void onHit(int damage, GameLevel level) {
        health -= damage;
        if (isDestroyed()) {
            level.remove(this);
        } else {
            setState(statePolicy.resolve(health, maxHealth, state));
        }
    }
}
