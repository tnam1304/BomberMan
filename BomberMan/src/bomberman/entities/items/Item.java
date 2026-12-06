package bomberman.entities.items;

import bomberman.managers.GameConfig;
import bomberman.entities.Bomber;
import bomberman.entities.Entity;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

public abstract class Item extends Entity {

    public Item(int x, int y, Image img) {
        super(x, y, img);
    }

    public abstract void applyEffect(Bomber player);

    @Override
    public void update() {
    }

    @Override
    public final void render(GraphicsContext gc) {
        if (img != null) {
            double itemSize = 26;
            double offset = (GameConfig.TILE_SIZE - itemSize) / 2.0;
            gc.drawImage(img, x + offset, y + offset, itemSize, itemSize);
        }
    }
}