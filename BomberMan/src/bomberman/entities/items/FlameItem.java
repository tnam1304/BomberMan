package bomberman.entities.items;

import bomberman.managers.GameAssets;
import bomberman.entities.Bomber;

public class FlameItem extends Item {

    public FlameItem(int x, int y) {
        super(x, y, GameAssets.ITEM_FLAME);
    }

    @Override
    public void applyEffect(Bomber player) {
        player.increaseFlameRange();
    }
}