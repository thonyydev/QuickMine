package net.thonyy.quickmine;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class QuickMineStateTest {
    @Test void disconnectCleanupDoesNotAffectOtherPlayers() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        QuickMineState.setActive(first, true);
        QuickMineState.setActive(second, true);
        QuickMineState.remove(first);
        assertFalse(QuickMineState.isActive(first));
        assertTrue(QuickMineState.isActive(second));
        QuickMineState.clear();
        assertFalse(QuickMineState.isActive(second));
    }
}
