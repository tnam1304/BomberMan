package bomberman;

import bomberman.entities.*;
import bomberman.entities.enemies.Enemy;
import bomberman.entities.Bomb;
import bomberman.entities.items.Item;
import bomberman.enums.GameState;
import bomberman.factories.EnemyFactory;
import bomberman.graphics.GameRenderer;
import bomberman.managers.*;
import bomberman.map.MapLoader;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

import java.util.*;

public class Main extends Application {

    public static final int TILE_SIZE = GameConfig.TILE_SIZE;
    public static final int WIDTH = GameConfig.WIDTH;
    public static final int HEIGHT = GameConfig.HEIGHT;

    private GraphicsContext gc;
    private final GameRenderer renderer = new GameRenderer();

    // Mặc định ẩn HOW TO PLAY khi mới mở game, bấm H mới hiện
    private boolean showHelpInMenu = false;

    private final Set<KeyCode> inputKeys = new HashSet<>();

    private List<Entity> entities = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();

    private Bomber player;

    private GameState gameState = GameState.MENU;

    private boolean spaceWasDown = false;

    private int score = 0;
    private int highScore = 0;

    private int currentLevel = 1;

    private int exitX = -1;
    private int exitY = -1;
    private Stage primaryStage;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        primaryStage = stage;

        Canvas canvas = new Canvas(WIDTH, HEIGHT);
        gc = canvas.getGraphicsContext2D();

        Group root = new Group(canvas);
        root.setFocusTraversable(true);

        Scene scene = new Scene(root);

        scene.setOnKeyPressed(e -> {
            KeyCode key = e.getCode();
            if (!inputKeys.contains(key)) {
                handleGameKey(key);
            }
            inputKeys.add(key);
        });

        scene.setOnKeyReleased(e -> inputKeys.remove(e.getCode()));

        highScore = HighScoreManager.loadHighScore();
        SoundManager.getInstance().playMenuBgm();

        stage.setTitle("Bomberman Game");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();

        root.requestFocus();

        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                update();
                render();
            }
        };

        timer.start();
    }

    private void handleGameKey(KeyCode key) {
        switch (gameState) {
            case MENU -> {
                if (key == KeyCode.N) {
                    startGame(1, true);
                } else if (key == KeyCode.C) {
                    int savedLevel = GameProgressManager.loadProgress();
                    startGame(savedLevel, false);
                } else if (key == KeyCode.H) {
                    showHelpInMenu = !showHelpInMenu;
                } else if (key == KeyCode.M) {
                    SoundManager.getInstance().toggleMute();
                }
            }

            case PLAYING -> {
                if (key == KeyCode.P || key == KeyCode.ESCAPE) {
                    gameState = GameState.PAUSED;
                    inputKeys.clear();
                } else if (key == KeyCode.M) {
                    SoundManager.getInstance().toggleMute();
                }
            }

            case PAUSED -> {
                if (key == KeyCode.P || key == KeyCode.ESCAPE) {
                    gameState = GameState.PLAYING;
                    inputKeys.clear();
                } else if (key == KeyCode.R) {
                    startGame(1, true);
                } else if (key == KeyCode.M) {
                    returnToMenu();
                }
            }

            case GAME_OVER, VICTORY -> {
                if (key == KeyCode.R || key == KeyCode.ENTER) {
                    startGame(1, true);
                } else if (key == KeyCode.M) {
                    returnToMenu();
                }
            }
        }
    }

    private void returnToMenu() {
        inputKeys.clear();
        showHelpInMenu = false;
        gameState = GameState.MENU;
        SoundManager.getInstance().playMenuBgm();
    }

    private void startGame(int level, boolean resetScore) {
        String[] mapPaths = {
                "res/levels/level1.txt",
                "res/levels/level2.txt",
                "res/levels/level3.txt"
        };

        if (level < 1 || level > mapPaths.length) {
            return;
        }

        MapLoader.LevelData data = MapLoader.loadMap(mapPaths[level - 1]);

        if (data == null) {
            System.err.println("Không thể tải bản đồ!");
            return;
        }

        currentLevel = level;
        entities = data.entities;

        enemies.clear();
        bombs.clear();
        items.clear();
        inputKeys.clear();

        if (resetScore) {
            score = 0;
        }

        spaceWasDown = false;

        player = new Bomber(data.playerX, data.playerY, GameAssets.PLAYER);

        exitX = data.exitX;
        exitY = data.exitY;

        for (MapLoader.EnemySpawn spawn : data.enemySpawns) {
            enemies.add(EnemyFactory.createEnemy(spawn.type, spawn.x, spawn.y));
        }

        gameState = GameState.PLAYING;
        SoundManager.getInstance().playGameBgm();
    }

    private void update() {
        if (gameState != GameState.PLAYING) {
            return;
        }

        if (!player.isAlive()) {
            triggerGameOver();
            return;
        }

        player.handleInput(inputKeys);
        player.update(entities, bombs);

        boolean spaceDown = inputKeys.contains(KeyCode.SPACE);

        if (spaceDown && !spaceWasDown && bombs.size() < player.getMaxBombs()) {
            int bombX = Math.round((float) player.getX() / TILE_SIZE) * TILE_SIZE;
            int bombY = Math.round((float) player.getY() / TILE_SIZE) * TILE_SIZE;

            boolean occupied = false;
            for (Bomb bomb : bombs) {
                if (!bomb.isExploded() && bomb.getX() == bombX && bomb.getY() == bombY) {
                    occupied = true;
                    break;
                }
            }

            if (!occupied) {
                bombs.add(new Bomb(bombX, bombY, player.getFlameRange()));
                SoundManager.getInstance().playSfx("place_bomb");
            }
        }

        spaceWasDown = spaceDown;

        updateBombs();
        updateEnemies();
        updateItems();

        for (Entity entity : entities) {
            entity.update();
        }

        if (!player.isAlive()) {
            triggerGameOver();
            return;
        }

        if (gameState == GameState.PLAYING) {
            checkLevelCompletion();
        }
    }

    private void triggerGameOver() {
        gameState = GameState.GAME_OVER;
        saveHighScore();
        SoundManager.getInstance().stopBgm();
        SoundManager.getInstance().playSfx("gameover");
    }

    private void updateBombs() {
        Queue<Bomb> newlyExploded = new LinkedList<>();

        for (Bomb bomb : bombs) {
            boolean wasExploded = bomb.isExploded();
            bomb.update(entities);
            if (!wasExploded && bomb.isExploded()) {
                newlyExploded.add(bomb);
                SoundManager.getInstance().playSfx("explosion");
            }
        }

        while (!newlyExploded.isEmpty()) {
            Bomb current = newlyExploded.poll();
            for (Bomb other : bombs) {
                if (other != current && !other.isExploded() && current.hits(other.getBoundary())) {
                    other.explodeNow(entities);
                    newlyExploded.add(other);
                    SoundManager.getInstance().playSfx("explosion");
                }
            }
        }

        for (Bomb bomb : bombs) {
            int destroyedBricks = bomb.takeDestroyedBrickCount();
            score += destroyedBricks * 10;

            items.addAll(bomb.takeDroppedItems());

            if (bomb.hits(player.getBoundary()) && player.hurt()) {
                SoundManager.getInstance().playSfx("hurt");
            }

            for (Enemy enemy : enemies) {
                if (enemy.isAlive() && bomb.hits(enemy.getBoundary())) {
                    enemy.setAlive(false);
                    score += 100;
                    SoundManager.getInstance().playSfx("enemy_die");
                }
            }
        }

        bombs.removeIf(Bomb::isFinished);
    }

    private void updateEnemies() {
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive()) {
                continue;
            }

            enemy.update(entities, bombs, player);

            if (enemy.damagesPlayerOnContact() && enemy.getBoundary().intersects(player.getBoundary())) {
                if (player.hurt()) {
                    SoundManager.getInstance().playSfx("hurt");
                }
            }
        }
    }

    private void updateItems() {
        List<Item> itemsToRemove = new ArrayList<>();

        for (Item item : items) {
            if (player.getBoundary().intersects(item.getBoundary())) {
                item.applyEffect(player);
                score += 25;
                itemsToRemove.add(item);
                SoundManager.getInstance().playSfx("item");
            }
        }

        items.removeAll(itemsToRemove);
    }

    private void saveHighScore() {
        if (score > highScore) {
            highScore = score;
            HighScoreManager.saveHighScore(highScore);
        }
    }

    private void checkLevelCompletion() {
        boolean allEnemiesDead = true;

        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) {
                allEnemiesDead = false;
                break;
            }
        }

        if (!allEnemiesDead) {
            return;
        }

        Rectangle2D exitBounds = new Rectangle2D(exitX, exitY, TILE_SIZE, TILE_SIZE);

        if (player.getBoundary().intersects(exitBounds)) {
            saveHighScore();
            SoundManager.getInstance().playSfx("win");

            if (currentLevel < 3) {
                int nextLevel = currentLevel + 1;
                GameProgressManager.saveProgress(nextLevel);
                startGame(nextLevel, false);
            } else {
                GameProgressManager.saveProgress(1);
                gameState = GameState.VICTORY;
                SoundManager.getInstance().stopBgm();
            }
        }
    }

    private void render() {
        renderer.render(
                gc, gameState, showHelpInMenu,
                player, entities, items, enemies, bombs,
                exitX, exitY, score, highScore, currentLevel
        );
    }
}