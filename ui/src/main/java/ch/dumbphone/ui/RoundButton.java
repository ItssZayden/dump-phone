package ch.dumbphone.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/**
 * Circle buttons drawn by hand (Android 4.4's fonts lack media symbols): the filled play/pause button,
 * and the quiet skip buttons, which show either a short label such as "+30" or a previous/next mark.
 */
public final class RoundButton extends View {
    /** What is drawn inside the circle. */
    private interface Mark {
        void draw(Canvas canvas, float c);
    }

    private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path shape = new Path();
    private final RectF bar = new RectF();
    private final int sizeDp;
    private Mark mark;
    private boolean playing;

    private RoundButton(Context context, int sizeDp, int fill, int foreground) {
        super(context);
        this.sizeDp = sizeDp;
        circle.setColor(fill);
        ink.setColor(foreground);
        ink.setTypeface(Font.MEDIUM.typeface(context));
        ink.setTextSize(Ui.dp(context, sizeDp * 0.27f));
        ink.setTextAlign(Paint.Align.CENTER);
    }

    /** The main button: a filled circle in the text colour. */
    public static RoundButton playPause(Context context, int sizeDp) {
        return playPause(context, sizeDp, Palette.LABEL, Palette.BACKGROUND);
    }

    /** The main button in other colours: on a dark card, an accent circle with a white mark. */
    public static RoundButton playPause(Context context, int sizeDp, int fill, int foreground) {
        RoundButton button = new RoundButton(context, sizeDp, fill, foreground);
        button.mark = button::drawPlayPause;
        return button;
    }

    /** A skip button in other colours; a fill of 0 draws the mark alone. */
    public static RoundButton skip(Context context, int sizeDp, int fill, int foreground) {
        return new RoundButton(context, sizeDp, fill, foreground);
    }

    /** A skip button on a card-coloured circle; give it a label or a mark. */
    public static RoundButton skip(Context context, int sizeDp) {
        return skip(context, sizeDp, Palette.CARD, Palette.LABEL);
    }

    public void showLabel(final String label) {
        show((canvas, c) -> Ui.drawCentred(canvas, label, c, c, ink));
    }

    public void showPrevious() {
        show(this::drawPrevious);
    }

    public void showNext() {
        show(this::drawNext);
    }

    private void show(Mark next) {
        mark = next;
        invalidate();
    }

    public void setPlaying(boolean value) {
        if (playing == value) return;
        playing = value;
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int size = Ui.dp(getContext(), sizeDp);
        setMeasuredDimension(size, size);
    }

    @Override protected void onDraw(Canvas canvas) {
        float c = getWidth() / 2f;
        canvas.drawCircle(c, c, c * pressedScale(), circle);
        mark.draw(canvas, c);
    }

    /** The circle shrinks a little under the finger. */
    private float pressedScale() {
        return isPressed() ? 0.92f : 1f;
    }

    private void drawPlayPause(Canvas canvas, float c) {
        if (playing) drawPause(canvas, c); else drawPlay(canvas, c);
    }

    private void drawPause(Canvas canvas, float c) {
        float h = c * 0.36f, w = c * 0.12f, gap = c * 0.12f;
        bar.set(c - gap - w * 2, c - h, c - gap, c + h);
        canvas.drawRoundRect(bar, w / 2, w / 2, ink);
        bar.set(c + gap, c - h, c + gap + w * 2, c + h);
        canvas.drawRoundRect(bar, w / 2, w / 2, ink);
    }

    private void drawPlay(Canvas canvas, float c) {
        float h = c * 0.38f;
        shape.reset();
        shape.moveTo(c - h * 0.7f, c - h);
        shape.lineTo(c + h, c);
        shape.lineTo(c - h * 0.7f, c + h);
        shape.close();
        canvas.drawPath(shape, ink);
    }

    /** A bar and a triangle pointing left. */
    private void drawPrevious(Canvas canvas, float c) {
        float h = c * 0.3f, w = c * 0.09f;
        bar.set(c - h - w, c - h, c - h + w, c + h);
        canvas.drawRoundRect(bar, w / 2, w / 2, ink);
        shape.reset();
        shape.moveTo(c + h, c - h);
        shape.lineTo(c - h * 0.7f, c);
        shape.lineTo(c + h, c + h);
        shape.close();
        canvas.drawPath(shape, ink);
    }

    /** The previous mark, mirrored. */
    private void drawNext(Canvas canvas, float c) {
        canvas.save();
        canvas.scale(-1, 1, c, c);
        drawPrevious(canvas, c);
        canvas.restore();
    }

    @Override protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }
}
