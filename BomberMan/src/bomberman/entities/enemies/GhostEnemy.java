package bomberman.entities.enemies;

import bomberman.managers.GameAssets;
import bomberman.entities.*;
import bomberman.entities.Bomb;
import bomberman.entities.tiles.Brick;
import bomberman.entities.tiles.Tile;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.List;

public class GhostEnemy extends Enemy {

    public GhostEnemy(int x, int y) {
        super(x, y, 1);
        this.changeDirectionAfter = 90;
    }

    // Đa hình: Ghost đi xuyên qua gạch mềm (Brick), chỉ bị chặn bởi tường đá (Wall)
    @Override
    protected boolean canPassThrough(Tile tile) {
        return tile instanceof Brick;
    }

    // Bóng ma lướt qua cả bom
    @Override
    protected boolean canPassThroughBomb() {
        return true;
    }

    @Override
    public void update(List<Entity> entities, List<Bomb> bombs, Bomber player) {
        moveRandomly(entities, bombs);
    }

    @Override
    public void render(GraphicsContext gc) {
        if (!alive) {
            return;
        }
        gc.save();
        // Vẽ hào quang tím ma quái + hiệu ứng mờ xuyên vật thể
        gc.setFill(Color.rgb(180, 80, 255, 0.35));
        gc.fillOval(x + 2, y + 2, 28, 28);

        gc.setGlobalAlpha(0.65);
        gc.drawImage(GameAssets.ENEMY_BLUE, x + 1, y, 30, 32);
        gc.restore();
    }
}