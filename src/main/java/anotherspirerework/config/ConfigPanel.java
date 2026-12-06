package anotherspirerework.config;

import anotherspirerework.AnotherSpireRework;
import basemod.ModLabel;
import basemod.ModLabeledToggleButton;
import basemod.ModPanel;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.FontHelper;
import com.megacrit.cardcrawl.localization.UIStrings;

/**
 * The Config panel behind the mod badge: one toggle per switch, in {@link Config#KEYS} order, with
 * the "restart required" line fixed above them.
 *
 * <p>The toggles write through to the file as they are clicked but are built from what the file
 * holds now, and the switches are read once at startup (the card and relic replacement happens
 * there), so nothing on this panel changes the run in progress - hence the permanent restart line
 * rather than a hint that disappears.
 */
public final class ConfigPanel extends ModPanel {
    /** Localization key for the panel: {@code TEXT[0]} is the restart line, the rest are labels. */
    public static final String UI_KEY = "ModConfig";

    private static final float LEFT = 400.0F;
    private static final float RESTART_LINE_Y = 760.0F;
    private static final float FIRST_TOGGLE_Y = 710.0F;
    private static final float ROW_HEIGHT = 55.0F;

    /**
     * Whether the elements are already on the panel. BaseMod calls {@link #onCreate()} again on every
     * click of the mod badge, and {@code ModPanel.onCreate} only guards its own create callback, so
     * without this flag each open would stack another full set of toggles.
     */
    private boolean built;

    @Override
    public void onCreate() {
        super.onCreate();
        if (built) {
            return;
        }
        UIStrings ui = CardCrawlGame.languagePack.getUIString(AnotherSpireRework.makeID(UI_KEY));
        if (ui == null || ui.TEXT == null || ui.TEXT.length < Config.KEYS.length + 1) {
            // Better an empty panel than a crash on the mod list; verify.ps1 keeps the strings there.
            AnotherSpireRework.logger.warn("Missing UIStrings for " + UI_KEY + "; the config panel stays empty.");
            return;
        }
        built = true;
        addUIElement(new ModLabel(ui.TEXT[0], LEFT, RESTART_LINE_Y, FontHelper.buttonLabelFont, this, label -> {
        }));
        for (int i = 0; i < Config.KEYS.length; i++) {
            final String key = Config.KEYS[i];
            addUIElement(new ModLabeledToggleButton(ui.TEXT[i + 1], tooltip(ui, i), LEFT,
                    FIRST_TOGGLE_Y - ROW_HEIGHT * i, Settings.CREAM_COLOR, FontHelper.buttonLabelFont,
                    Config.stored(key), this,
                    label -> {
                    },
                    toggle -> Config.set(key, toggle.enabled)));
        }
    }

    /** The hover text for one switch, or {@code null} when the language does not carry one. */
    private static String tooltip(UIStrings ui, int index) {
        if (ui.EXTRA_TEXT == null || ui.EXTRA_TEXT.length <= index) {
            return null;
        }
        return ui.EXTRA_TEXT[index];
    }
}
