package se.antigravity.shortcut;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Visar Antigravity Remote i helskärm, utan webbläsarens adressfält och menyer,
 * så att sidan ser ut och beter sig som en egen app.
 */
public class MainActivity extends Activity {

    static final String START_URL = "https://antigravity.google.com/remote?project=outside-of-project";
    /** Remote-översikten med alla datorer och projekt (widgetens sökknapp). */
    static final String OVERVIEW_URL = "https://antigravity.google.com/remote";

    /** Vad widgeten vill att appen ska göra. */
    static final String EXTRA_OPEN = "se.antigravity.shortcut.OPEN";
    static final String OPEN_APP = "app";       // bara öppna appen där du var
    static final String OPEN_NEW = "new";       // </> : börja om på startsidan
    static final String OPEN_SEARCH = "search"; // sök : Remote-översikten
    private static final int FILE_REQUEST = 1;

    private FrameLayout root;
    private WebView main;
    /** Fönster som sidan öppnar (t.ex. Google-inloggning), staplade ovanpå huvudvyn. */
    private final List<WebView> popups = new ArrayList<>();
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        setContentView(root);
        enterFullscreen();
        applyInsets();

        CookieManager.getInstance().setAcceptCookie(true);
        main = createWebView();
        root.addView(main, fill());

        if (savedInstanceState == null || main.restoreState(savedInstanceState) == null) {
            String url = urlFor(getIntent());
            main.loadUrl(url != null ? url : START_URL);
        }
    }

    /** Appen är singleTask, så tryck i widgeten när appen redan är igång kommer hit. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String url = urlFor(intent);
        if (url == null) return; // "app": visa sidan precis som den var
        while (!popups.isEmpty()) closePopup(popups.get(popups.size() - 1));
        main.loadUrl(url);
    }

    /** Adressen en widgetknapp ska öppna, eller null om sidan ska lämnas som den är. */
    private static String urlFor(Intent intent) {
        String what = intent == null ? null : intent.getStringExtra(EXTRA_OPEN);
        if (OPEN_NEW.equals(what)) return START_URL;
        if (OPEN_SEARCH.equals(what)) return OVERVIEW_URL;
        return null;
    }

    @SuppressLint("SetJavaScriptEnabled")
    private WebView createWebView() {
        WebView wv = new WebView(this);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        // Google blockerar inloggning i inbäddade webbvyer som känns igen på "; wv" i
        // User-Agent. Vi presenterar oss därför som vanlig Chrome för Android.
        s.setUserAgentString(s.getUserAgentString()
                .replace("; wv)", ")")
                .replaceAll("Version/[\\d.]+ ", ""));
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);
        wv.setWebViewClient(new Client());
        wv.setWebChromeClient(new Chrome());
        return wv;
    }

    private static FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    // ---- Helskärm ----

    private void enterFullscreen() {
        Window w = getWindow();
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            w.setAttributes(lp);
        }
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            WindowInsetsController c = w.getInsetsController();
            if (c != null) {
                // Statusfältet döljs, men navigeringsfältet längst ner är alltid synligt.
                c.hide(WindowInsets.Type.statusBars());
                c.show(WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            legacyFullscreen(w);
        }
    }

    @SuppressWarnings("deprecation")
    private static void legacyFullscreen(Window w) {
        w.getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    /** Håller sidan fri från navigeringsfält, kameraurklipp och tangentbord. */
    private void applyInsets() {
        if (Build.VERSION.SDK_INT < 30) return;
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout()
                    | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enterFullscreen();
    }

    // ---- Navigering ----

    private class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri uri = request.getUrl();
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase();
            switch (scheme) {
                case "http": case "https": case "about": case "data": case "blob": case "javascript":
                    return false; // allt på webben stannar i appen
                default:
                    openExternal(view, uri);
                    return true;
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            CookieManager.getInstance().flush();
        }
    }

    /** mailto:, tel:, intent: m.m. lämnas till rätt app i telefonen. */
    private void openExternal(WebView view, Uri uri) {
        try {
            Intent intent;
            if ("intent".equalsIgnoreCase(uri.getScheme())) {
                intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                intent.addCategory(Intent.CATEGORY_BROWSABLE);
                intent.setComponent(null);
                intent.setSelector(null);
                try {
                    startActivity(intent);
                } catch (ActivityNotFoundException e) {
                    String fallback = intent.getStringExtra("browser_fallback_url");
                    if (fallback != null) view.loadUrl(fallback);
                    else throw e;
                }
                return;
            }
            intent = new Intent(Intent.ACTION_VIEW, uri);
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show();
        }
    }

    private class Chrome extends WebChromeClient {
        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            WebView popup = createWebView();
            root.addView(popup, fill());
            popups.add(popup);
            WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
            transport.setWebView(popup);
            resultMsg.sendToTarget();
            return true;
        }

        @Override
        public void onCloseWindow(WebView window) {
            closePopup(window);
        }

        @Override
        public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> callback,
                                         FileChooserParams params) {
            if (fileCallback != null) fileCallback.onReceiveValue(null);
            fileCallback = callback;
            try {
                startActivityForResult(params.createIntent(), FILE_REQUEST);
                return true;
            } catch (ActivityNotFoundException e) {
                fileCallback = null;
                return false;
            }
        }
    }

    private void closePopup(WebView w) {
        if (!popups.remove(w)) return;
        root.removeView(w);
        w.destroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_REQUEST && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            fileCallback = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        WebView top = popups.isEmpty() ? main : popups.get(popups.size() - 1);
        if (top.canGoBack()) {
            top.goBack();
        } else if (top != main) {
            closePopup(top);
        } else {
            moveTaskToBack(true); // behåll sidan som den är till nästa gång
        }
    }

    // ---- Livscykel ----

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        main.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        main.onResume();
    }

    @Override
    protected void onPause() {
        main.onPause();
        CookieManager.getInstance().flush();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        for (WebView w : popups) w.destroy();
        popups.clear();
        main.destroy();
        super.onDestroy();
    }
}
