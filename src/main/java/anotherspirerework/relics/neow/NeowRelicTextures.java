package anotherspirerework.relics.neow;

import anotherspirerework.AnotherSpireRework;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;

import java.util.HashMap;
import java.util.Map;

/**
 * Neow relic icons: {@code anotherspirerework/images/relics/neow/<localId>.png}, falling back to the
 * 128x128 {@code placeholder.png} in the same folder so the relic bar never shows a blank slot.
 *
 * <p>The texture is cached per path: {@code RelicLibrary} rebuilds relic instances whenever a save is
 * loaded, and the missing-icon warning then stays a single line per relic.
 */
public final class NeowRelicTextures {
    private static final String FOLDER = "relics/neow/";
    private static final String PLACEHOLDER = FOLDER + "placeholder.png";

    private static final Map<String, Texture> CACHE = new HashMap<>();

    private NeowRelicTextures() {
    }

    public static Texture load(String localId) {
        String expected = AnotherSpireRework.imagePath(FOLDER + localId + ".png");
        Texture cached = CACHE.get(expected);
        if (cached != null) {
            return cached;
        }
        String path = Gdx.files.internal(expected).exists() ? expected : AnotherSpireRework.imagePath(PLACEHOLDER);
        if (!expected.equals(path)) {
            AnotherSpireRework.logger.warn("Missing Neow relic icon " + expected + ", using " + path);
        }
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        CACHE.put(expected, texture);
        return texture;
    }
}
