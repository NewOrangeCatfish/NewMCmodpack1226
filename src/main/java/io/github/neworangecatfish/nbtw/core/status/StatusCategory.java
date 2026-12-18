package io.github.neworangecatfish.nbtw.core.status;

/** The four BTW status ladders. */
public enum StatusCategory {
    GLOOM("gloom"), HUNGER("hunger"), HEALTH("health"), FAT("fat");

    public final String key;

    StatusCategory(String key) {
        this.key = key;
    }

    public static StatusCategory byKey(String key) {
        for (StatusCategory c : values()) {
            if (c.key.equals(key)) {
                return c;
            }
        }
        throw new IllegalArgumentException(key);
    }
}
