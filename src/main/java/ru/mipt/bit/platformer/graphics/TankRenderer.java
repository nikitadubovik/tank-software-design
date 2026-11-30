package ru.mipt.bit.platformer.graphics;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import ru.mipt.bit.platformer.model.Tank;

import static ru.mipt.bit.platformer.util.GdxGameUtils.createBoundingRectangle;
import static ru.mipt.bit.platformer.util.GdxGameUtils.drawTextureRegionUnscaled;

public class TankRenderer implements BoundedRenderable {
    private final Tank tank;
    private final TileGrid grid;
    private final TextureRegion graphics;
    private final Rectangle rectangle;
    private final Color tint;

    public TankRenderer(Tank tank, TileGrid grid, TextureRegion graphics, Color tint) {
        this.tank = tank;
        this.grid = grid;
        this.graphics = graphics;
        this.rectangle = createBoundingRectangle(graphics);
        this.tint = tint;
    }

    @Override
    public Rectangle getBounds() { return rectangle; }

    @Override
    public void render(Batch batch) {
        grid.placeBetweenTileCenters(rectangle, tank.getPosition(), tank.getDestination(), tank.getMovementProgress());
        float previousColor = batch.getPackedColor();
        try {
            batch.setColor(tint);
            drawTextureRegionUnscaled(batch, graphics, rectangle, tank.getDirection().getAngle());
        } finally {
            batch.setPackedColor(previousColor);
        }
    }
}
