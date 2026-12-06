import bomberman.entities.Bomb;
import bomberman.entities.Bomber;
import bomberman.entities.Entity;
import bomberman.entities.enemies.*;
import bomberman.entities.items.BombItem;
import bomberman.entities.items.FlameItem;
import bomberman.entities.items.SpeedItem;
import bomberman.entities.tiles.Brick;
import bomberman.entities.tiles.Wall;
import bomberman.enums.EnemyType;
import bomberman.factories.EnemyFactory;
import bomberman.managers.GameConfig;
import bomberman.managers.SoundManager;
import bomberman.map.MapLoader;
import javafx.application.Platform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BombermanGameTest {

    @BeforeAll
    public static void initJavaFX() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException ignored) {
            // Bỏ qua nếu JavaFX Toolkit đã được khởi tạo trước đó
        }
    }

    // 1. Kiểm thử Singleton Pattern của SoundManager
    @Test
    public void testSoundManagerSingleton() {
        SoundManager s1 = SoundManager.getInstance();
        SoundManager s2 = SoundManager.getInstance();
        assertNotNull(s1);
        assertSame(s1, s2, "SoundManager phải trả về duy nhất 1 instance (Singleton)");
    }

    // 2. Kiểm thử Factory Pattern tạo đúng 4 loại kẻ địch
    @Test
    public void testEnemyFactoryCreation() {
        Enemy wander = EnemyFactory.createEnemy(EnemyType.WANDER, 64, 64);
        Enemy chaser = EnemyFactory.createEnemy(EnemyType.CHASING, 96, 64);
        Enemy ghost = EnemyFactory.createEnemy(EnemyType.GHOST, 128, 64);
        Enemy trap = EnemyFactory.createEnemy(EnemyType.FLAME_TRAP, 160, 64);

        assertTrue(wander instanceof WanderEnemy);
        assertTrue(chaser instanceof ChasingEnemy);
        assertTrue(ghost instanceof GhostEnemy);
        assertTrue(trap instanceof FlameTrapEnemy);
    }

    // 3. Kiểm thử đa hình của các vật phẩm (Item) lên Bomber
    @Test
    public void testItemsEffectOnBomber() {
        Bomber player = new Bomber(32, 32, null);
        int initialBombs = player.getMaxBombs();
        int initialFlame = player.getFlameRange();
        int initialSpeed = player.getSpeed();

        new BombItem(32, 32).applyEffect(player);
        new FlameItem(32, 32).applyEffect(player);
        new SpeedItem(32, 32).applyEffect(player);

        assertEquals(initialBombs + 1, player.getMaxBombs(), "BombItem phải tăng maxBombs thêm 1");
        assertEquals(initialFlame + 1, player.getFlameRange(), "FlameItem phải tăng flameRange thêm 1");
        assertEquals(initialSpeed + 1, player.getSpeed(), "SpeedItem phải tăng speed thêm 1");
    }

    // 4. Kiểm thử logic Bomber nhận sát thương và bất tử tạm thời
    @Test
    public void testBomberDamageAndInvulnerability() {
        Bomber player = new Bomber(32, 32, null);
        assertEquals(3, player.getLives());

        // Trúng đòn lần 1 -> mất 1 mạng và bật trạng thái bất tử 2 giây
        assertTrue(player.hurt());
        assertEquals(2, player.getLives());
        assertTrue(player.isInvulnerable());

        // Trúng đòn ngay lập tức khi đang bất tử -> không mất mạng
        assertFalse(player.hurt());
        assertEquals(2, player.getLives());
    }

    // 5. Kiểm thử Bom nổ phá gạch mềm (Brick) và bị chặn bởi tường đá (Wall)
    // 5. Kiểm thử Bom nổ tạo vùng lửa trúng gạch mềm (Brick) và bị chặn bởi tường đá (Wall)
    @Test
    public void testBombExplosionDestroysBrickOnly() {
        List<Entity> entities = new ArrayList<>();
        Wall wall = new Wall(32, 64, null);          // Tường đá ngay phía dưới bom (32, 32)
        Brick brick = new Brick(64, 32, null);       // Gạch mềm ngay bên phải bom (32, 32)
        Brick behindWall = new Brick(32, 96, null);  // Gạch mềm nằm sau lưng tường đá
        entities.add(wall);
        entities.add(brick);
        entities.add(behindWall);

        Bomb bomb = new Bomb(32, 32, 2);
        bomb.explodeNow(entities);

        assertTrue(bomb.isExploded(), "Bom phải chuyển sang trạng thái đã nổ");
        assertTrue(bomb.hits(brick.getBoundary()), "Tia lửa phải chạm tới gạch mềm nằm trong tầm nổ");
        assertFalse(bomb.hits(behindWall.getBoundary()), "Tia lửa phải bị chặn lại bởi tường đá, không xuyên qua được");
    }

    // 6. Kiểm thử MapLoader đọc bản đồ Level 1
    @Test
    public void testMapLoaderLevel1() {
        MapLoader.LevelData data = MapLoader.loadMap("res/levels/level1.txt");
        assertNotNull(data);
        assertEquals(1, data.level);
        assertEquals(15, GameConfig.BOARD_ROWS);
        assertEquals(27, GameConfig.BOARD_COLS);
        assertTrue(data.playerX >= 0 && data.playerY >= 0);
        assertTrue(data.exitX >= 0 && data.exitY >= 0);
        assertFalse(data.enemySpawns.isEmpty());
    }
}