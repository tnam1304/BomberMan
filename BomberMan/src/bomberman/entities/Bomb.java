package bomberman.entities;

import bomberman.managers.GameAssets;
import bomberman.managers.GameConfig;
import bomberman.entities.items.BombItem;
import bomberman.entities.items.FlameItem;
import bomberman.entities.items.Item;
import bomberman.entities.items.SpeedItem;
import bomberman.entities.tiles.Brick;
import bomberman.entities.tiles.Wall;
import javafx.geometry.Rectangle2D;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Bomb extends Entity {

    private static final long FUSE_TIME = 2_000_000_000L;
    private static final long FLAME_TIME = 600_000_000L;

    private final int explosionRange;

    private final long startTime;
    private long explosionTime;

    private boolean exploded = false;
    // Cho phép Bomber đi qua ngay lúc vừa đặt bom; sẽ chuyển thành false khi Bomber bước ra khỏi ô bom
    private boolean passableByOwner = true;

    private final List<Rectangle2D> flameAreas = new ArrayList<>();
    private final List<Item> droppedItems = new ArrayList<>();

    private final Random random = new Random();

    private int destroyedBrickCount = 0;

    public Bomb(int x, int y, int explosionRange) {
        super(x, y, null);
        this.explosionRange = explosionRange;
        this.startTime = System.nanoTime();
    }

    public boolean isPassableByOwner() {
        return passableByOwner;
    }

    public void setPassableByOwner(boolean passableByOwner) {
        this.passableByOwner = passableByOwner;
    }

    public void update(List<Entity> entities) {
        if (!exploded) {
            long currentTime = System.nanoTime();
            if (currentTime - startTime >= FUSE_TIME) {
                explode(entities);
            }
        }
    }

    // Kích hoạt bom ngay lập tức khi bị nổ dây chuyền
    public void explodeNow(List<Entity> entities) {
        if (!exploded) {
            explode(entities);
        }
    }

    private void explode(List<Entity> entities) {
        if (exploded) {
            return;
        }

        exploded = true;
        passableByOwner = false;
        explosionTime = System.nanoTime();

        int tileSize = GameConfig.TILE_SIZE;

        // Lửa tại tâm bom
        flameAreas.add(new Rectangle2D(x, y, tileSize, tileSize));

        int[][] directions = {
                {-1, 0},
                {1, 0},
                {0, -1},
                {0, 1}
        };

        List<Entity> bricksToRemove = new ArrayList<>();

        for (int[] direction : directions) {
            int dx = direction[0];
            int dy = direction[1];

            for (int step = 1; step <= explosionRange; step++) {
                int flameX = x + dx * tileSize * step;
                int flameY = y + dy * tileSize * step;

                // Thu nhỏ 2px để tránh chạm nhầm viền ô gạch hàng xóm
                Rectangle2D checkBounds = new Rectangle2D(
                        flameX + 1,
                        flameY + 1,
                        tileSize - 2,
                        tileSize - 2
                );

                Rectangle2D flameBounds = new Rectangle2D(
                        flameX,
                        flameY,
                        tileSize,
                        tileSize
                );

                boolean blocked = false;

                for (Entity entity : entities) {
                    if (!entity.isAlive()) {
                        continue;
                    }

                    // Tường chặn lửa hoàn toàn
                    if (entity instanceof Wall && checkBounds.intersects(entity.getBoundary())) {
                        blocked = true;
                        break;
                    }

                    // Gạch bị phá (mỗi hướng chỉ phá tối đa 1 gạch rồi dừng)
                    if (entity instanceof Brick && checkBounds.intersects(entity.getBoundary())) {
                        flameAreas.add(flameBounds);
                        bricksToRemove.add(entity);
                        destroyedBrickCount++;

                        // 50% cơ hội rơi ngẫu nhiên 1 trong 3 loại vật phẩm đa hình
                        if (random.nextDouble() < 0.5) {
                            droppedItems.add(createRandomItem(flameX, flameY));
                        }

                        blocked = true;
                        break;
                    }
                }

                if (blocked) {
                    break;
                }

                flameAreas.add(flameBounds);
            }
        }

        entities.removeAll(bricksToRemove);
    }

    private Item createRandomItem(int itemX, int itemY) {
        int pick = random.nextInt(3);
        return switch (pick) {
            case 0 -> new BombItem(itemX, itemY);
            case 1 -> new FlameItem(itemX, itemY);
            default -> new SpeedItem(itemX, itemY);
        };
    }

    public int takeDestroyedBrickCount() {
        int result = destroyedBrickCount;
        destroyedBrickCount = 0;
        return result;
    }

    public List<Item> takeDroppedItems() {
        List<Item> result = new ArrayList<>(droppedItems);
        droppedItems.clear();
        return result;
    }

    public boolean hits(Rectangle2D target) {
        if (!exploded) {
            return false;
        }

        // Thu nhỏ nhẹ vùng sát thương lửa để người chơi không bị chết oan khi đứng sát mép
        for (Rectangle2D flame : flameAreas) {
            Rectangle2D hitbox = new Rectangle2D(
                    flame.getMinX() + 3,
                    flame.getMinY() + 3,
                    flame.getWidth() - 6,
                    flame.getHeight() - 6
            );
            if (hitbox.intersects(target)) {
                return true;
            }
        }

        return false;
    }

    public boolean isFinished() {
        if (!exploded) {
            return false;
        }
        return System.nanoTime() - explosionTime >= FLAME_TIME;
    }

    public boolean isExploded() {
        return exploded;
    }

    @Override
    public void update() {
    }

    @Override
    public void render(GraphicsContext gc) {
        if (!exploded) {
            gc.drawImage(GameAssets.BOMB, x - 4, y - 4, 40, 40);
        } else {
            double size = 40;
            double offset = (GameConfig.TILE_SIZE - size) / 2.0;

            for (Rectangle2D flame : flameAreas) {
                double flameX = flame.getMinX();
                double flameY = flame.getMinY();

                if (flameX == x && flameY == y) {
                    gc.drawImage(GameAssets.EXPLOSION_CENTER, flameX + offset, flameY + offset, size, size);
                } else if (flameY == y) {
                    gc.drawImage(GameAssets.EXPLOSION_HORIZONTAL, flameX + offset, flameY + offset, size, size);
                } else if (flameX == x) {
                    gc.drawImage(GameAssets.EXPLOSION_VERTICAL, flameX + offset, flameY + offset, size, size);
                }
            }

            drawFlameEnd(gc, -1, 0, GameAssets.EXPLOSION_HORIZONTAL);
            drawFlameEnd(gc, 1, 0, GameAssets.EXPLOSION_HORIZONTAL);
            drawFlameEnd(gc, 0, -1, GameAssets.EXPLOSION_VERTICAL);
            drawFlameEnd(gc, 0, 1, GameAssets.EXPLOSION_VERTICAL);
        }
    }

    private void drawFlameEnd(GraphicsContext gc, int dx, int dy, Image fallbackImage) {
        Rectangle2D lastFlame = null;

        for (Rectangle2D flame : flameAreas) {
            // Bỏ qua tâm vụ nổ để không vẽ đè lên EXPLOSION_CENTER
            if (flame.getMinX() == x && flame.getMinY() == y) {
                continue;
            }

            if (dx != 0 && flame.getMinY() == y) {
                if ((dx < 0 && flame.getMinX() < x) || (dx > 0 && flame.getMinX() > x)) {
                    if (lastFlame == null || (dx < 0 ? flame.getMinX() < lastFlame.getMinX() : flame.getMinX() > lastFlame.getMinX())) {
                        lastFlame = flame;
                    }
                }
            }

            if (dy != 0 && flame.getMinX() == x) {
                if ((dy < 0 && flame.getMinY() < y) || (dy > 0 && flame.getMinY() > y)) {
                    if (lastFlame == null || (dy < 0 ? flame.getMinY() < lastFlame.getMinY() : flame.getMinY() > lastFlame.getMinY())) {
                        lastFlame = flame;
                    }
                }
            }
        }

        if (lastFlame != null) {
            double size = 40;
            double offset = (GameConfig.TILE_SIZE - size) / 2.0;
            gc.drawImage(GameAssets.EXPLOSION_END, lastFlame.getMinX() + offset, lastFlame.getMinY() + offset, size, size);
        }
    }
}