package bomberman.entities.enemies;

import bomberman.managers.GameAssets;
import bomberman.managers.GameConfig;
import bomberman.entities.Bomb;
import bomberman.entities.Bomber;
import bomberman.entities.Entity;
import bomberman.entities.tiles.Tile;
import bomberman.enums.Direction;
import javafx.scene.canvas.GraphicsContext;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class ChasingEnemy extends Enemy {

    private static final int DETECTION_RANGE_TILES = 8;

    public ChasingEnemy(int x, int y) {
        super(x, y, 2);
    }

    @Override
    public void update(List<Entity> entities, List<Bomb> bombs, Bomber player) {
        if (!player.isAlive()) {
            moveRandomly(entities, bombs);
            return;
        }

        int tileSize = GameConfig.TILE_SIZE;
        int startCol = Math.round((float) x / tileSize);
        int startRow = Math.round((float) y / tileSize);
        int targetCol = Math.round((float) player.getX() / tileSize);
        int targetRow = Math.round((float) player.getY() / tileSize);

        int distTiles = Math.abs(startCol - targetCol) + Math.abs(startRow - targetRow);

        if (distTiles <= DETECTION_RANGE_TILES) {
            Direction nextDir = findNextStepBFS(startRow, startCol, targetRow, targetCol, entities, bombs);
            if (nextDir != Direction.NONE) {
                alignBeforeTurn(nextDir, tileSize);
                direction = nextDir;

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
                    return;
                }
            }
        }

        // Nếu ngoài tầm phát hiện hoặc bị bịt kín đường thì đi ngẫu nhiên
        moveRandomly(entities, bombs);
    }

    private void alignBeforeTurn(Direction nextDir, int tileSize) {
        if (nextDir == Direction.UP || nextDir == Direction.DOWN) {
            int alignedX = Math.round((float) x / tileSize) * tileSize;
            int diffX = alignedX - x;
            if (diffX != 0 && Math.abs(diffX) <= 8) {
                x += Integer.signum(diffX) * Math.min(speed, Math.abs(diffX));
            }
        } else if (nextDir == Direction.LEFT || nextDir == Direction.RIGHT) {
            int alignedY = Math.round((float) y / tileSize) * tileSize;
            int diffY = alignedY - y;
            if (diffY != 0 && Math.abs(diffY) <= 8) {
                y += Integer.signum(diffY) * Math.min(speed, Math.abs(diffY));
            }
        }
    }

    // Thuật toán BFS tìm bước đi đầu tiên trên đường đi ngắn nhất tới Bomber
    private Direction findNextStepBFS(int startR, int startC, int targetR, int targetC,
                                      List<Entity> entities, List<Bomb> bombs) {
        int rows = GameConfig.BOARD_ROWS;
        int cols = GameConfig.BOARD_COLS;

        if (startR < 0 || startR >= rows || startC < 0 || startC >= cols
                || targetR < 0 || targetR >= rows || targetC < 0 || targetC >= cols) {
            return Direction.NONE;
        }
        if (startR == targetR && startC == targetC) {
            return Direction.NONE;
        }

        boolean[][] blocked = new boolean[rows][cols];
        int tileSize = GameConfig.TILE_SIZE;

        for (Entity e : entities) {
            if (e instanceof Tile t && t.isCollideable()) {
                int r = e.getY() / tileSize;
                int c = e.getX() / tileSize;
                if (r >= 0 && r < rows && c >= 0 && c < cols) {
                    blocked[r][c] = true;
                }
            }
        }

        for (Bomb b : bombs) {
            if (!b.isExploded()) {
                int r = b.getY() / tileSize;
                int c = b.getX() / tileSize;
                if (r >= 0 && r < rows && c >= 0 && c < cols) {
                    blocked[r][c] = true;
                }
            }
        }

        Queue<int[]> queue = new LinkedList<>();
        boolean[][] visited = new boolean[rows][cols];
        Direction[][] firstMove = new Direction[rows][cols];

        queue.add(new int[]{startR, startC});
        visited[startR][startC] = true;

        int[][] dirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        Direction[] dirEnums = {Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT};

        while (!queue.isEmpty()) {
            int[] curr = queue.poll();
            int r = curr[0];
            int c = curr[1];

            if (r == targetR && c == targetC) {
                return firstMove[r][c];
            }

            for (int i = 0; i < 4; i++) {
                int nr = r + dirs[i][0];
                int nc = c + dirs[i][1];

                if (nr >= 0 && nr < rows && nc >= 0 && nc < cols
                        && !visited[nr][nc] && !blocked[nr][nc]) {
                    visited[nr][nc] = true;
                    firstMove[nr][nc] = (r == startR && c == startC) ? dirEnums[i] : firstMove[r][c];
                    queue.add(new int[]{nr, nc});
                }
            }
        }

        return Direction.NONE;
    }

    @Override
    public void render(GraphicsContext gc) {
        if (!alive) {
            return;
        }
        gc.drawImage(GameAssets.ENEMY_BLUE, x + 1, y, 30, 32);
    }
}