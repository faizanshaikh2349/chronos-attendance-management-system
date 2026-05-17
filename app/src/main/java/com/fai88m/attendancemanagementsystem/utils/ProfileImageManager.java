package com.fai88m.attendancemanagementsystem.utils;

import android.content.Context;
import android.net.Uri;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;

import com.fai88m.attendancemanagementsystem.R;
import com.google.firebase.auth.FirebaseAuth;

public final class ProfileImageManager {

    private static final String PREFS = "chronos_profile_images";

    private ProfileImageManager() {
    }

    public static void saveProfileImage(Context context, Uri uri) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || uri == null) {
            return;
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(uid, uri.toString())
                .apply();
    }

    public static Uri getProfileImage(Context context) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            return null;
        }
        String value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(uid, null);
        return value == null || value.trim().isEmpty() ? null : Uri.parse(value);
    }

    public static void clearProfileImage(Context context) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            return;
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .remove(uid)
                .apply();
    }

    public static void loadInto(ImageView imageView, @DrawableRes int fallbackResId) {
        if (imageView == null) {
            return;
        }

        Uri uri = getProfileImage(imageView.getContext());
        if (uri != null) {
            imageView.setImageURI(null);
            imageView.setImageURI(uri);
            if (imageView.getDrawable() != null) {
                return;
            }
        }
        imageView.setImageResource(fallbackResId == 0 ? R.drawable.ic_person : fallbackResId);
    }
}
