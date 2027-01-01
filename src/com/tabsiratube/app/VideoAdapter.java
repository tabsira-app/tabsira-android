package com.tabsiratube.app;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import java.util.ArrayList;
import java.util.List;

public class VideoAdapter extends BaseAdapter {
    public interface Click { void onVideo(Model.Video v); }
    private final List<Model.Video> items = new ArrayList<Model.Video>();
    private final Context ctx;
    private final Click click;

    private int cols = 1;

    public VideoAdapter(Context c, Click click) { this.ctx = c; this.click = click; }
    public VideoAdapter(Context c, Click click, int cols) { this.ctx = c; this.click = click; this.cols = Math.max(1, cols); }
    public int columns() { return cols; }
    public void setColumns(int c) { cols = Math.max(1, c); }

    public void setAll(List<Model.Video> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }
    public void addAll(List<Model.Video> list) {
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }
    public int getCount() { return cols <= 1 ? items.size() : (items.size() + cols - 1) / cols; }
    public Object getItem(int i) { return items.get(Math.min(i, items.size() - 1)); }
    public long getItemId(int i) { return i; }

    public View getView(int i, View reuse, ViewGroup parent) {
        final Model.Video v = items.get(i);
        if (cols <= 1) {
            return Ui.videoCard(ctx, v, new Runnable() {
                public void run() { if (click != null) click.onVideo(v); }
            });
        }
        android.widget.LinearLayout row = Ui.horizontal(ctx);
        row.setGravity(android.view.Gravity.TOP);
        int pad = Ui.dp(ctx, 14);
        row.setPadding(pad, Ui.dp(ctx, 4), pad, 0);
        for (int k = 0; k < cols; k++) {
            int idx = i * cols + k;
            android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMargins(Ui.dp(ctx, 4), 0, Ui.dp(ctx, 4), 0);
            if (idx < items.size()) {
                final Model.Video vv = items.get(idx);
                row.addView(Ui.videoCardCompact(ctx, vv, new Runnable() {
                    public void run() { if (click != null) click.onVideo(vv); }
                }), lp);
            } else {
                row.addView(new View(ctx), lp);
            }
        }
        return row;
    }
}
