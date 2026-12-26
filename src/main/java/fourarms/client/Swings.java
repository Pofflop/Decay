package fourarms.client;

import java.util.HashMap;
import java.util.Map;

/** When each lower arm last started a swing, for the animation. */
public class Swings {
    private static final Map<Long, Long> STARTED = new HashMap<>();

    public static void start(int entity, int slot) {
        STARTED.put(entity * 2L + slot, System.currentTimeMillis());
    }

    /** 0 at rest, up to 1 at the top of a swing. */
    public static float amount(int entity, int slot) {
        float t = (System.currentTimeMillis() - STARTED.getOrDefault(entity * 2L + slot, 0L)) / 300F;
        return t < 1 ? (float) Math.sin(t * Math.PI) : 0;
    }
}
