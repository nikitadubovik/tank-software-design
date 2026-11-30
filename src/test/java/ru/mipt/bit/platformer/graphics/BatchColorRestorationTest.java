package ru.mipt.bit.platformer.graphics;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;
import ru.mipt.bit.platformer.model.GridPosition;
import ru.mipt.bit.platformer.model.Tank;
import java.lang.reflect.Proxy;
import static org.junit.jupiter.api.Assertions.*;

class BatchColorRestorationTest {
    private static final float ORIGINAL = Float.intBitsToFloat(0x7e123456);
    private static final class FakeBatch {
        float packed = ORIGINAL;
        boolean fail;
        final Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(),
                new Class<?>[]{Batch.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getPackedColor": return packed;
                        case "setPackedColor": packed = (Float) args[0]; return null;
                        case "setColor": packed = 123f; return null;
                        case "draw":
                            if (fail) { throw new IllegalStateException("draw failed"); }
                            return null;
                        default: throw new UnsupportedOperationException(method.getName());
                    }
                });
    }

    private static Tank tank() { return new Tank(new GridPosition(1, 1), 0.4f); }

    private static BoundedRenderable tankRenderer() {
        TileGrid grid = new TileGrid() {
            public void placeAtTileCenter(Rectangle rectangle, GridPosition cell) { }
            public void placeBetweenTileCenters(Rectangle rectangle, GridPosition from, GridPosition to, float progress) { }
        };
        return new TankRenderer(tank(), grid, new TextureRegion(), Color.RED);
    }

    private static BoundedRenderable bar(boolean visible) {
        BoundedRenderable delegate = new BoundedRenderable() {
            public Rectangle getBounds() { return new Rectangle(0f, 0f, 128f, 128f); }
            public void render(Batch batch) { }
        };
        return new HealthBarDecorator(delegate, tank(), new HealthBarVisibility(visible), null);
    }

    private static void assertRestoresColor(BoundedRenderable renderer) {
        FakeBatch fake = new FakeBatch();
        renderer.render(fake.batch);
        assertEquals(Float.floatToRawIntBits(ORIGINAL), Float.floatToRawIntBits(fake.packed));
        fake.fail = true;
        assertThrows(IllegalStateException.class, () -> renderer.render(fake.batch));
        assertEquals(Float.floatToRawIntBits(ORIGINAL), Float.floatToRawIntBits(fake.packed));
    }

    @Test
    void tankRestoresTintEvenWhenDrawingThrows() { assertRestoresColor(tankRenderer()); }

    @Test
    void barRestoresTintEvenWhenDrawingThrows() { assertRestoresColor(bar(true)); }

    @Test
    void invisibleBarDoesNotChangeBatch() {
        FakeBatch fake = new FakeBatch();
        fake.fail = true;
        bar(false).render(fake.batch);
        assertEquals(Float.floatToRawIntBits(ORIGINAL), Float.floatToRawIntBits(fake.packed));
    }
}
