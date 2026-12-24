package com.jefrymm.recordandroid;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;

final class Store {
    static JSONArray load(Context c) {
        try { return new JSONArray(c.getSharedPreferences("data", 0).getString("recordings", "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    static void save(Context c, JSONArray recordings) {
        c.getSharedPreferences("data", 0).edit().putString("recordings", recordings.toString()).apply();
    }
    static JSONObject find(Context c, String id) {
        JSONArray a = load(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject item = a.optJSONObject(i);
            if (item != null && id.equals(item.optString("id"))) return item;
        }
        return null;
    }
}
