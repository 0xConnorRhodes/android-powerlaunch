package dev.connor.powerlaunch;

import android.app.ListActivity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ConfigActivity extends ListActivity {

    static final String PREFS = "cfg";
    static final String KEY_TARGET = "target_pkg";

    private List<ResolveInfo> apps = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        final String current =
                getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_TARGET, null);

        TextView header = new TextView(this);
        header.setPadding(32, 32, 32, 32);
        header.setText(current == null
                ? "No target set yet.\nDouble-tap of power will open the app you pick below."
                : "Current target: " + current + "\nTap an app to change it.");
        getListView().addHeaderView(header, null, false);

        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        apps = getPackageManager().queryIntentActivities(main, 0);

        final Comparator<ResolveInfo> byLabel = (a, b) ->
                String.CASE_INSENSITIVE_ORDER.compare(
                        a.loadLabel(getPackageManager()).toString(),
                        b.loadLabel(getPackageManager()).toString());
        Collections.sort(apps, byLabel);

        setListAdapter(new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, apps) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                ResolveInfo ri = apps.get(position);
                CharSequence label = ri.loadLabel(getPackageManager());
                if (ri.activityInfo.packageName.equals(current)) {
                    label = "\u2713 " + label;
                }
                ((TextView) v).setText(label);
                return v;
            }
        });
    }

    @Override
    protected void onListItemClick(ListView l, View v, int position, long id) {
        int real = position - getListView().getHeaderViewsCount();
        if (real < 0 || real >= apps.size()) return;
        ResolveInfo ri = apps.get(real);
        String pkg = ri.activityInfo.packageName;

        getSharedPreferences(PREFS, MODE_PRIVATE)
                .edit().putString(KEY_TARGET, pkg).apply();

        Toast.makeText(this,
                "Double-tap power \u2192 " + ri.loadLabel(getPackageManager()),
                Toast.LENGTH_SHORT).show();
        finish();
    }
}
