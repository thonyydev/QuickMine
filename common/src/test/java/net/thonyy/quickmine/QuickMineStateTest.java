package net.thonyy.quickmine;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class QuickMineStateTest {
    @Test void disconnectCleanupDoesNotAffectOtherPlayers() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        QuickMineState.setActive(first, true, MiningShape.VEIN);
        QuickMineState.setActive(second, true, MiningShape.TUNNEL);
        QuickMineState.remove(first);
        assertFalse(QuickMineState.isActive(first));
        assertTrue(QuickMineState.isActive(second));
        assertEquals(MiningShape.TUNNEL, QuickMineState.getShape(second));
        QuickMineState.clear();
        assertFalse(QuickMineState.isActive(second));
        assertEquals(MiningShape.VEIN, QuickMineState.getShape(second));
    }

    @Test void deactivatingForgetsTheShape() {
        UUID player = UUID.randomUUID();
        QuickMineState.setActive(player, true, MiningShape.LAYER);
        QuickMineState.setActive(player, false, MiningShape.LAYER);
        assertFalse(QuickMineState.isActive(player));
        assertEquals(MiningShape.VEIN, QuickMineState.getShape(player));
    }
}
