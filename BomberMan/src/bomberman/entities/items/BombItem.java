package bomberman.entities.items;

import bomberman.managers.GameAssets;
import bomberman.entities.Bomber;

public class BombItem extends Item {

    public BombItem(int x, int y) {
        super(x, y, GameAssets.ITEM_BOMB);
    }

    @Override
    public void applyEffect(Bomber player) {
        player.increaseMaxBombs();
    }
}