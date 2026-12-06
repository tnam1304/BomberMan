package bomberman.factories;

import bomberman.entities.enemies.*;
import bomberman.enums.EnemyType;

public class EnemyFactory {

    public static Enemy createEnemy(EnemyType type, int x, int y) {
        return switch (type) {
            case WANDER -> new WanderEnemy(x, y);
            case CHASING -> new ChasingEnemy(x, y);
            case GHOST -> new GhostEnemy(x, y);
            case FLAME_TRAP -> new FlameTrapEnemy(x, y);
        };
    }
}