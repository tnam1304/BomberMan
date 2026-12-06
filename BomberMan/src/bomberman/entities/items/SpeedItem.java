package bomberman.entities.items;

import bomberman.managers.GameAssets;
import bomberman.entities.Bomber;

public class SpeedItem extends Item {

    public SpeedItem(int x, int y) {
        super(x, y, GameAssets.ITEM_SPEED);
    }

    @Override
    public void applyEffect(Bomber player) {
        player.increaseSpeed();
    }
}