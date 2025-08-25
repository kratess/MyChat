package dev.kratess.mychat;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        NetworkManager.init(this);
        SseClient.init(this);

        SharedPreferences prefs = getSharedPreferences("app_auth", Context.MODE_PRIVATE);
        prefs.registerOnSharedPreferenceChangeListener(prefListener);

        // Lifecycle
        ProcessLifecycleOwner.get().getLifecycle().addObserver(new AppLifecycleListener());
    }

    private final SharedPreferences.OnSharedPreferenceChangeListener prefListener =
            (sharedPreferences, key) -> {
                if (key == null) setToken(null); // clear()
                if ("jwt_token".equals(key)) setToken(sharedPreferences.getString(key, null));
            };

    private void setToken(String token) {
        NetworkManager.getInstance().setToken(token);
        SseClient.getInstance().setToken(token);
    }

    private static class AppLifecycleListener implements DefaultLifecycleObserver {

        @Override
        public void onStart(@NonNull LifecycleOwner owner) {
            SseClient.getInstance().start();
        }

        @Override
        public void onStop(@NonNull LifecycleOwner owner) {
            SseClient.getInstance().stop();
        }

    }

}
