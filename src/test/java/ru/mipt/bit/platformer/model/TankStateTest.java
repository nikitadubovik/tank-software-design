package ru.mipt.bit.platformer.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TankStateTest {
    private static final float DURATION = 0.4f;
    private static final BulletSettings BULLET = new BulletSettings(25, 0.1f);

    private static Tank tank(GameLevel level, int health) {
        Tank tank = new Tank(new GridPosition(1, 1), DURATION, health, BULLET, 0.5f);
        level.add(tank);
        return tank;
    }

    @Test
    void boundariesAreRelativeToInitialHealth() {
        GameLevel level = new GameLevel(10, 8);
        Tank tank = tank(level, 80);
        tank.onHit(23, level);
        assertTrue(tank.getState() instanceof LightTankState);
        tank.onHit(1, level);
        assertTrue(tank.getState() instanceof MediumTankState);
        tank.onHit(44, level);
        assertTrue(tank.getState() instanceof MediumTankState);
        tank.onHit(1, level);
        assertTrue(tank.getState() instanceof HeavyTankState);
    }

    @Test
    void lightMovesAtOriginalSpeed() {
        GameLevel level = new GameLevel(10, 8);
        Tank tank = tank(level, 100);
        tank.onHit(29, level);
        tank.move(Direction.RIGHT, level);
        tank.live(DURATION);
        assertEquals(new GridPosition(2, 1), tank.getPosition());
    }

    @Test
    void mediumMovesAtHalfSpeedAndCanShoot() {
        GameLevel level = new GameLevel(10, 8);
        Tank tank = tank(level, 100);
        tank.onHit(30, level);
        tank.move(Direction.RIGHT, level);
        tank.live(DURATION);
        assertEquals(0.5f, tank.getMovementProgress(), 1e-6f);
        tank.live(DURATION);
        assertFalse(tank.isMoving());
        tank.shoot(level);
        assertTrue(level.getObjects().stream().anyMatch(o -> o instanceof Bullet));
    }

    @Test
    void heavyMovesAtOneThirdSpeedAndCannotShoot() {
        GameLevel level = new GameLevel(10, 8);
        Tank tank = tank(level, 100);
        tank.onHit(86, level);
        tank.shoot(level);
        assertFalse(tank.isReloading());
        assertEquals(1, level.getObjects().size());
        tank.move(Direction.RIGHT, level);
        tank.live(DURATION);
        assertEquals(1f / 3f, tank.getMovementProgress(), 1e-6f);
        tank.live(2 * DURATION);
        assertFalse(tank.isMoving());
    }

    @Test
    void damageDuringMovementChangesSpeedWithoutResettingProgress() {
        GameLevel level = new GameLevel(10, 8);
        Tank tank = tank(level, 100);
        tank.move(Direction.RIGHT, level);
        tank.live(0.2f);
        tank.onHit(30, level);
        tank.live(0.2f);
        assertEquals(0.75f, tank.getMovementProgress(), 1e-6f);
        tank.live(0.2f);
        assertFalse(tank.isMoving());
    }

    @Test
    void newStateCanChangeSpeedAndReloadRateWithoutChangingTank() {
        GameLevel level = new GameLevel(10, 8);
        Tank tank = tank(level, 100);
        tank.setState(new TankState() {
            public float movementSpeedMultiplier() { return 2f; }
            public float reloadSpeedMultiplier() { return 2f; }
            public boolean canShoot() { return true; }
        });
        tank.move(Direction.RIGHT, level);
        tank.live(0.2f);
        assertFalse(tank.isMoving());
        tank.shoot(level);
        tank.live(0.24f);
        assertTrue(tank.isReloading());
        tank.live(0.01f);
        assertFalse(tank.isReloading());
    }
}
