package ru.mipt.bit.platformer.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProjectileSimulationTest {
    private static final BulletSettings SETTINGS = new BulletSettings(25, 0.1f);

    private static Bullet add(GameLevel level, int x, int y, Direction direction) {
        return add(level, x, y, direction, SETTINGS);
    }

    private static Bullet add(GameLevel level, int x, int y, Direction direction, BulletSettings settings) {
        Bullet bullet = new Bullet(level, new GridPosition(x, y), direction, settings);
        level.add(bullet);
        return bullet;
    }

    @Test
    void equalTotalTimeProducesSameFlightAcrossDifferentPartitions() {
        float[][] partitions = {{0.35f}, {0.1f, 0.1f, 0.1f, 0.05f}, {0f, 0.03f, 0.12f, 0.2f}};
        for (float[] parts : partitions) {
            GameLevel level = new GameLevel(20, 8);
            Bullet bullet = add(level, 1, 1, Direction.RIGHT);
            for (float part : parts) { level.tick(part); }
            assertEquals(new GridPosition(4, 1), bullet.getPosition());
            assertEquals(new GridPosition(5, 1), bullet.getDestination());
            assertEquals(0.5f, bullet.getMovementProgress(), 1e-5f);
        }
    }

    @Test
    void exactCellArrivalIsStableUnderFloatRounding() {
        for (float[] parts : new float[][]{{1.3f}, {0.5f, 0.8f}, {0.7f, 0.6f}}) {
            GameLevel level = new GameLevel(30, 8);
            Bullet bullet = add(level, 1, 1, Direction.RIGHT);
            for (float part : parts) { level.tick(part); }
            assertEquals(new GridPosition(14, 1), bullet.getPosition());
            assertEquals(0f, bullet.getMovementProgress(), 1e-5f);
        }
    }

    @Test
    void firstLiveUsesTimeImmediately() {
        GameLevel level = new GameLevel(10, 8);
        Bullet bullet = add(level, 1, 1, Direction.RIGHT);
        bullet.live(0.04f);
        assertEquals(0.4f, bullet.getMovementProgress(), 1e-5f);
    }

    @Test
    void adjacentBulletsAtSameSpeedDoNotCollideInEitherInsertionOrder() {
        for (boolean reverse : new boolean[]{false, true}) {
            GameLevel level = new GameLevel(20, 8);
            Bullet back = new Bullet(level, new GridPosition(1, 1), Direction.RIGHT, SETTINGS);
            Bullet front = new Bullet(level, new GridPosition(2, 1), Direction.RIGHT, SETTINGS);
            level.add(reverse ? front : back);
            level.add(reverse ? back : front);
            level.tick(0f);
            assertTrue(level.contains(back));
            assertTrue(level.contains(front));
            level.tick(0.35f);
            assertTrue(level.contains(back));
            assertTrue(level.contains(front));
            assertEquals(new GridPosition(4, 1), back.getPosition());
            assertEquals(new GridPosition(5, 1), front.getPosition());
        }
    }

    @Test
    void headOnBulletsMeetBetweenCellsAtTheCorrectTime() {
        for (boolean reverse : new boolean[]{false, true}) {
            GameLevel level = new GameLevel(10, 8);
            Bullet first = new Bullet(level, new GridPosition(2, 1), Direction.RIGHT, SETTINGS);
            Bullet second = new Bullet(level, new GridPosition(3, 1), Direction.LEFT, SETTINGS);
            level.add(reverse ? second : first);
            level.add(reverse ? first : second);
            level.tick(0f);
            level.tick(0.04f);
            assertTrue(level.contains(first));
            assertTrue(level.contains(second));
            level.tick(0.01f);
            assertFalse(level.contains(first));
            assertFalse(level.contains(second));
        }
    }

    @Test
    void fasterBulletCatchesSlowerOne() {
        GameLevel level = new GameLevel(20, 8);
        Bullet fast = add(level, 1, 1, Direction.RIGHT);
        Bullet slow = add(level, 2, 1, Direction.RIGHT, new BulletSettings(25, 0.2f));
        level.tick(0.19f);
        assertTrue(level.contains(fast));
        assertTrue(level.contains(slow));
        level.tick(0.02f);
        assertFalse(level.contains(fast));
        assertFalse(level.contains(slow));
    }

    @Test
    void perpendicularBulletsMeetOnlyAtTheSameTime() {
        GameLevel level = new GameLevel(10, 8);
        Bullet horizontal = add(level, 1, 2, Direction.RIGHT);
        Bullet vertical = add(level, 2, 1, Direction.UP);
        level.tick(0.1f);
        assertFalse(level.contains(horizontal));
        assertFalse(level.contains(vertical));

        level = new GameLevel(10, 8);
        horizontal = add(level, 1, 2, Direction.RIGHT);
        vertical = add(level, 2, 0, Direction.UP);
        level.tick(0.25f);
        assertTrue(level.contains(horizontal));
        assertTrue(level.contains(vertical));
    }

    @Test
    void largeIntervalDoesNotSkipTreeOrDamageTankBehindIt() {
        for (float[] parts : new float[][]{{0.5f}, {0.1f, 0.4f}, {0.05f, 0.05f, 0.2f, 0.2f}}) {
            GameLevel level = new GameLevel(10, 8);
            Tank tank = new Tank(new GridPosition(5, 1), 0.4f);
            level.add(tank);
            level.add(new Tree(new GridPosition(3, 1)));
            Bullet bullet = add(level, 1, 1, Direction.RIGHT);
            for (float part : parts) { level.tick(part); }
            assertFalse(level.contains(bullet));
            assertEquals(100, tank.getHealth());
        }
    }

    @Test
    void tankDamageAndMovementUseTheSameEventTime() {
        for (float[] parts : new float[][]{{0.4f}, {0.1f, 0.1f, 0.2f}, {0.03f, 0.37f}}) {
            GameLevel level = new GameLevel(10, 8);
            Tank tank = new Tank(new GridPosition(3, 1), 0.4f, 100, SETTINGS, 0.5f);
            level.add(tank);
            tank.onHit(20, level);
            tank.move(Direction.UP, level);
            Bullet bullet = add(level, 2, 1, Direction.RIGHT);
            for (float part : parts) { level.tick(part); }
            assertFalse(level.contains(bullet));
            assertEquals(55, tank.getHealth());
            assertEquals(0.625f, tank.getMovementProgress(), 1e-5f);
        }
    }
}
