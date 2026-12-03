package ch.dumbphone.core;

/** Reads back a setting stored as an enum's name. */
public final class Choices {
    private Choices() {}

    /** The constant named {@code stored}, or {@code fallback} when nothing, or nothing known, is stored. */
    public static <E extends Enum<E>> E decode(Class<E> type, String stored, E fallback) {
        for (E choice : type.getEnumConstants()) {
            if (choice.name().equals(stored)) return choice;
        }
        return fallback;
    }
}
