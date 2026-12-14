package westeroscraft.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Finds names in a config file that the mod doesn't know, which would otherwise be ignored silently. */
public class ConfigCheck {
    /** Names starting with "_" are left alone, so they can be used for notes. */
    private static boolean isNote(String name) {
        return name.startsWith("_");
    }

    /**
     * Returns a copy with names that differ from a known one only in capital letters renamed to it,
     * so "alldoors" works the same as "allDoors". If both are there, the exact one is used.
     */
    public static JsonObject ignoreCase(JsonObject object, Collection<String> known) {
        JsonObject result = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            String name = entry.getKey();
            String match = sameIgnoringCase(name, known);
            boolean rename = match != null && !object.has(match) && !result.has(match);
            result.add(rename ? match : name, entry.getValue());
        }
        return result;
    }

    private static String sameIgnoringCase(String name, Collection<String> known) {
        for (String candidate : known) {
            if (candidate.equalsIgnoreCase(name)) return candidate;
        }
        return null;
    }

    /**
     * Report every name in the object that isn't known.
     *
     * @param where   describes the object, for example " in autoRestore", or "" for the top of the file
     * @param known   the names that belong in this object
     * @param other   names that belong somewhere else in the file, mapped to a description of where
     */
    public static void findUnknown(JsonObject object, String where, Collection<String> known,
                                   Map<String, String> other, List<String> problems) {
        for (String name : object.keySet()) {
            if (known.contains(name) || isNote(name)) continue;
            String match = sameIgnoringCase(name, known);
            if (match != null) {
                problems.add("\"" + name + "\"" + where + " is ignored, because \"" + match + "\" is also set");
                continue;
            }
            problems.add("\"" + name + "\"" + where + " is not recognised, so it does nothing" + suggest(name, known, other));
        }
    }

    private static String suggest(String name, Collection<String> known, Map<String, String> other) {
        String here = closest(name, known);
        String elsewhere = closest(name, other.keySet());
        if (here != null && (elsewhere == null || distance(name, here) <= distance(name, elsewhere))) {
            return ". Did you mean \"" + here + "\"?";
        }
        return elsewhere == null ? "" : ". Did you mean \"" + elsewhere + "\" " + other.get(elsewhere) + "?";
    }

    private static String closest(String name, Collection<String> candidates) {
        String best = null;
        int bestDistance = Math.max(1, Math.min(3, name.length() / 4)) + 1;
        for (String candidate : candidates) {
            int distance = distance(name, candidate);
            if (distance < bestDistance) {
                best = candidate;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Number of single-character edits between the names, ignoring case. */
    private static int distance(String first, String second) {
        String a = first.toLowerCase(Locale.ROOT);
        String b = second.toLowerCase(Locale.ROOT);
        int[] previous = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) previous[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] current = new int[b.length() + 1];
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int replace = previous[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(replace, Math.min(previous[j], current[j - 1]) + 1);
            }
            previous = current;
        }
        return previous[b.length()];
    }

    /** True for true, false, and either of them written as text. */
    static boolean isBoolean(JsonElement value) {
        if (!value.isJsonPrimitive()) return false;
        String text = value.getAsString();
        return text.equalsIgnoreCase("true") || text.equalsIgnoreCase("false");
    }
}
