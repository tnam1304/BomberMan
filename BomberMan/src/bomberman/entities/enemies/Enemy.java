package bomberman.entities.enemies;

import bomberman.managers.GameConfig;
import bomberman.entities.*;
import bomberman.entities.Bomb;
import bomberman.entities.tiles.Tile;
import bomberman.enums.Direction;
import javafx.geometry.Rectangle2D;

import java.util.List;

public abstract class Enemy extends DynamicEntity {

    protected int moveCounter = 0;
    protected int changeDirectionAfter = 60;

    public Enemy(int x, int y, int speed) {
        super(x, y, null, speed);
        this.direction = Direction.LEFT;
    }

    // Phương thức đa hình cốt lõi: mọi lớp con tự cài đặt hành vi cập nhật
    public abstract void update(List<Entity> entities, List<Bomb> bombs, Bomber player);

    // Hook method: mặc định không đi xuyên qua bất kỳ Tile nào
    protected boolean canPassThrough(Tile tile) {
        return false;
    }

    // Hook method: mặc định không đi xuyên qua Bom
    protected boolean canPassThroughBomb() {
        return false;
    }

    // Hook method: mặc định chạm vào Bomber là gây sát thương
    public boolean damagesPlayerOnContact() {
        return true;
    }

    protected void moveRandomly(List<Entity> entities, List<Bomb> bombs) {
        moveCounter++;
        if (moveCounter >= changeDirectionAfter) {
            changeDirection();
            moveCounter = 0;
        }

        int nextX = x;
        int nextY = y;

        switch (direction) {
            case LEFT -> nextX -= speed;
            case RIGHT -> nextX += speed;
            case UP -> nextY -= speed;
            case DOWN -> nextY += speed;
            default -> {}
        }

        if (!checkCollision(nextX, nextY, entities, bombs)) {
            x = nextX;
            y = nextY;
        } else {
            changeDirection();
        }
    }

    protected boolean checkCollision(int nextX, int nextY, List<Entity> entities, List<Bomb> bombs) {
        int size = GameConfig.TILE_SIZE;
        int margin = 2;
        Rectangle2D nextBounds = new Rectangle2D(
                nextX + margin,
                nextY + margin,
                size - margin * 2,
                size - margin * 2
        );

        double maxMapWidth = GameConfig.BOARD_COLS * size;
        double maxMapHeight = GameConfig.BOARD_ROWS * size;

        if (nextX < 0 || nextY < 0 || nextX + size > maxMapWidth || nextY + size > maxMapHeight) {
            return true;
        }

        for (Entity entity : entities) {
            if (entity instanceof Tile tile && tile.isCollideable()) {
                if (!canPassThrough(tile) && nextBounds.intersects(entity.getBoundary())) {
                    return true;
                }
            }
        }

        if (!canPassThroughBomb()) {
            for (Bomb bomb : bombs) {
                if (!bomb.isExploded() && nextBounds.intersects(bomb.getBoundary())) {
                    return true;
                }
            }
        }

        return false;
    }

    protected void changeDirection() {
        Direction[] directions = {
                Direction.UP,
                Direction.DOWN,
                Direction.LEFT,
                Direction.RIGHT
        };
        direction = directions[(int) (Math.random() * directions.length)];
    }

    @Override
    public void move() {
    }

    @Override
    public void update() {
    }
}