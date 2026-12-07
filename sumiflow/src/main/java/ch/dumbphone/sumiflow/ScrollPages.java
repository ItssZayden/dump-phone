package ch.dumbphone.sumiflow;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import ch.dumbphone.ui.Async;
import java.util.HashSet;
import java.util.Set;

/** A chapter's pages one under the other, webtoon style; only the pages near the screen stay in memory. */
final class ScrollPages extends BaseAdapter {
    private final Context context;
    private final PageSource source;
    private final int width;
    private final int[] heights;
    private final boolean night;
    private final Set<Integer> loading = new HashSet<>();
    private final LruCache<Integer, Bitmap> cache = new LruCache<Integer, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 6)) {
        @Override protected int sizeOf(Integer page, Bitmap bitmap) {
            return bitmap.getByteCount();
        }
    };

    ScrollPages(Context context, PageSource source, int width, int[] heights, boolean night) {
        this.context = context;
        this.night = night;
        this.source = source;
        this.width = width;
        this.heights = heights;
    }

    @Override public int getCount() {
        return heights.length;
    }

    @Override public Object getItem(int position) {
        return position;
    }

    @Override public long getItemId(int position) {
        return position;
    }

    @Override public View getView(int position, View recycled, ViewGroup parent) {
        ImageView view = recycled instanceof ImageView ? (ImageView) recycled : newView();
        view.setLayoutParams(new AbsListView.LayoutParams(-1, heights[position]));
        show(view, position);
        return view;
    }

    private ImageView newView() {
        ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.FIT_XY);
        view.setColorFilter(night ? MangaPageView.NIGHT : null);
        return view;
    }

    private void show(ImageView view, int position) {
        Bitmap page = cache.get(position);
        view.setImageBitmap(page);
        if (page == null) load(position);
    }

    private void load(final int position) {
        if (loading.add(position)) Async.load(() -> PageDecoder.decode(source, position, width), b -> loaded(position, b));
    }

    private void loaded(int position, Bitmap page) {
        loading.remove(position);
        if (page != null) cache.put(position, page);
        notifyDataSetChanged();
    }
}
