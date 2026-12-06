package bomberman.entities.enemies;

import bomberman.managers.GameAssets;
import bomberman.entities.Bomb;
import bomberman.entities.Bomber;
import bomberman.entities.Entity;
import javafx.scene.canvas.GraphicsContext;

import java.util.List;

public class WanderEnemy extends Enemy {

    public WanderEnemy(int x, int y) {
        super(x, y, 1);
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
        gc.drawImage(GameAssets.ENEMY_RED, x + 1, y, 30, 32);
    }
}