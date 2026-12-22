package id.my.animekompi.app;

import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.webkit.WebView;

public class AnimeKompiApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // Enable chrome://inspect only for debuggable builds.
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true);
        }
    }
}
