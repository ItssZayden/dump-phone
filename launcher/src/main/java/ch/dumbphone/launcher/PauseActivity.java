package ch.dumbphone.launcher;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import ch.dumbphone.core.launcher.AppEntry;
import ch.dumbphone.core.launcher.PauseText;
import ch.dumbphone.journal.JournalData;
import ch.dumbphone.learn.LearnStore;
import ch.dumbphone.ui.Async;
import ch.dumbphone.ui.Font;
import ch.dumbphone.ui.Palette;
import ch.dumbphone.ui.RingView;
import ch.dumbphone.ui.ThemedActivity;
import ch.dumbphone.ui.Ui;

/**
 * A short breath before a distracting app, on a whole screen: a ring counts down, the day's reading is said, and
 * reading is offered instead. The Open button unlocks when the ring is empty.
 */
public class PauseActivity extends ThemedActivity {
    private static final String EXTRA_LABEL = "label", EXTRA_PACKAGE = "package", EXTRA_CLASS = "class";
    private static final long TICK = 100;

    private AppEntry app;
    private RingView ring;
    private TextView reading, instead, open;
    private CountDownTimer timer;

    static void show(Activity activity, AppEntry app) {
        activity.startActivity(new Intent(activity, PauseActivity.class).putExtra(EXTRA_LABEL, app.label)
                .putExtra(EXTRA_PACKAGE, app.packageName).putExtra(EXTRA_CLASS, app.className));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent intent = getIntent();
        app = new AppEntry(intent.getStringExtra(EXTRA_LABEL), intent.getStringExtra(EXTRA_PACKAGE),
                intent.getStringExtra(EXTRA_CLASS));
        LinearLayout page = Ui.column(this);
        int side = Ui.dp(this, 24);
        page.setPadding(side, Ui.dp(this, 24), side, Ui.dp(this, 20));
        page.addView(top(), new LinearLayout.LayoutParams(-1, 0, 1f));
        page.addView(buttons(), Ui.matchWidth());
        setContentView(page);
        Async.load(this::readToday, this::showReading);
        countDown();
    }

    private View top() {
        LinearLayout top = Ui.column(this);
        top.setGravity(Gravity.CENTER);
        ring = new RingView(this, 140);
        top.addView(ring, new LinearLayout.LayoutParams(Ui.dp(this, 140), Ui.dp(this, 140)));
        TextView title = Ui.text(this, PauseText.title(app.label), 22, Font.BOLD, Palette.LABEL);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(this, 28), 0, Ui.dp(this, 10));
        top.addView(title);
        reading = Ui.text(this, "", 14, Font.REGULAR, Palette.SECONDARY);
        reading.setGravity(Gravity.CENTER);
        reading.setLineSpacing(Ui.dp(this, 3), 1f);
        top.addView(reading);
        return top;
    }

    private View buttons() {
        LinearLayout buttons = Ui.column(this);
        instead = Ui.primaryButton(this, PauseText.readInstead(0, 1), v -> readInstead());
        buttons.addView(instead, Ui.matchWidth());
        buttons.addView(Ui.gap(this, 10));
        open = Ui.actionButton(this, PauseText.open(app.label, Apps.PAUSE_SECONDS), v -> openApp());
        buttons.addView(open, Ui.matchWidth());
        buttons.addView(Ui.gap(this, 4));
        TextView cancel = Ui.text(this, "Annuler", 15, Font.MEDIUM, Palette.SECONDARY);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 10));
        cancel.setOnClickListener(v -> finish());
        buttons.addView(cancel, Ui.matchWidth());
        return buttons;
    }

    /** Off the main thread: the minutes read today and the daily goal. */
    private int[] readToday() {
        return new int[] {LearnStore.game(this).minutes(LearnStore.today()), JournalData.goalMinutes(this)};
    }

    private void showReading(int[] today) {
        reading.setText(PauseText.reading(today[0], today[1]));
        instead.setText(PauseText.readInstead(today[0], today[1]));
    }

    private void countDown() {
        final long total = Apps.PAUSE_SECONDS * 1000L;
        lockOpen(true);
        timer = new CountDownTimer(total, TICK) {
            @Override public void onTick(long left) {
                showLeft(left, total);
            }

            @Override public void onFinish() {
                showLeft(0, total);
                lockOpen(false);
            }
        }.start();
    }

    private void showLeft(long left, long total) {
        int seconds = (int) ((left + 999) / 1000);
        ring.show(left / (double) total, String.valueOf(seconds));
        open.setText(PauseText.open(app.label, seconds));
    }

    private void lockOpen(boolean locked) {
        open.setEnabled(!locked);
        open.setAlpha(locked ? 0.45f : 1f);
    }

    private void readInstead() {
        Intent onde = getPackageManager().getLaunchIntentForPackage(HomeActivity.ONDE);
        if (onde != null) startActivity(onde);
        finish();
    }

    private void openApp() {
        Apps.start(this, app);
        finish();
    }

    @Override protected void onDestroy() {
        timer.cancel();
        super.onDestroy();
    }
}
