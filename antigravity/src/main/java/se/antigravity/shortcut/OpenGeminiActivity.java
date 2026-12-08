package se.antigravity.shortcut;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/**
 * Osynlig mellanstation för widgetens Gemini-knapp: startar den officiella Gemini-appen,
 * eller öppnar den i Play Butik om den inte är installerad.
 */
public class OpenGeminiActivity extends Activity {

    static final String GEMINI_PACKAGE = "com.google.android.apps.bard";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent launch = getPackageManager().getLaunchIntentForPackage(GEMINI_PACKAGE);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            start(launch);
        } else if (!start(new Intent(Intent.ACTION_VIEW,
                Uri.parse("market://details?id=" + GEMINI_PACKAGE)))) {
            start(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=" + GEMINI_PACKAGE)));
        }
        finish();
        overridePendingTransition(0, 0);
    }

    private boolean start(Intent intent) {
        try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (ActivityNotFoundException e) {
            return false;
        }
    }
}
