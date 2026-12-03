package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Typeface;

/** The Inter weights shipped in assets, loaded once per process. */
public enum Font {
    THIN("Inter-Thin.ttf"),
    LIGHT("Inter-Light.ttf"),
    REGULAR("Inter-Regular.ttf"),
    MEDIUM("Inter-Medium.ttf"),
    BOLD("Inter-Bold.ttf");

    private final String file;
    private Typeface typeface;

    Font(String file) {
        this.file = file;
    }

    public synchronized Typeface typeface(Context context) {
        if (typeface == null) typeface = Typeface.createFromAsset(context.getAssets(), "fonts/" + file);
        return typeface;
    }
}
