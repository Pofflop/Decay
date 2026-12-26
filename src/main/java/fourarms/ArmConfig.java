package fourarms;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/** Reads config/fourarms.properties, creating it with the defaults if it's missing. */
public class ArmConfig {
    public enum Action { ATTACK, USE, NONE }

    private final Properties values = new Properties();

    public ArmConfig() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("fourarms.properties");
        try {
            if (!Files.exists(file)) {
                try (Writer out = Files.newBufferedWriter(file)) {
                    out.write("# What each lower arm does: attack (left click), use (right click) or none.\n"
                            + "# 'sneak' is what the key does while you hold sneak (shift).\n"
                            + "# smart=true: shields, food, drinks, bows and crossbows are used even by an attacking arm.\n"
                            + "# Restart the game after editing.\n"
                            + "left.primary=attack\n"
                            + "left.sneak=use\n"
                            + "right.primary=use\n"
                            + "right.sneak=attack\n"
                            + "smart=true\n");
                }
            }
            try (Reader in = Files.newBufferedReader(file)) {
                values.load(in);
            }
        } catch (IOException e) {
            System.err.println("[fourarms] Couldn't read the config, using defaults: " + e);
        }
    }

    public boolean smart() {
        return !"false".equalsIgnoreCase(values.getProperty("smart", "true").trim());
    }

    /** slot 0 = lower left, 1 = lower right. */
    public Action get(int slot, boolean sneaking) {
        String key = (slot == 0 ? "left." : "right.") + (sneaking ? "sneak" : "primary");
        Action fallback = (slot == 0) != sneaking ? Action.ATTACK : Action.USE;
        try {
            return Action.valueOf(values.getProperty(key, fallback.name()).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}
