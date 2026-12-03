package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** A picture cropped to fill its box (centre kept), with rounded corners. Hidden while it has none. */
public final class ArtView extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Matrix matrix = new Matrix();
    private final RectF rect = new RectF();
    private final float radius;
    private Bitmap bitmap;

    public ArtView(Context context, float radiusPx) {
        super(context);
        radius = radiusPx;
        setVisibility(GONE);
    }

    /** Null hides the view. */
    public void show(Bitmap picture) {
        bitmap = picture;
        paint.setShader(shaderOf(picture));
        setVisibility(picture == null ? GONE : VISIBLE);
        invalidate();
    }

    private static Shader shaderOf(Bitmap picture) {
        return picture == null ? null : new BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (bitmap == null) return;
        float scale = Math.max(getWidth() / (float) bitmap.getWidth(), getHeight() / (float) bitmap.getHeight());
        matrix.setScale(scale, scale);
        matrix.postTranslate((getWidth() - bitmap.getWidth() * scale) / 2, (getHeight() - bitmap.getHeight() * scale) / 2);
        paint.getShader().setLocalMatrix(matrix);
        rect.set(0, 0, getWidth(), getHeight());
        canvas.drawRoundRect(rect, radius, radius, paint);
    }
}
