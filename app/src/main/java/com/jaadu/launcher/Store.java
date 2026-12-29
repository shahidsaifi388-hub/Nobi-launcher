package com.jaadu.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Saari settings yahan save hoti hain. */
final class Store {
    static SharedPreferences p(Context c) {
        return c.getSharedPreferences("jaadu", Context.MODE_PRIVATE);
    }

    static final class Item {
        String pkg, name, shape = "";
        boolean lat;
    }

    static List<Item> items(Context c) {
        List<Item> list = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p(c).getString("items", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                Item it = new Item();
                it.pkg = o.getString("pkg");
                it.name = o.getString("name");
                it.shape = o.optString("shape");
                it.lat = o.optBoolean("lat");
                list.add(it);
            }
        } catch (JSONException e) {
            list.clear();
        }
        return list;
    }

    static void saveItems(Context c, List<Item> list) {
        JSONArray a = new JSONArray();
        try {
            for (Item it : list) {
                a.put(new JSONObject().put("pkg", it.pkg).put("name", it.name)
                        .put("shape", it.shape).put("lat", it.lat));
            }
        } catch (JSONException e) {
            return;
        }
        p(c).edit().putString("items", a.toString()).apply();
    }

    private static String openKey(String pkg) {
        String day = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        return "open_" + day + "_" + pkg;
    }

    static int opens(Context c, String pkg) {
        return p(c).getInt(openKey(pkg), 0);
    }

    static void addOpen(Context c, String pkg) {
        p(c).edit().putInt(openKey(pkg), opens(c, pkg) + 1).apply();
    }

    static boolean lockOn(Context c) {
        return p(c).getBoolean("lockOn", false)
                && !p(c).getString("lockShape", "").isEmpty()
                && !p(c).getString("pin", "").isEmpty();
    }
}
