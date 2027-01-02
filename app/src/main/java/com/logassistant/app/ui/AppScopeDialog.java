package com.logassistant.app.ui;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.logassistant.app.domain.AppInfo;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Searchable, filterable Material 3 app scope picker. */
public final class AppScopeDialog {
    public interface Callback { void onApplied(List<String> packageNames); }

    private static final Pattern PACKAGE_NAME = Pattern.compile("[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+");

    private AppScopeDialog() { }

    public static void show(Activity activity, List<AppInfo> source, List<String> initial, Callback callback) {
        float density = activity.getResources().getDisplayMetrics().density;
        Set<String> selected = new LinkedHashSet<>(initial);
        List<AppInfo> allApps = new ArrayList<>(source);
        int[] filter = {0};
        boolean[] allScope = {selected.isEmpty()};

        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(density, 18), dp(density, 16), dp(density, 18), dp(density, 10));
        GradientDrawable surface = new GradientDrawable();
        surface.setColor(Color.rgb(247, 249, 255));
        surface.setCornerRadius(dp(density, 28));
        surface.setStroke(dp(density, 1), Color.rgb(226, 230, 240));
        root.setBackground(surface);
        root.setElevation(dp(density, 20));
        final int baseBottomPadding = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(view.getPaddingLeft(), view.getPaddingTop(), view.getPaddingRight(), baseBottomPadding + bars.bottom);
            return insets;
        });

        TextView title = text(activity, "选择采集范围", 22, true, density);
        root.addView(title, wrap());
        TextView subtitle = text(activity, "可以选一个、多个应用，或者直接输入包名。没有选择应用时保留全局系统日志。", 12, false, density);
        subtitle.setTextColor(Color.rgb(82, 91, 111));
        root.addView(subtitle, topMargin(wrap(), density, 4));

        EditText search = field(activity, "搜索应用名称或包名", InputType.TYPE_CLASS_TEXT, density);
        root.addView(search, topMargin(wrap(), density, 12));

        LinearLayout filters = new LinearLayout(activity);
        filters.setGravity(Gravity.CENTER_VERTICAL);
        MaterialButton allButton = filterButton(activity, "全部", density);
        MaterialButton userButton = filterButton(activity, "用户应用", density);
        MaterialButton systemButton = filterButton(activity, "系统应用", density);
        filters.addView(allButton, weightButton(density, 1f));
        filters.addView(userButton, weightButton(density, 1f));
        filters.addView(systemButton, weightButton(density, 1f));
        root.addView(filters, topMargin(wrap(), density, 8));

        CheckBox allScopeBox = new CheckBox(activity);
        allScopeBox.setText("全部应用（系统日志）");
        allScopeBox.setTextSize(14);
        allScopeBox.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        allScopeBox.setChecked(allScope[0]);
        root.addView(allScopeBox, topMargin(wrap(), density, 4));

        ListView list = new ListView(activity);
        list.setDivider(null);
        list.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout.LayoutParams listParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        listParams.topMargin = dp(density, 2);
        root.addView(list, listParams);

        LinearLayout packageRow = new LinearLayout(activity);
        packageRow.setGravity(Gravity.CENTER_VERTICAL);
        EditText packageInput = field(activity, "直接输入包名", InputType.TYPE_CLASS_TEXT, density);
        packageRow.addView(packageInput, new LinearLayout.LayoutParams(0, dp(density, 46), 1));
        MaterialButton addPackage = new MaterialButton(activity);
        addPackage.setText("添加");
        addPackage.setTextSize(12);
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(dp(density, 82), dp(density, 46));
        addParams.leftMargin = dp(density, 8);
        packageRow.addView(addPackage, addParams);
        root.addView(packageRow, topMargin(wrap(), density, 8));

        TextView count = text(activity, "全部应用", 12, false, density);
        count.setTextColor(Color.rgb(82, 91, 111));
        root.addView(count, topMargin(wrap(), density, 6));

        MaterialButton done = new MaterialButton(activity);
        done.setText("完成");
        done.setTextSize(13);
        root.addView(done, topMargin(wrap(), density, 6));

        Dialog dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(root);
        dialog.setCanceledOnTouchOutside(true);

        AppListAdapter adapter = new AppListAdapter(activity, allApps, selected, filter, search, allScope, density);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> {
            AppInfo app = adapter.getItem(position);
            if (app == null) return;
            allScope[0] = false;
            allScopeBox.setChecked(false);
            String pkg = app.getPackageName();
            if (selected.contains(pkg)) selected.remove(pkg); else selected.add(pkg);
            adapter.notifyDataSetChanged();
            updateCount(count, done, selected, allScope[0]);
        });
        allScopeBox.setOnCheckedChangeListener((button, checked) -> {
            allScope[0] = checked;
            if (checked) selected.clear();
            adapter.notifyDataSetChanged();
            updateCount(count, done, selected, allScope[0]);
        });
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { adapter.notifyDataSetChanged(); }
            @Override public void afterTextChanged(Editable s) { }
        };
        search.addTextChangedListener(watcher);
        View.OnClickListener filterListener = view -> {
            filter[0] = view == allButton ? 0 : view == userButton ? 1 : 2;
            styleFilter(allButton, filter[0] == 0, density);
            styleFilter(userButton, filter[0] == 1, density);
            styleFilter(systemButton, filter[0] == 2, density);
            adapter.notifyDataSetChanged();
        };
        allButton.setOnClickListener(filterListener);
        userButton.setOnClickListener(filterListener);
        systemButton.setOnClickListener(filterListener);
        styleFilter(allButton, true, density);
        styleFilter(userButton, false, density);
        styleFilter(systemButton, false, density);
        addPackage.setOnClickListener(v -> {
            String pkg = packageInput.getText().toString().trim();
            if (!PACKAGE_NAME.matcher(pkg).matches()) {
                packageInput.setError("请输入有效包名，例如 com.example.app");
                return;
            }
            selected.add(pkg);
            allScope[0] = false;
            allScopeBox.setChecked(false);
            packageInput.setText("");
            adapter.addCustomPackage(pkg);
            adapter.notifyDataSetChanged();
            updateCount(count, done, selected, allScope[0]);
        });
        done.setOnClickListener(v -> {
            List<String> result = new ArrayList<>(allScope[0] ? java.util.Collections.emptyList() : selected);
            if (callback != null) callback.onApplied(result);
            dialog.dismiss();
        });
        updateCount(count, done, selected, allScope[0]);

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams attrs = window.getAttributes();
            attrs.dimAmount = 0.16f;
            attrs.gravity = Gravity.BOTTOM;
            attrs.width = WindowManager.LayoutParams.MATCH_PARENT;
            attrs.height = (int) (activity.getResources().getDisplayMetrics().heightPixels * .86f);
            window.setAttributes(attrs);
        }
        dialog.show();
        window = dialog.getWindow();
        if (window != null) {
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, (int) (activity.getResources().getDisplayMetrics().heightPixels * .86f));
            window.setGravity(Gravity.BOTTOM);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            ViewCompat.requestApplyInsets(root);
        }
    }

    private static void updateCount(TextView count, MaterialButton done, Set<String> selected, boolean all) {
        count.setText(all ? "当前范围：全部应用（系统日志）" : "当前范围：已选 " + selected.size() + " 个应用");
        done.setText(all ? "完成 · 全部应用" : "完成 · " + selected.size() + " 个应用");
    }

    private static final class AppListAdapter extends BaseAdapter {
        private final Activity activity;
        private final List<AppInfo> source;
        private final Set<String> selected;
        private final int[] filter;
        private final EditText search;
        private final boolean[] allScope;
        private final float density;
        private final List<String> custom = new ArrayList<>();

        AppListAdapter(Activity activity, List<AppInfo> source, Set<String> selected, int[] filter, EditText search, boolean[] allScope, float density) {
            this.activity = activity;
            this.source = source;
            this.selected = selected;
            this.filter = filter;
            this.search = search;
            this.allScope = allScope;
            this.density = density;
        }

        void addCustomPackage(String pkg) { if (!custom.contains(pkg)) custom.add(pkg); }

        private List<AppInfo> visible() {
            String query = search.getText().toString().trim().toLowerCase(Locale.ROOT);
            List<AppInfo> result = new ArrayList<>();
            for (AppInfo app : source) {
                if (filter[0] == 1 && app.isSystem()) continue;
                if (filter[0] == 2 && !app.isSystem()) continue;
                if (!query.isEmpty() && !app.getLabel().toLowerCase(Locale.ROOT).contains(query)
                        && !app.getPackageName().toLowerCase(Locale.ROOT).contains(query)) continue;
                result.add(app);
            }
            for (String pkg : custom) {
                if (query.isEmpty() || pkg.toLowerCase(Locale.ROOT).contains(query)) {
                    boolean exists = false;
                    for (AppInfo app : result) if (app.getPackageName().equals(pkg)) exists = true;
                    if (!exists) result.add(new AppInfo(pkg, pkg, -1, false));
                }
            }
            return result;
        }

        @Override public int getCount() { return visible().size(); }
        @Override public AppInfo getItem(int position) { List<AppInfo> visible = visible(); return position < visible.size() ? visible.get(position) : null; }
        @Override public long getItemId(int position) { return getItem(position).getPackageName().hashCode(); }
        @Override public View getView(int position, View convertView, ViewGroup parent) {
            AppInfo app = getItem(position);
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(density, 2), dp(density, 4), dp(density, 2), dp(density, 4));
            CheckBox check = new CheckBox(activity);
            check.setChecked(!allScope[0] && selected.contains(app.getPackageName()));
            check.setClickable(false);
            check.setFocusable(false);
            check.setFocusableInTouchMode(false);
            row.addView(check, new LinearLayout.LayoutParams(dp(density, 42), dp(density, 42)));
            LinearLayout texts = new LinearLayout(activity);
            texts.setOrientation(LinearLayout.VERTICAL);
            TextView label = text(activity, app.getLabel(), 14, false, density);
            TextView pkg = text(activity, (app.isSystem() ? "系统应用 · " : "用户应用 · ") + app.getPackageName(), 12, false, density);
            pkg.setTextColor(Color.rgb(98, 106, 124));
            texts.addView(label, wrap());
            texts.addView(pkg, wrap());
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            return row;
        }
    }

    private static MaterialButton filterButton(Activity activity, String label, float density) {
        MaterialButton button = new MaterialButton(activity);
        button.setText(label);
        button.setTextSize(12);
        button.setMinHeight(0);
        button.setPadding(0, 0, 0, 0);
        return button;
    }

    private static void styleFilter(MaterialButton button, boolean active, float density) {
        button.setBackgroundTintList(ColorStateList.valueOf(active ? Color.argb(42, 36, 87, 214) : Color.argb(90, 255, 255, 255)));
        button.setCornerRadius(dp(density, 14));
        button.setStrokeWidth(dp(density, 1));
        button.setStrokeColor(ColorStateList.valueOf(active ? Color.rgb(36, 87, 214) : Color.argb(120, 82, 91, 111)));
        button.setTextColor(active ? Color.rgb(36, 87, 214) : Color.rgb(82, 91, 111));
    }

    private static EditText field(Activity activity, String hint, int type, float density) {
        EditText input = new EditText(activity);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setInputType(type);
        input.setPadding(dp(density, 14), 0, dp(density, 14), 0);
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.argb(120, 255, 255, 255));
        background.setCornerRadius(dp(density, 16));
        background.setStroke(dp(density, 1), Color.argb(100, 82, 91, 111));
        input.setBackground(background);
        return input;
    }

    private static TextView text(Activity activity, String value, int size, boolean bold, float density) {
        TextView view = new TextView(activity);
        view.setText(value);
        view.setTextSize(size);
        view.setTypeface(Typeface.DEFAULT, bold ? Typeface.BOLD : Typeface.NORMAL);
        return view;
    }

    private static LinearLayout.LayoutParams wrap() { return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); }
    private static LinearLayout.LayoutParams topMargin(LinearLayout.LayoutParams params, float density, int margin) { params.topMargin = dp(density, margin); return params; }
    private static LinearLayout.LayoutParams weightButton(float density, float weight) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(density, 42), weight);
        params.leftMargin = dp(density, 3);
        params.rightMargin = dp(density, 3);
        return params;
    }
    private static int dp(float density, int value) { return (int) (value * density + .5f); }
}
