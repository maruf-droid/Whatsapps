package com.dsk.watool;

import android.app.Notification;
import android.app.RemoteInput;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * WhatsApp / WhatsApp Business এর নোটিফিকেশনের "Reply" অ্যাকশন ব্যবহার করে
 * কীওয়ার্ড মিললে স্বয়ংক্রিয় উত্তর পাঠায়।
 */
public class ReplyListenerService extends NotificationListenerService {

    static final String PREFS = "dsk_cfg";

    private final Map<String, Long> lastReplyAt = new HashMap<>();
    private final Map<String, String> lastReplyText = new HashMap<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            handle(sbn);
        } catch (Exception ignored) {
            // অটো-রিপ্লাইয়ের কোনো ভুলে সার্ভিস যেন ক্র্যাশ না করে
        }
    }

    private void handle(StatusBarNotification sbn) throws Exception {
        String pkg = sbn.getPackageName();
        if (!"com.whatsapp".equals(pkg) && !"com.whatsapp.w4b".equals(pkg)) return;

        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        String raw = sp.getString("config", null);
        if (raw == null) return;
        JSONObject cfg = new JSONObject(raw);
        if (!cfg.optBoolean("enabled", false)) return;

        Notification n = sbn.getNotification();
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Bundle ex = n.extras;
        if (ex == null) return;
        boolean isGroup = ex.getBoolean("android.isGroupConversation", false);
        if (isGroup && !cfg.optBoolean("replyGroups", false)) return;

        CharSequence title = ex.getCharSequence("android.title");
        CharSequence text = ex.getCharSequence("android.text");
        if (title == null || text == null) return;
        String sender = title.toString();
        String msg = text.toString().trim();
        if (msg.isEmpty()) return;

        String key = pkg + "|" + sender;

        // নিজের পাঠানো উত্তর ফের নোটিফিকেশনে এলে লুপ এড়াতে
        String prev = lastReplyText.get(key);
        if (prev != null && prev.equals(msg)) return;

        long now = System.currentTimeMillis();
        long cool = cfg.optLong("cooldownSec", 600) * 1000L;
        Long last = lastReplyAt.get(key);
        if (last != null && now - last < cool) return;

        String reply = match(cfg, msg);
        if (reply == null || reply.isEmpty()) return;

        if (sendReply(n, reply)) {
            lastReplyAt.put(key, now);
            lastReplyText.put(key, reply);
            // উত্তর দেওয়ার পর নোটিফিকেশন সরিয়ে দেওয়া (ঐচ্ছিক, সুবিধার জন্য)
            try { cancelNotification(sbn.getKey()); } catch (Exception ignored) { }
        }
    }

    private String match(JSONObject cfg, String msg) throws Exception {
        String lower = msg.toLowerCase(Locale.ROOT);
        JSONArray rules = cfg.optJSONArray("rules");
        if (rules != null) {
            for (int i = 0; i < rules.length(); i++) {
                JSONObject r = rules.getJSONObject(i);
                JSONArray keys = r.optJSONArray("keys");
                if (keys == null) continue;
                for (int j = 0; j < keys.length(); j++) {
                    String k = keys.optString(j, "").trim().toLowerCase(Locale.ROOT);
                    if (!k.isEmpty() && lower.contains(k)) return r.optString("reply", "");
                }
            }
        }
        if (cfg.optBoolean("useFallback", false)) return cfg.optString("fallback", "");
        return null;
    }

    @SuppressWarnings("deprecation")
    private boolean sendReply(Notification n, String reply) {
        Notification.Action act = findReplyAction(n.actions);
        if (act == null) {
            try {
                act = findReplyAction(new Notification.WearableExtender(n)
                        .getActions().toArray(new Notification.Action[0]));
            } catch (Exception ignored) { }
        }
        if (act == null) return false;
        try {
            RemoteInput[] inputs = act.getRemoteInputs();
            Intent i = new Intent();
            Bundle b = new Bundle();
            for (RemoteInput ri : inputs) b.putCharSequence(ri.getResultKey(), reply);
            RemoteInput.addResultsToIntent(inputs, i, b);
            act.actionIntent.send(this, 0, i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private Notification.Action findReplyAction(Notification.Action[] actions) {
        if (actions == null) return null;
        for (Notification.Action a : actions) {
            if (a == null) continue;
            RemoteInput[] ri = a.getRemoteInputs();
            if (ri != null && ri.length > 0 && a.actionIntent != null) return a;
        }
        return null;
    }
}
