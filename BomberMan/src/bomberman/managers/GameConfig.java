package bomberman.managers;

public class GameConfig {
    public static final int TILE_SIZE = 32;
    public static final int WIDTH = 1440;
    public static final int HEIGHT = 900;

    // Tăng tốc độ mặc định từ 2 lên 3 để di chuyển nhanh, thoát bom mượt hơn
    public static final int PLAYER_SPEED = 3;

    public static final double RENDER_SCALE = 1.5;

    public static int BOARD_COLS = 15;
    public static int BOARD_ROWS = 13;

    public static double getBoardWidth() {
        return BOARD_COLS * TILE_SIZE * RENDER_SCALE;
    }

    public static double getBoardHeight() {
        return BOARD_ROWS * TILE_SIZE * RENDER_SCALE;
    }

    public static double getBoardX() {
        return (WIDTH - getBoardWidth()) / 2.0;
    }

    public static double getBoardY() {
        return 135 + (HEIGHT - 135 - getBoardHeight()) / 2.0;
    }
}