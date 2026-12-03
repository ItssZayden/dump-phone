package ch.dumbphone.player;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import ch.dumbphone.core.player.CoverSampling;

/** The picture embedded in an audio file, shrunk to about the size it is shown at; null when there is none. */
final class CoverArt {
    private CoverArt() {}

    static Bitmap read(String path, int shownPx) {
        byte[] picture = embedded(path);
        return picture == null ? null : decode(picture, shownPx);
    }

    private static Bitmap decode(byte[] picture, int shownPx) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(picture, 0, picture.length, options);
        options.inSampleSize = CoverSampling.factor(options.outWidth, options.outHeight, shownPx);
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeByteArray(picture, 0, picture.length, options);
    }

    private static byte[] embedded(String path) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(path);
            return retriever.getEmbeddedPicture();
        } catch (RuntimeException unreadable) {
            return null;
        } finally {
            Metadata.release(retriever);
        }
    }
}
