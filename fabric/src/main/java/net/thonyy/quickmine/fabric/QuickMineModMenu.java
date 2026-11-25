package net.thonyy.quickmine.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.thonyy.quickmine.client.QuickMineConfigScreen;

public final class QuickMineModMenu implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return QuickMineConfigScreen::new;
    }
}