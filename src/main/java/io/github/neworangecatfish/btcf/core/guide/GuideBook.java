package io.github.neworangecatfish.btcf.core.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/**
 * A guide book as data: a title and chapters of text. The text lines can start with "# " (a sub heading) or "- " (a list
 * item); everything else is a paragraph. Books are JSON files in {@code assets/btcf/guide/<id>.json}, so a resource pack can
 * replace them. No Minecraft classes here (pure Java, JUnit tested).
 */
public record GuideBook(String id, String title, List<Chapter> chapters) {
    /** One chapter: a name for the contents page, an item id for its icon (may be empty) and its text. */
    public record Chapter(String id, String title, String icon, List<String> text) {}

    public static GuideBook parse(String id, JsonObject json) {
        String title = json.has("title") ? json.get("title").getAsString() : id;
        List<Chapter> chapters = new ArrayList<>();
        if (json.has("chapters")) {
            for (JsonElement e : json.getAsJsonArray("chapters")) {
                JsonObject c = e.getAsJsonObject();
                List<String> text = new ArrayList<>();
                JsonArray arr = c.has("text") ? c.getAsJsonArray("text") : new JsonArray();
                for (JsonElement t : arr) {
                    text.add(t.getAsString());
                }
                chapters.add(new Chapter(c.get("id").getAsString(), c.get("title").getAsString(),
                        c.has("icon") ? c.get("icon").getAsString() : "", List.copyOf(text)));
            }
        }
        return new GuideBook(id, title, List.copyOf(chapters));
    }

    public int chapterIndex(String chapterId) {
        for (int i = 0; i < chapters.size(); i++) {
            if (chapters.get(i).id().equals(chapterId)) {
                return i;
            }
        }
        return -1;
    }
}
