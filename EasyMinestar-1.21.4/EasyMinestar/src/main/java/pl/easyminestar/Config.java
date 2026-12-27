package pl.easyminestar;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public static class Option {
        public boolean enabled;
        public boolean notify = true;
        public int color = 0;
        public int power = 50;
    }

    public int x = 20, y = 20;
    public Option first = new Option();
    public Option test = new Option();

    public static Config data = new Config();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("easyminestar.json");

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
                if (c != null) data = c;
            }
        } catch (Exception e) {
            System.err.println("[EasyMinestar] Błąd odczytu: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(data));
        } catch (Exception e) {
            System.err.println("[EasyMinestar] Błąd zapisu: " + e);
        }
    }
}
