package org.justgram.messenger.updates;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BetaUpdate;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.ui.web.HttpGetFileTask;
import org.telegram.ui.web.HttpGetTask;

import java.io.File;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Checks the public GitHub releases page for a newer Justgram APK, downloads it and
 * exposes it to the stock Telegram update UI (UpdateAppAlertDialog / UpdateLayout).
 */
public class GitHubUpdaterController {

    private static final String DEFAULT_REPOSITORY = "hdd-disk/Justgram";
    private static final String LATEST_RELEASE_URL = "https://api.github.com/repos/" + getRepository() + "/releases/latest";
    private static final String PREFERENCES = "justgram_updates";

    private static final long CHECK_INTERVAL = 1000 * 60 * 20; // 20 minutes
    private static final long CHECK_INTERVAL_PAUSED = 1000 * 60 * 60 * 24; // 1 day

    private static GitHubUpdaterController instance;

    public static synchronized GitHubUpdaterController getInstance() {
        if (instance == null) {
            instance = new GitHubUpdaterController();
        }
        return instance;
    }

    private String version;
    private int versionCode;
    private String changelog;
    private long fileSize;
    private String path;
    private String fileUrl;
    private long lastCheck;

    private boolean firstCheck = true;
    private boolean checkingForUpdate;
    private boolean downloading;
    private float downloadingProgress;
    private HttpGetFileTask downloadingTask;
    private final ArrayList<Runnable> pendingCheckCallbacks = new ArrayList<>();

    private final Runnable scheduledUpdateCheck = () -> checkForUpdate(false, null);

    private GitHubUpdaterController() {
        load();
    }

    /**
     * Repository in "owner/name" form. Configured via GITHUB_REPOSITORY in local.properties
     * (injected into BuildConfig at build time), with a fallback to the default repository.
     */
    public static String getRepository() {
        String repository = BuildConfig.GITHUB_REPOSITORY;
        if (TextUtils.isEmpty(repository)) {
            return DEFAULT_REPOSITORY;
        }
        repository = repository.trim();
        if (repository.startsWith("https://")) {
            repository = repository.substring("https://".length());
        } else if (repository.startsWith("http://")) {
            repository = repository.substring("http://".length());
        }
        if (repository.startsWith("github.com/")) {
            repository = repository.substring("github.com/".length());
        }
        if (repository.endsWith(".git")) {
            repository = repository.substring(0, repository.length() - ".git".length());
        }
        while (repository.endsWith("/")) {
            repository = repository.substring(0, repository.length() - 1);
        }
        return TextUtils.isEmpty(repository) ? DEFAULT_REPOSITORY : repository;
    }

    private SharedPreferences getSharedPreferences() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFERENCES, Activity.MODE_PRIVATE);
    }

    private void load() {
        final SharedPreferences prefs = getSharedPreferences();

        version = prefs.getString("version", null);
        versionCode = prefs.getInt("versionCode", 0);
        changelog = prefs.getString("changelog", null);
        fileSize = prefs.getLong("fileSize", 0);
        path = prefs.getString("path", null);
        fileUrl = prefs.getString("fileUrl", null);
        lastCheck = prefs.getLong("lastCheck", 0L);

        if (!TextUtils.isEmpty(path) && !new File(path).exists()) {
            path = null;
        }
        if (versionCode == 0 || !isNewerVersion(version, getCurrentVersionName())) {
            version = null;
            versionCode = 0;
            changelog = null;
            fileSize = 0;
            fileUrl = null;
            path = null;
            save();
        }
    }

    private void save() {
        final SharedPreferences.Editor editor = getSharedPreferences().edit();
        if (TextUtils.isEmpty(version)) {
            editor.remove("version");
        } else {
            editor.putString("version", version);
        }
        if (versionCode == 0) {
            editor.remove("versionCode");
        } else {
            editor.putInt("versionCode", versionCode);
        }
        if (TextUtils.isEmpty(changelog)) {
            editor.remove("changelog");
        } else {
            editor.putString("changelog", changelog);
        }
        if (fileSize == 0) {
            editor.remove("fileSize");
        } else {
            editor.putLong("fileSize", fileSize);
        }
        if (TextUtils.isEmpty(path)) {
            editor.remove("path");
        } else {
            editor.putString("path", path);
        }
        if (TextUtils.isEmpty(fileUrl)) {
            editor.remove("fileUrl");
        } else {
            editor.putString("fileUrl", fileUrl);
        }
        if (lastCheck == 0) {
            editor.remove("lastCheck");
        } else {
            editor.putLong("lastCheck", lastCheck);
        }
        editor.apply();
    }

    public void checkForUpdate(boolean force, Runnable whenDone) {
        if (checkingForUpdate) {
            if (whenDone != null) {
                pendingCheckCallbacks.add(whenDone);
            }
            return;
        }

        if (firstCheck) {
            force = true;
        }
        final long interval = ApplicationLoader.mainInterfacePaused ? CHECK_INTERVAL_PAUSED : CHECK_INTERVAL;
        if (!force && System.currentTimeMillis() - lastCheck < interval) {
            if (whenDone != null) {
                whenDone.run();
            } else {
                final long delay = Math.max(1000, interval - (System.currentTimeMillis() - lastCheck) + 5000);
                AndroidUtilities.cancelRunOnUIThread(scheduledUpdateCheck);
                AndroidUtilities.runOnUIThread(scheduledUpdateCheck, delay);
            }
            return;
        }

        checkingForUpdate = true;
        firstCheck = false;

        new HttpGetTask(response -> AndroidUtilities.runOnUIThread(() -> {
            checkingForUpdate = false;
            try {
                handleResponse(response);
            } catch (Exception e) {
                FileLog.e("Failed to check GitHub releases for " + getRepository(), e);
            }
            if (lastCheck == 0) {
                lastCheck = System.currentTimeMillis();
                save();
            }
            if (whenDone != null) {
                whenDone.run();
            }
            if (!pendingCheckCallbacks.isEmpty()) {
                final ArrayList<Runnable> callbacks = new ArrayList<>(pendingCheckCallbacks);
                pendingCheckCallbacks.clear();
                for (Runnable callback : callbacks) {
                    callback.run();
                }
            }
            final long nextDelay = (ApplicationLoader.mainInterfacePaused ? CHECK_INTERVAL_PAUSED : CHECK_INTERVAL) + 5000;
            AndroidUtilities.cancelRunOnUIThread(scheduledUpdateCheck);
            AndroidUtilities.runOnUIThread(scheduledUpdateCheck, nextDelay);
        }))
                .setHeader("Accept", "application/vnd.github+json")
                .setHeader("User-Agent", "Justgram-Android-Updater")
                .execute(LATEST_RELEASE_URL);
    }

    private void handleResponse(String response) throws Exception {
        if (TextUtils.isEmpty(response)) {
            return;
        }

        JSONObject release = new JSONObject(response);
        if (release.optBoolean("draft", false)) {
            return;
        }

        final String newVersion = normalizeVersion(release.optString("tag_name", null));
        if (TextUtils.isEmpty(newVersion)) {
            return;
        }

        JSONObject asset = selectAsset(release.optJSONArray("assets"));
        if (asset == null) {
            // Some releases may only contain source archives. Keep the previous
            // pending update instead of clearing it in that case.
            return;
        }

        final String newFileUrl = asset.optString("browser_download_url", null);
        if (TextUtils.isEmpty(newFileUrl)) {
            return;
        }

        final long newFileSize = asset.optLong("size", 0L);
        final String newChangelog = formatChangelog(release.optString("body", null));
        final int oldVersionCode = versionCode;

        if (isNewerVersion(newVersion, getCurrentVersionName())) {
            if (!newVersion.equals(version)) {
                deleteDownloadedFile();
                path = null;
            }
            version = newVersion;
            versionCode = versionCodeOf(newVersion);
            changelog = newChangelog;
            fileSize = newFileSize;
            fileUrl = newFileUrl;
        } else if (newVersion.equals(version) && versionCode != 0) {
            changelog = newChangelog;
            fileSize = newFileSize;
            fileUrl = newFileUrl;
        } else {
            clearUpdate();
        }

        lastCheck = System.currentTimeMillis();
        save();

        if (versionCode != oldVersionCode) {
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
        }
    }

    private JSONObject selectAsset(JSONArray assets) {
        if (assets == null) {
            return null;
        }

        final boolean pluginBuild = BuildConfig.FLAVOR != null
                && BuildConfig.FLAVOR.toLowerCase(Locale.ROOT).contains("plugin");
        final String preferred = pluginBuild ? "plugin" : "normal";

        JSONObject firstApk = null;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) {
                continue;
            }
            final String name = asset.optString("name", "").toLowerCase(Locale.ROOT);
            if (!name.endsWith(".apk")) {
                continue;
            }
            if (firstApk == null) {
                firstApk = asset;
            }
            if (name.contains(preferred)) {
                return asset;
            }
        }
        return firstApk;
    }

    public BetaUpdate getUpdate() {
        if (versionCode == 0 || TextUtils.isEmpty(version)) {
            return null;
        }
        if (!isNewerVersion(version, getCurrentVersionName())) {
            clearUpdate();
            save();
            return null;
        }
        return new BetaUpdate(version, versionCode, changelog, fileSize);
    }

    private void downloadUpdate(boolean triedGettingFileUrl) {
        if (downloading || getDownloadedUpdateFile() != null) {
            return;
        }

        if (TextUtils.isEmpty(fileUrl)) {
            if (!triedGettingFileUrl) {
                checkForUpdate(true, () -> downloadUpdate(true));
            } else {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
            }
            return;
        }

        downloading = true;
        downloadingProgress = 0.0f;
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateLoading);

        final File destFile = getUpdateFile(version);
        if (destFile == null) {
            downloading = false;
            NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
            return;
        }

        downloadingTask = new HttpGetFileTask(
                downloadedFile -> AndroidUtilities.runOnUIThread(() -> {
                    if (downloadedFile != null && downloadedFile.exists() && downloadedFile.length() > 0) {
                        path = downloadedFile.getAbsolutePath();
                        downloadingProgress = 1.0f;
                        save();
                    }
                    downloading = false;
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
                }),
                progress -> AndroidUtilities.runOnUIThread(() -> {
                    downloadingProgress = progress;
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateLoading);
                })
        ).setDestFile(destFile).setMaxSize(512L * 1024L * 1024L);

        downloadingTask.execute(fileUrl);
    }

    public void downloadUpdate() {
        downloadUpdate(false);
    }

    public void cancelDownloadingUpdate() {
        if (!downloading) {
            return;
        }
        if (downloadingTask != null) {
            downloadingTask.cancel(false);
        }
        downloading = false;
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.appUpdateAvailable);
    }

    public boolean isDownloading() {
        return downloading;
    }

    public float getDownloadingProgress() {
        return downloadingProgress;
    }

    public File getDownloadedUpdateFile() {
        if (TextUtils.isEmpty(path)) {
            return null;
        }
        final File file = new File(path);
        if (!file.exists() || file.length() == 0) {
            path = null;
            save();
            return null;
        }
        return file;
    }

    private File getUpdateFile(String updateVersion) {
        try {
            final File dir = new File(ApplicationLoader.applicationContext.getCacheDir(), "updates");
            if (!dir.exists() && !dir.mkdirs()) {
                return null;
            }
            final String safeVersion = TextUtils.isEmpty(updateVersion)
                    ? "latest"
                    : updateVersion.replaceAll("[^A-Za-z0-9._-]", "_");
            return new File(dir, "Justgram-" + safeVersion + ".apk");
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private void deleteDownloadedFile() {
        if (TextUtils.isEmpty(path)) {
            return;
        }
        try {
            final File file = new File(path);
            if (file.exists()) {
                file.delete();
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        path = null;
    }

    private void clearUpdate() {
        deleteDownloadedFile();
        version = null;
        versionCode = 0;
        changelog = null;
        fileSize = 0;
        fileUrl = null;
    }

    private String getCurrentVersionName() {
        try {
            final PackageInfo info = ApplicationLoader.applicationContext.getPackageManager()
                    .getPackageInfo(ApplicationLoader.applicationContext.getPackageName(), 0);
            if (!TextUtils.isEmpty(info.versionName)) {
                return info.versionName;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return BuildVars.BUILD_VERSION_STRING;
    }

    private static String formatChangelog(String body) {
        if (TextUtils.isEmpty(body)) {
            return body;
        }
        final String[] lines = body.replace("\r\n", "\n").replace('\r', '\n').split("\n");
        final StringBuilder result = new StringBuilder();
        for (String line : lines) {
            String value = line.trim();
            if (value.startsWith("#")) {
                value = value.replaceFirst("^#+\\s*", "");
            } else if (value.startsWith("- ") || value.startsWith("* ")) {
                value = "• " + value.substring(2);
            }
            if (result.length() > 0) {
                result.append('\n');
            }
            result.append(value);
        }
        return result.toString().trim();
    }

    public static String normalizeVersion(String tag) {
        if (tag == null) {
            return null;
        }
        String value = tag.trim();
        if (value.startsWith("v") || value.startsWith("V")) {
            value = value.substring(1);
        }
        return value;
    }

    public static boolean isNewerVersion(String candidate, String current) {
        if (TextUtils.isEmpty(candidate) || TextUtils.isEmpty(current)) {
            return false;
        }
        final int[] a = parseVersion(candidate);
        final int[] b = parseVersion(current);
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                return a[i] > b[i];
            }
        }
        return false;
    }

    private static int versionCodeOf(String version) {
        final int[] parts = parseVersion(version);
        return parts[0] * 1_000_000 + parts[1] * 10_000 + parts[2] * 100 + parts[3];
    }

    private static int[] parseVersion(String version) {
        final int[] result = new int[4];
        if (TextUtils.isEmpty(version)) {
            return result;
        }

        String value = normalizeVersion(version);
        final int dash = value.indexOf('-');
        if (dash >= 0) {
            value = value.substring(0, dash);
        }
        final String[] parts = value.split("\\.");
        for (int i = 0; i < Math.min(result.length, parts.length); i++) {
            int end = 0;
            while (end < parts[i].length() && Character.isDigit(parts[i].charAt(end))) {
                end++;
            }
            if (end > 0) {
                try {
                    result[i] = Integer.parseInt(parts[i].substring(0, end));
                } catch (NumberFormatException ignore) {
                }
            }
        }
        return result;
    }
}
