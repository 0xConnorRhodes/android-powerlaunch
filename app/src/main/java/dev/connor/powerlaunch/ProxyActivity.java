package dev.connor.powerlaunch;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.WindowManager;

public class ProxyActivity extends Activity {

    static final String ACTION_SECURE_CAMERA = "android.media.action.STILL_IMAGE_CAMERA_SECURE";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Launched over the lock screen? Behave like a secure camera (no screenshots).
        if (getIntent() != null && ACTION_SECURE_CAMERA.equals(getIntent().getAction())) {
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE,
                    WindowManager.LayoutParams.FLAG_SECURE);
        }

        SharedPreferences prefs = getSharedPreferences(ConfigActivity.PREFS, MODE_PRIVATE);
        String pkg = prefs.getString(ConfigActivity.KEY_TARGET, null);

        Intent out = null;
        if (pkg != null) {
            out = getPackageManager().getLaunchIntentForPackage(pkg);
        }
        if (out == null) {
            out = new Intent(this, ConfigActivity.class);
        } else {
            out.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        }
        startActivity(out);
        finish();
        overridePendingTransition(0, 0);
    }
}
