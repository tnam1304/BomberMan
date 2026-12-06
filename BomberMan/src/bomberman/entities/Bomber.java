package bomberman.entities;

import bomberman.managers.GameConfig;
import bomberman.entities.tiles.Tile;
import bomberman.enums.Direction;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;

import java.util.List;
import java.util.Set;

public class Bomber extends DynamicEntity {

    private static final int CORNER_SLIDE_TOLERANCE = 18;
    private static final int MAX_LIVES = 3;
    private static final int MAX_SPEED = 5;
    private static final long INVINCIBLE_TIME = 2_000_000_000L;

    private int lives = MAX_LIVES;
    private long invincibleUntil = 0;

    private int maxBombs = 1;
    private int flameRange = 1;

    public Bomber(int x, int y, Image img) {
        super(x, y, img, GameConfig.PLAYER_SPEED);
    }

    public void handleInput(Set<KeyCode> input) {
        if (input.contains(KeyCode.LEFT) || input.contains(KeyCode.A)) {
            direction = Direction.LEFT;
        } else if (input.contains(KeyCode.RIGHT) || input.contains(KeyCode.D)) {
            direction = Direction.RIGHT;
        } else if (input.contains(KeyCode.UP) || input.contains(KeyCode.W)) {
            direction = Direction.UP;
        } else if (input.contains(KeyCode.DOWN) || input.contains(KeyCode.S)) {
            direction = Direction.DOWN;
        } else {
            direction = Direction.NONE;
        }
    }

    public void update(List<Entity> entities, List<Bomb> bombs) {
        Rectangle2D currentBounds = getBoundary();
        for (Bomb bomb : bombs) {
            if (bomb.isPassableByOwner() && !currentBounds.intersects(bomb.getBoundary())) {
                bomb.setPassableByOwner(false);
            }
        }

        if (direction == Direction.NONE) {
            return;
        }

        int dx = 0;
        int dy = 0;

        switch (direction) {
            case LEFT -> dx = -speed;
            case RIGHT -> dx = speed;
            case UP -> dy = -speed;
            case DOWN -> dy = speed;
            default -> {}
        }

        int tileSize = GameConfig.TILE_SIZE;

        // 1. Nếu hướng đi thẳng thông thoáng -> di chuyển và tự căn thẳng hàng vào giữa hành lang
        if (!checkCollision(x + dx, y + dy, entities, bombs)) {
            x += dx;
            y += dy;

            // Tự động căn đều giữa 2 bên tường khi đi dọc hoặc đi ngang
            if (dy != 0) {
                int centerX = Math.round((float) x / tileSize) * tileSize;
                int diffX = centerX - x;
                if (diffX != 0 && Math.abs(diffX) <= 6) {
                    int alignStep = Integer.signum(diffX) * Math.min(2, Math.abs(diffX));
                    if (!checkCollision(x + alignStep, y, entities, bombs)) {
                        x += alignStep;
                    }
                }
            } else if (dx != 0) {
                int centerY = Math.round((float) y / tileSize) * tileSize;
                int diffY = centerY - y;
                if (diffY != 0 && Math.abs(diffY) <= 6) {
                    int alignStep = Integer.signum(diffY) * Math.min(2, Math.abs(diffY));
                    if (!checkCollision(x, y + alignStep, entities, bombs)) {
                        y += alignStep;
                    }
                }
            }
            return;
        }

        // 2. Nếu bị vướng mép góc gạch khi rẽ -> tự động trượt vào khe hở (Corner Sliding)
        if (dx != 0) {
            int targetY = Math.round((float) y / tileSize) * tileSize;
            int diffY = targetY - y;

            if (diffY != 0 && Math.abs(diffY) <= CORNER_SLIDE_TOLERANCE) {
                int slideStep = Integer.signum(diffY) * Math.min(speed, Math.abs(diffY));
                if (!checkCollision(x, y + slideStep, entities, bombs)) {
                    y += slideStep;
                    if (!checkCollision(x + dx, y, entities, bombs)) {
                        x += dx;
                    }
                }
            }
        } else if (dy != 0) {
            int targetX = Math.round((float) x / tileSize) * tileSize;
            int diffX = targetX - x;

            if (diffX != 0 && Math.abs(diffX) <= CORNER_SLIDE_TOLERANCE) {
                int slideStep = Integer.signum(diffX) * Math.min(speed, Math.abs(diffX));
                if (!checkCollision(x + slideStep, y, entities, bombs)) {
                    x += slideStep;
                    if (!checkCollision(x, y + dy, entities, bombs)) {
                        y += dy;
                    }
                }
            }
        }
    }

    private boolean checkCollision(int nextX, int nextY, List<Entity> entities, List<Bomb> bombs) {
        int size = GameConfig.TILE_SIZE;
        int margin = 3;
        Rectangle2D nextBounds = new Rectangle2D(
                nextX + margin,
                nextY + margin,
                size - margin * 2,
                size - margin * 2
        );

        for (Entity entity : entities) {
            if (entity instanceof Tile tile && tile.isCollideable()) {
                if (nextBounds.intersects(entity.getBoundary())) {
                    return true;
                }
            }
        }

        for (Bomb bomb : bombs) {
            if (!bomb.isExploded() && !bomb.isPassableByOwner()) {
                if (nextBounds.intersects(bomb.getBoundary())) {
                    return true;
                }
            }
        }

        return false;
    }

    public boolean hurt() {
        long currentTime = System.nanoTime();
        if (isInvulnerable() || !isAlive()) {
            return false;
        }

        lives--;
        if (lives <= 0) {
            lives = 0;
            setAlive(false);
        } else {
            invincibleUntil = currentTime + INVINCIBLE_TIME;
        }
        return true;
    }

    public boolean isInvulnerable() {
        return System.nanoTime() < invincibleUntil;
    }

    public int getLives() {
        return lives;
    }

    public void increaseMaxBombs() {
        maxBombs++;
    }

    public void increaseFlameRange() {
        flameRange++;
    }

    public void increaseSpeed() {
        if (speed < MAX_SPEED) {
            speed++;
        }
    }

    public int getMaxBombs() {
        return maxBombs;
    }

    public int getFlameRange() {
        return flameRange;
    }

    public int getSpeed() {
        return speed;
    }

    @Override
    public void move() {
    }

    @Override
    public void update() {
    }

    @Override
    public void render(GraphicsContext gc) {
        if (isInvulnerable()) {
            long elapsed = System.nanoTime();
            if ((elapsed / 150_000_000L) % 2 == 0) {
                return;
            }
        }

        if (img != null) {
            double spriteWidth = 30;
            double spriteHeight = 34;
            double offsetX = (GameConfig.TILE_SIZE - spriteWidth) / 2.0;
            double offsetY = (GameConfig.TILE_SIZE - spriteHeight) / 2.0 - 1;

            gc.drawImage(img, x + offsetX, y + offsetY, spriteWidth, spriteHeight);
        } else {
            gc.setFill(Color.BLACK);
            gc.fillRect(x, y, GameConfig.TILE_SIZE, GameConfig.TILE_SIZE);
        }
    }
}