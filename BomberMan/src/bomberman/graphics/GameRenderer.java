package bomberman.graphics;

import bomberman.managers.GameConfig;
import bomberman.managers.GameProgressManager;
import bomberman.managers.SoundManager;
import bomberman.entities.*;
import bomberman.entities.enemies.Enemy;
import bomberman.entities.Bomb;
import bomberman.entities.items.Item;
import bomberman.enums.GameState;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.List;

public class GameRenderer {

    public void render(GraphicsContext gc,
                       GameState gameState,
                       boolean showHelpInMenu,
                       Bomber player,
                       List<Entity> entities,
                       List<Item> items,
                       List<Enemy> enemies,
                       List<Bomb> bombs,
                       int exitX, int exitY,
                       int score, int highScore, int currentLevel) {

        // Nền tổng thể
        gc.setFill(Color.rgb(8, 19, 48));
        gc.fillRect(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);

        if (gameState == GameState.MENU) {
            renderMenu(gc, highScore, showHelpInMenu);
            return;
        }

        // 1. Vẽ thanh thông tin phía trên (HUD với 3 trái tim)
        renderHUD(gc, player, score, currentLevel, enemies);

        // 2. Vẽ khung bản đồ căn giữa
        renderBoardFrame(gc);

        // 3. Vẽ thế giới game bên trong khung
        gc.save();
        gc.translate(GameConfig.getBoardX(), GameConfig.getBoardY());
        gc.scale(GameConfig.RENDER_SCALE, GameConfig.RENDER_SCALE);
        renderGameWorld(gc, player, entities, items, enemies, bombs, exitX, exitY);
        gc.restore();

        // 4. Vẽ màn hình phủ khi Pause / Game Over / Victory (có nút M về Menu)
        switch (gameState) {
            case PAUSED -> renderOverlay(gc, "PAUSED", "P / ESC : Continue", "R : Restart", "M : Main Menu");
            case GAME_OVER -> renderOverlay(gc, "GAME OVER", "Final Score: " + score, "ENTER / R : Play Again", "M : Main Menu");
            case VICTORY -> renderOverlay(gc, "YOU WIN!", "Final Score: " + score, "ENTER / R : Play Again", "M : Main Menu");
            default -> {}
        }
    }

    private void renderHUD(GraphicsContext gc, Bomber player, int score, int currentLevel, List<Enemy> enemies) {
        double y = 20;
        double h = 85;
        double[] x = {60, 330, 600, 870, 1140};
        double[] w = {240, 240, 240, 240, 240};

        boolean allEnemiesDead = enemies.stream().noneMatch(Enemy::isAlive);

        String[] labels = {"LIVES", "SCORE", "LEVEL", "BOMBS / RANGE", "EXIT STATUS"};
        String[] values = {
                "",
                String.valueOf(score),
                "STAGE " + currentLevel,
                player.getMaxBombs() + "  /  " + player.getFlameRange(),
                allEnemiesDead ? "UNLOCKED" : "LOCKED"
        };

        for (int i = 0; i < x.length; i++) {
            gc.setFill(Color.rgb(15, 38, 91));
            gc.fillRoundRect(x[i], y, w[i], h, 18, 18);

            gc.setStroke(Color.rgb(75, 135, 245));
            gc.setLineWidth(3);
            gc.strokeRoundRect(x[i], y, w[i], h, 18, 18);

            gc.setTextAlign(TextAlignment.CENTER);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 14));
            gc.setFill(Color.LIGHTBLUE);
            gc.fillText(labels[i], x[i] + w[i] / 2, y + 26);

            if (i == 0) {
                renderHearts(gc, x[i] + w[i] / 2, y + 40, player.getLives(), 3);
            } else {
                gc.setFont(Font.font("Arial", FontWeight.BOLD, 26));
                if (i == 4) {
                    gc.setFill(allEnemiesDead ? Color.LIMEGREEN : Color.ORANGE);
                } else {
                    gc.setFill(Color.WHITE);
                }
                gc.fillText(values[i], x[i] + w[i] / 2, y + 64);
            }
        }
        gc.setTextAlign(TextAlignment.LEFT);
    }

    private void renderHearts(GraphicsContext gc, double centerX, double topY, int currentLives, int maxLives) {
        double heartSize = 26;
        double spacing = 38;
        double startX = centerX - ((maxLives - 1) * spacing) / 2.0 - heartSize / 2.0;

        for (int i = 0; i < maxLives; i++) {
            double hx = startX + i * spacing;
            boolean active = i < currentLives;

            gc.setFill(active ? Color.rgb(255, 55, 85) : Color.rgb(55, 70, 105));
            gc.setStroke(active ? Color.rgb(255, 180, 190) : Color.rgb(90, 110, 150));
            gc.setLineWidth(1.5);

            double r = heartSize / 4.0;
            gc.beginPath();
            gc.moveTo(hx + heartSize / 2.0, topY + heartSize * 0.9);
            gc.bezierCurveTo(hx - heartSize * 0.1, topY + heartSize * 0.45,
                    hx, topY,
                    hx + heartSize / 2.0, topY + r * 1.1);
            gc.bezierCurveTo(hx + heartSize, topY,
                    hx + heartSize * 1.1, topY + heartSize * 0.45,
                    hx + heartSize / 2.0, topY + heartSize * 0.9);
            gc.closePath();
            gc.fill();
            gc.stroke();
        }
    }

    private void renderBoardFrame(GraphicsContext gc) {
        double padding = 10;
        double x = GameConfig.getBoardX() - padding;
        double y = GameConfig.getBoardY() - padding;
        double w = GameConfig.getBoardWidth() + padding * 2;
        double h = GameConfig.getBoardHeight() + padding * 2;

        gc.setFill(Color.rgb(0, 0, 0, 0.5));
        gc.fillRoundRect(x + 8, y + 10, w, h, 18, 18);

        gc.setFill(Color.rgb(17, 39, 83));
        gc.fillRoundRect(x, y, w, h, 18, 18);

        gc.setStroke(Color.rgb(65, 120, 220));
        gc.setLineWidth(4);
        gc.strokeRoundRect(x, y, w, h, 18, 18);
    }

    private void renderGameWorld(GraphicsContext gc, Bomber player, List<Entity> entities,
                                 List<Item> items, List<Enemy> enemies, List<Bomb> bombs,
                                 int exitX, int exitY) {
        // 1. Vẽ cửa thoát X trước để viên gạch (Brick) che lên trên khi chưa bị phá
        if (exitX >= 0 && exitY >= 0) {
            boolean allEnemiesDead = enemies.stream().noneMatch(Enemy::isAlive);
            gc.setFill(allEnemiesDead ? Color.LIMEGREEN : Color.DARKRED);
            gc.fillRoundRect(exitX + 2, exitY + 2, 28, 28, 6, 6);

            gc.setStroke(Color.WHITE);
            gc.setLineWidth(1.5);
            gc.strokeRoundRect(exitX + 2, exitY + 2, 28, 28, 6, 6);

            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 16));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.fillText("X", exitX + 16, exitY + 22);
            gc.setTextAlign(TextAlignment.LEFT);
        }

        // 2. Vẽ tường và gạch (gạch sẽ che cửa X cho đến khi bị bom phá)
        for (Entity entity : entities) {
            entity.render(gc);
        }

        // 3. Vẽ vật phẩm
        for (Item item : items) {
            item.render(gc);
        }

        // 4. Vẽ kẻ địch, người chơi và bom
        for (Enemy enemy : enemies) {
            if (enemy.isAlive()) enemy.render(gc);
        }
        if (player.isAlive()) {
            player.render(gc);
        }
        for (Bomb bomb : bombs) {
            bomb.render(gc);
        }
    }

    private void renderMenu(GraphicsContext gc, int highScore, boolean showHelp) {
        double width = GameConfig.WIDTH;
        double height = GameConfig.HEIGHT;
        double centerX = width / 2.0;

        gc.setFill(Color.rgb(10, 10, 18));
        gc.fillRect(0, 0, width, height);

        gc.setStroke(Color.rgb(0, 240, 255, 0.1));
        for (int x = 0; x < width; x += 40) gc.strokeLine(x, 0, x, height);
        for (int y = 0; y < height; y += 40) gc.strokeLine(0, y, width, y);

        gc.setTextAlign(TextAlignment.CENTER);

        gc.setFont(Font.font("Arial", FontWeight.BLACK, 64));
        gc.setFill(Color.rgb(180, 20, 60));
        gc.fillText("BOMBERMAN", centerX + 4, 154);
        gc.setFill(Color.rgb(255, 230, 0));
        gc.fillText("BOMBERMAN", centerX, 150);

        int savedLevel = GameProgressManager.loadProgress();
        double menuW = 460;
        double menuH = 265;
        double menuX = showHelp ? centerX - menuW - 25 : centerX - menuW / 2.0;
        double menuY = 250;

        drawNeonBox(gc, menuX, menuY, menuW, menuH);

        gc.setFont(Font.font("Arial", FontWeight.BOLD, 22));
        gc.setFill(Color.rgb(50, 255, 126));
        gc.fillText("[ N ]   NEW GAME", menuX + menuW / 2.0, menuY + 55);

        if (savedLevel > 1) {
            gc.setFill(Color.rgb(0, 210, 255));
            gc.fillText("[ C ]   CONTINUE  (LV " + savedLevel + ")", menuX + menuW / 2.0, menuY + 110);
        } else {
            gc.setFill(Color.rgb(100, 110, 130));
            gc.fillText("[ C ]   CONTINUE  (NO SAVE)", menuX + menuW / 2.0, menuY + 110);
        }

        gc.setFill(Color.GOLD);
        gc.fillText("[ H ]   " + (showHelp ? "HIDE GUIDE" : "HOW TO PLAY"), menuX + menuW / 2.0, menuY + 165);

        boolean muted = SoundManager.getInstance().isMuted();
        gc.setFill(muted ? Color.rgb(255, 100, 100) : Color.rgb(180, 220, 255));
        gc.fillText("[ M ]   SOUND : " + (muted ? "OFF" : "ON"), menuX + menuW / 2.0, menuY + 220);

        if (showHelp) {
            double helpW = 460;
            double helpH = 365;
            double helpX = centerX + 25;
            double helpY = 250;

            drawNeonBox(gc, helpX, helpY, helpW, helpH);

            double hx = helpX + helpW / 2.0;
            gc.setFont(Font.font("Arial", FontWeight.BOLD, 24));
            gc.setFill(Color.GOLD);
            gc.fillText("HOW TO PLAY", hx, helpY + 45);

            gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
            gc.setFill(Color.WHITE);
            gc.fillText("CONTROLS", hx, helpY + 90);

            gc.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
            gc.setFill(Color.LIGHTBLUE);
            gc.fillText("W A S D / ARROWS : Move Bomber", hx, helpY + 120);
            gc.fillText("SPACE : Place Bomb", hx, helpY + 148);
            gc.fillText("P / ESC : Pause   |   M : Mute Sound", hx, helpY + 176);

            gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
            gc.setFill(Color.WHITE);
            gc.fillText("MISSION", hx, helpY + 225);

            gc.setFont(Font.font("Arial", FontWeight.NORMAL, 16));
            gc.setFill(Color.LIGHTGREEN);
            gc.fillText("1. Destroy bricks to find items & Exit [X]", hx, helpY + 255);
            gc.fillText("2. Defeat all enemies to unlock Exit [X]", hx, helpY + 283);
            gc.fillText("3. Enter Exit [X] to clear the stage", hx, helpY + 311);
        }

        gc.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        gc.setFill(Color.rgb(255, 205, 0));
        gc.fillText("★ HIGH SCORE: " + highScore + " ★", centerX, 680);

        gc.setTextAlign(TextAlignment.LEFT);
    }

    private void drawNeonBox(GraphicsContext gc, double x, double y, double w, double h) {
        gc.setFill(Color.rgb(16, 20, 32, 0.92));
        gc.fillRoundRect(x, y, w, h, 16, 16);
        gc.setStroke(Color.rgb(0, 240, 255, 0.8));
        gc.setLineWidth(2);
        gc.strokeRoundRect(x, y, w, h, 16, 16);
    }

    private void renderOverlay(GraphicsContext gc, String title, String line1, String line2, String line3) {
        gc.setFill(Color.rgb(0, 0, 0, 0.78));
        gc.fillRect(0, 0, GameConfig.WIDTH, GameConfig.HEIGHT);

        double centerX = GameConfig.WIDTH / 2.0;
        double centerY = GameConfig.HEIGHT / 2.0;

        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font("Arial", FontWeight.BOLD, 52));
        gc.setFill(Color.ORANGE);
        gc.fillText(title, centerX, centerY - 60);

        gc.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        gc.setFill(Color.WHITE);
        gc.fillText(line1, centerX, centerY);

        gc.setFont(Font.font("Arial", 21));
        gc.setFill(Color.rgb(120, 240, 170));
        gc.fillText(line2, centerX, centerY + 48);

        gc.setFill(Color.rgb(130, 210, 255));
        gc.fillText(line3, centerX, centerY + 88);

        gc.setTextAlign(TextAlignment.LEFT);
    }
}