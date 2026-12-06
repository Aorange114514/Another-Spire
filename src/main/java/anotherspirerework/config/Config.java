package anotherspirerework.config;

import com.evacipated.cardcrawl.modthespire.lib.SpireConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;

/**
 * The mod's own switches, kept in one properties file beside the other mod configs.
 *
 * <p>Three rules hold the class together. A switch is on unless the file says otherwise: a key the
 * file does not have is seeded with {@code true} the first time it is opened, and a stored value that
 * is neither {@code true} nor {@code false} is read as on rather than off. The values are snapshotted
 * once, at startup, because the card and relic replacement happens there: {@link #get} and the
 * getters only ever answer that snapshot, so a {@link #set} cannot change the run in progress - it
 * writes the file and the next launch is what acts on what it wrote. And the panel still has to show
 * what the file holds right now, which is what {@link #stored} is for.
 */
public final class Config {
    public static final String CARDS = "cards";
    public static final String RELICS = "relics";
    public static final String NEOW = "neow";
    public static final String BUG_FIXES = "bugFixes";
    public static final String CAPS = "caps";
    public static final String SHOP_PRICE = "shopPrice";
    public static final String ACT_FOUR_BLOCK = "actFourBlock";

    /** Panel order, which is also the order the panel lists the switches in. */
    public static final String[] KEYS = {
            CARDS, RELICS, NEOW, BUG_FIXES, CAPS, SHOP_PRICE, ACT_FOUR_BLOCK
    };

    /**
     * Folder and file inside the launcher's config directory, i.e.
     * {@code <config dir>/anotherspirerework/config.properties}. The folder names the mod.
     */
    private static final String FOLDER = "anotherspirerework";
    private static final String FILE = "config";

    private static SpireConfig config;
    private static boolean loaded;

    /**
     * The file as {@link #load} read it. A missing entry means "on", which is also what an
     * unreadable file leaves behind, so a failed load cannot turn a switch off.
     */
    private static final Map<String, Boolean> snapshot = new HashMap<>();

    private Config() {
    }

    /**
     * Reads the switches, seeding every key the file does not have yet, and snapshots the result.
     * Idempotent, and never throws: an unreadable file leaves every switch on.
     */
    public static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            config = new SpireConfig(FOLDER, FILE);
        } catch (Exception e) {
            logger().warn("Could not read the mod config; every switch stays on.", e);
            return;
        }
        try {
            boolean seeded = false;
            for (String key : KEYS) {
                if (!config.has(key)) {
                    config.setBool(key, true);
                    seeded = true;
                }
            }
            if (seeded) {
                config.save();
            }
        } catch (Exception e) {
            // The defaults are in memory already, so the run is still all-on.
            logger().warn("Could not store the default switches; a switch with no stored value stays on.", e);
        }
        snapshot.clear();
        for (String key : KEYS) {
            snapshot.put(key, stored(key));
        }
    }

    /**
     * The startup value of one switch, or {@code true} when the file did not have it. This is the
     * snapshot only: it never reads the file again, so it is cheap enough for a per-frame check.
     */
    public static boolean get(String key) {
        if (!loaded) {
            load();
        }
        Boolean value = snapshot.get(key);
        return value == null || value;
    }

    /**
     * The value the file holds right now, for the panel: it shows what a restart would read, not the
     * snapshot this run is still using. Unreadable or unrecognised values answer {@code true}.
     */
    public static boolean stored(String key) {
        if (!loaded) {
            load();
        }
        if (config == null) {
            return true;
        }
        try {
            if (!config.has(key)) {
                return true;
            }
            String raw = config.getString(key);
            String text = raw == null ? "" : raw.trim();
            if ("true".equalsIgnoreCase(text)) {
                return true;
            }
            if ("false".equalsIgnoreCase(text)) {
                return false;
            }
            logger().warn("The switch " + key + " holds \"" + text + "\", which is neither true nor false; it stays on.");
            return true;
        } catch (Exception e) {
            logger().warn("Could not read the switch " + key + "; it stays on.", e);
            return true;
        }
    }

    /**
     * Writes one switch to the file and saves it. The snapshot - and therefore the run in progress -
     * is left alone; the next launch is what reads the new value.
     */
    public static void set(String key, boolean value) {
        if (!loaded) {
            load();
        }
        if (config == null) {
            logger().warn("No mod config to write to; the switch " + key + " was not stored.");
            return;
        }
        config.setBool(key, value);
        save();
    }

    /** Writes the switches to disk. Takes effect on the next launch, not during this one. */
    public static boolean save() {
        if (config == null) {
            return false;
        }
        try {
            config.save();
            return true;
        } catch (Exception e) {
            logger().warn("Could not write the mod config.", e);
            return false;
        }
    }

    public static boolean cards() {
        return get(CARDS);
    }

    public static boolean relics() {
        return get(RELICS);
    }

    /**
     * Derived, not a stored switch: the hooks that only make sense while either content half is
     * reworked (the Shiv, Sly and Mark rules that read reworked cards, and the relics that hand them
     * out) follow the two master switches together. With both off there is nothing left to follow.
     */
    public static boolean content() {
        return cards() || relics();
    }

    /** Whether a Neow starting option hands over a relic instead of applying itself. */
    public static boolean neow() {
        return get(NEOW);
    }

    public static boolean bugFixes() {
        return get(BUG_FIXES);
    }

    public static boolean caps() {
        return get(CAPS);
    }

    public static boolean shopPrice() {
        return get(SHOP_PRICE);
    }

    public static boolean actFourBlock() {
        return get(ACT_FOUR_BLOCK);
    }

    /**
     * A logger of its own rather than the mod's: a warning about an unreadable config must not depend
     * on the entrypoint having resolved the mod id yet.
     */
    private static Logger logger() {
        return LogManager.getLogger(Config.class);
    }
}
