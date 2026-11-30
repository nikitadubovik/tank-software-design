package ru.mipt.bit.platformer.model;

public class Bullet implements GameObject {
    private final GameLevel level;
    private final Direction direction;
    private final BulletSettings settings;
    private GridPosition position;
    private GridPosition destination;
    private double progress;

    public Bullet(GameLevel level, GridPosition start, Direction direction, BulletSettings settings) {
        this.level = level;
        this.direction = direction;
        this.settings = settings;
        this.position = start;
        this.destination = start.move(direction);
    }

    public GridPosition getPosition() { return position; }
    public GridPosition getDestination() { return destination; }
    public float getMovementProgress() { return (float) progress; }
    public Direction getDirection() { return direction; }
    public int getDamage() { return settings.getDamage(); }

    @Override
    public boolean occupies(GridPosition cell) {
        return position.equals(cell) || destination.equals(cell);
    }

    double x() { return position.getX() + progress * direction.getDeltaX(); }
    double y() { return position.getY() + progress * direction.getDeltaY(); }
    double vx() { return direction.getDeltaX() / (double) settings.getCellDuration(); }
    double vy() { return direction.getDeltaY() / (double) settings.getCellDuration(); }
    boolean atCellCenter() { return progress == 0.0; }
    double timeToNextCell() { return (1.0 - progress) * settings.getCellDuration(); }

    void advance(double elapsed) {
        double nextProgress = progress + elapsed / settings.getCellDuration();
        if (nextProgress >= 1.0 - 1e-6) {
            position = destination;
            destination = position.move(direction);
            progress = 0.0;
        } else {
            progress = nextProgress;
        }
    }

    public boolean resolveContact() {
        return level.resolveProjectileContact(this);
    }

    @Override
    public void live(float deltaTime) {
        if (level.contains(this)) {
            level.advanceProjectiles(deltaTime);
        }
    }

    @Override
    public void onHit(int damage, GameLevel level) {
        level.remove(this);
    }
}
