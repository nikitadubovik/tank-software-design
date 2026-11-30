package ru.mipt.bit.platformer.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class ProjectileSimulation {
    private static final double POSITION_EPS = 1e-6;
    private final GameLevel level;

    ProjectileSimulation(GameLevel level) {
        this.level = level;
    }

    void advance(float deltaTime, boolean advanceOthers) {
        if (!Float.isFinite(deltaTime) || deltaTime < 0f) {
            throw new IllegalArgumentException("Некорректный интервал времени: " + deltaTime);
        }
        resolveContacts();
        double remaining = deltaTime;
        if (remaining == 0.0 && advanceOthers) {
            advanceOtherObjects(0f);
            resolveContacts();
        }
        while (remaining > 0.0) {
            List<Bullet> bullets = bullets();
            double step = remaining;
            for (int i = 0; i < bullets.size(); i++) {
                Bullet first = bullets.get(i);
                step = Math.min(step, first.timeToNextCell());
                for (int j = i + 1; j < bullets.size(); j++) {
                    step = Math.min(step, meetingTime(first, bullets.get(j)));
                }
            }
            if (advanceOthers && !bullets.isEmpty()) {
                for (GameObject object : level.getObjects()) {
                    if (!(object instanceof Bullet)) {
                        double change = object.timeUntilOccupancyChange();
                        if (change > 0.0) {
                            step = Math.min(step, change);
                        }
                    }
                }
            }
            for (Bullet bullet : bullets) {
                bullet.advance(step);
            }
            if (advanceOthers) {
                advanceOtherObjects((float) step);
            }
            resolveContacts();
            remaining = Math.max(0.0, remaining - step);
        }
    }

    private void advanceOtherObjects(float deltaTime) {
        for (GameObject object : level.getObjects()) {
            if (!(object instanceof Bullet) && level.contains(object)) {
                object.live(deltaTime);
            }
        }
    }

    private List<Bullet> bullets() {
        List<Bullet> result = new ArrayList<>();
        for (GameObject object : level.getObjects()) {
            if (object instanceof Bullet) {
                result.add((Bullet) object);
            }
        }
        return result;
    }

    private static boolean samePosition(Bullet a, Bullet b) {
        return Math.abs(a.x() - b.x()) <= POSITION_EPS && Math.abs(a.y() - b.y()) <= POSITION_EPS;
    }

    private static double meetingTime(Bullet a, Bullet b) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double vx = a.vx() - b.vx();
        double vy = a.vy() - b.vy();
        if (vx == 0.0 && vy == 0.0) {
            return Double.POSITIVE_INFINITY;
        }
        double t = Math.abs(vx) >= Math.abs(vy) ? dx / vx : dy / vy;
        if (t <= 0.0 || Math.abs(dx - vx * t) > POSITION_EPS || Math.abs(dy - vy * t) > POSITION_EPS) {
            return Double.POSITIVE_INFINITY;
        }
        return t;
    }

    void resolveContacts() {
        List<Bullet> bullets = bullets();
        Set<Bullet> removed = new LinkedHashSet<>();
        for (int i = 0; i < bullets.size(); i++) {
            Bullet first = bullets.get(i);
            if (!level.isInside(first.getPosition())) {
                removed.add(first);
                continue;
            }
            for (int j = i + 1; j < bullets.size(); j++) {
                Bullet second = bullets.get(j);
                if (level.isInside(second.getPosition()) && samePosition(first, second)) {
                    removed.add(first);
                    removed.add(second);
                }
            }
        }
        Map<GameObject, Integer> damage = new LinkedHashMap<>();
        List<GameObject> targets = level.getObjects();
        for (Bullet bullet : bullets) {
            if (removed.contains(bullet) || !bullet.atCellCenter()) {
                continue;
            }
            for (GameObject target : targets) {
                if (!(target instanceof Bullet) && target.occupies(bullet.getPosition())) {
                    removed.add(bullet);
                    damage.merge(target, bullet.getDamage(), Integer::sum);
                    break;
                }
            }
        }
        for (Bullet bullet : removed) {
            level.remove(bullet);
        }
        for (Map.Entry<GameObject, Integer> hit : damage.entrySet()) {
            if (level.contains(hit.getKey())) {
                hit.getKey().onHit(hit.getValue(), level);
            }
        }
    }
}
