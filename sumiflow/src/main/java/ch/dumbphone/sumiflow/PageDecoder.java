package ch.dumbphone.sumiflow;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import ch.dumbphone.core.player.CoverSampling;
import java.io.IOException;
import java.io.InputStream;

/** Decodes manga pages about as large as they are shown, in 16-bit colour: old phones have little memory. */
final class PageDecoder {
    private PageDecoder() {}

    /** Null when the page cannot be read. */
    static Bitmap decode(PageSource source, int index, int shownPx) {
        try {
            BitmapFactory.Options options = bounds(source, index);
            options.inSampleSize = CoverSampling.factor(options.outWidth, options.outHeight, shownPx);
            options.inJustDecodeBounds = false;
            options.inPreferredConfig = Bitmap.Config.RGB_565;
            return decode(source, index, options);
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
    }

    /** Height of the page when drawn {@code width} pixels wide; a usual page shape when unknown. */
    static int heightAt(PageSource source, int index, int width) {
        try {
            return heightOf(bounds(source, index), width);
        } catch (IOException | RuntimeException unreadable) {
            return width * 3 / 2;
        }
    }

    private static int heightOf(BitmapFactory.Options o, int width) {
        return o.outWidth > 0 ? (int) ((long) o.outHeight * width / o.outWidth) : width * 3 / 2;
    }

    private static BitmapFactory.Options bounds(PageSource source, int index) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        decode(source, index, options);
        return options;
    }

    private static Bitmap decode(PageSource source, int index, BitmapFactory.Options options) throws IOException {
        try (InputStream in = source.open(index)) {
            return BitmapFactory.decodeStream(in, null, options);
        }
    }
}
