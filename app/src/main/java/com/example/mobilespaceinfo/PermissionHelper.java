package com.example.mobilespaceinfo;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Environment;
import android.provider.Settings;

final class PermissionHelper {
    private PermissionHelper() {
    }

    static boolean hasStorageAccess() {
        return Environment.isExternalStorageManager();
    }

    static void openAllFilesAccessScreen(Activity activity) {
        Intent appIntent = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
        appIntent.setData(Uri.parse("package:" + activity.getPackageName()));
        if (appIntent.resolveActivity(activity.getPackageManager()) != null) {
            activity.startActivity(appIntent);
            return;
        }

        Intent generalIntent = new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
        activity.startActivity(generalIntent);
    }
}
