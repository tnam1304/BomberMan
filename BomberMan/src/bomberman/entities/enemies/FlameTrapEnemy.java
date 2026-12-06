package bomberman.entities.enemies;

import bomberman.managers.GameAssets;
import bomberman.entities.Bomb;
import bomberman.entities.Bomber;
import bomberman.entities.Entity;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

import java.util.List;

public class FlameTrapEnemy extends Enemy {

    private enum TrapState {
        IDLE,     // Nghỉ (an toàn)
        WARNING,  // Nhấp nháy cảnh báo sắp phun lửa (an toàn)
        ERUPTING  // Đang phun lửa dưới chân (gây sát thương)
    }

    private static final int IDLE_FRAMES = 150;     // ~2.5 giây
    private static final int WARNING_FRAMES = 60;   // ~1.0 giây
    private static final int ERUPTING_FRAMES = 75;  // ~1.25 giây

    private TrapState state = TrapState.IDLE;
    private int timer = 0;

    public FlameTrapEnemy(int x, int y) {
        super(x, y, 0);
        // Lệch pha thời gian dựa trên tọa độ để các bẫy không phun lửa cùng lúc
        this.timer = ((x + y) / 32 * 25) % IDLE_FRAMES;
    }

    @Override
    public void update(List<Entity> entities, List<Bomb> bombs, Bomber player) {
        timer++;

        switch (state) {
            case IDLE -> {
                if (timer >= IDLE_FRAMES) {
                    state = TrapState.WARNING;
                    timer = 0;
                }
            }
            case WARNING -> {
                if (timer >= WARNING_FRAMES) {
                    state = TrapState.ERUPTING;
                    timer = 0;
                }
            }
            case ERUPTING -> {
                if (timer >= ERUPTING_FRAMES) {
                    state = TrapState.IDLE;
                    timer = 0;
                }
            }
        }
    }

    // Chỉ gây sát thương khi đang phun lửa
    @Override
    public boolean damagesPlayerOnContact() {
        return state == TrapState.ERUPTING;
    }

    @Override
    public void render(GraphicsContext gc) {
        if (!alive) {
            return;
        }

        // Vẽ bệ phun lửa dưới sàn
        gc.setFill(Color.rgb(45, 50, 65));
        gc.fillRoundRect(x + 3, y + 3, 26, 26, 6, 6);
        gc.setStroke(Color.rgb(110, 120, 140));
        gc.setLineWidth(1.5);
        gc.strokeRoundRect(x + 3, y + 3, 26, 26, 6, 6);

        if (state == TrapState.IDLE) {
            // Lõi nguội màu đỏ sẫm
            gc.setFill(Color.rgb(120, 35, 35));
            gc.fillOval(x + 10, y + 10, 12, 12);
        } else if (state == TrapState.WARNING) {
            // Nhấp nháy cam sáng báo hiệu sắp phun lửa
            boolean flash = (timer / 6) % 2 == 0;
            gc.setFill(flash ? Color.ORANGE : Color.RED);
            gc.fillOval(x + 7, y + 7, 18, 18);
        } else if (state == TrapState.ERUPTING) {
            // Phun lửa ngay tại ô này
            gc.drawImage(GameAssets.EXPLOSION_CENTER, x - 4, y - 4, 40, 40);
        }
    }
}