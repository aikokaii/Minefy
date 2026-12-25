package dev.minefy;

import java.util.Locale;

public record Track(String path, String title, String artist, boolean disc) {
    public static Track from(String path, String label) {
        String[] parts = label.split(" - ", 2);
        return new Track(path, parts.length == 2 ? parts[1] : label,
                parts.length == 2 ? parts[0] : "Minecraft", path.startsWith("sounds/records/"));
    }

    public static String key(String path) {
        String key = path.substring("sounds/".length(), path.length() - 4).replace('/', '.');
        return key.startsWith("records.") ? "jukebox_song.minecraft." + key.substring(8) : key;
    }

    public boolean matches(String query) {
        return (title + " " + artist).toLowerCase(Locale.ROOT).contains(query.strip().toLowerCase(Locale.ROOT));
    }
}
