package app.everycentcount.android;

import android.app.Notification;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PaymentNotificationListener extends NotificationListenerService {
    static final String PREFS = "payment_notification_inbox";
    static final String INBOX = "items";
    private static final int MAX_ITEMS = 30;
    private static final Pattern CURRENCY_AMOUNT = Pattern.compile("(?i)(?:S\\$|SGD\\s?\\$?|\\$)\\s?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)");
    private static final Pattern SUFFIX_AMOUNT = Pattern.compile("(?i)([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\s?(?:SGD|S\\$)");

    @Override public void onNotificationPosted(StatusBarNotification status) {
        if (status == null || status.getNotification() == null) return;
        Bundle extras = status.getNotification().extras;
        if (extras == null) return;
        String title = value(extras.getCharSequence(Notification.EXTRA_TITLE));
        String text = value(extras.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (text.isEmpty()) text = value(extras.getCharSequence(Notification.EXTRA_TEXT));
        if (text.isEmpty()) text = notificationLines(extras);
        String content = (title + " " + text).trim();
        if (content.length() < 3 || !looksLikePayment(content)) return;

        try {
            JSONObject item = new JSONObject();
            String packageName = status.getPackageName() == null ? "" : status.getPackageName();
            long postedAt = status.getPostTime() > 0 ? status.getPostTime() : System.currentTimeMillis();
            item.put("id", digest(packageName + "|" + status.getKey() + "|" + postedAt));
            item.put("appName", appName(packageName));
            item.put("title", limit(title.isEmpty() ? appName(packageName) : title, 140));
            item.put("text", limit(text.isEmpty() ? title : text, 700));
            item.put("amount", parseAmount(content));
            item.put("date", format(postedAt, "yyyy-MM-dd"));
            item.put("time", format(postedAt, "HH:mm"));
            item.put("postedAt", postedAt);

            JSONArray current = readInbox();
            JSONArray updated = new JSONArray();
            updated.put(item);
            for (int i = 0; i < current.length() && updated.length() < MAX_ITEMS; i++) {
                JSONObject previous = current.optJSONObject(i);
                if (previous != null && !item.optString("id").equals(previous.optString("id"))) updated.put(previous);
            }
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(INBOX, updated.toString()).apply();
        } catch (Exception ignored) {
            // Malformed third-party notifications should never interrupt the listener.
        }
    }

    private JSONArray readInbox() {
        String stored = getSharedPreferences(PREFS, MODE_PRIVATE).getString(INBOX, "[]");
        try { return new JSONArray(stored); }
        catch (Exception ignored) { return new JSONArray(); }
    }

    private boolean looksLikePayment(String content) {
        String lower = content.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        if (lower.matches(".*\\b(otp|one[- ]time password|verification code|login code|refund|reversed|declined|failed|insufficient balance)\\b.*")) return false;
        return lower.matches(".*\\b(payment|purchase|spent|charged|transaction|paid|card used|paywave|contactless)\\b.*");
    }

    private double parseAmount(String content) {
        Matcher matcher = CURRENCY_AMOUNT.matcher(content);
        if (!matcher.find()) {
            matcher = SUFFIX_AMOUNT.matcher(content);
            if (!matcher.find()) return 0;
        }
        try { return Double.parseDouble(matcher.group(1).replace(",", "")); }
        catch (Exception ignored) { return 0; }
    }

    private String appName(String packageName) {
        try {
            ApplicationInfo info = getPackageManager().getApplicationInfo(packageName, 0);
            return getPackageManager().getApplicationLabel(info).toString();
        } catch (Exception ignored) { return packageName; }
    }

    private String notificationLines(Bundle extras) {
        CharSequence[] lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
        if (lines == null || lines.length == 0) return "";
        StringBuilder result = new StringBuilder();
        for (CharSequence line : lines) {
            if (line == null) continue;
            if (result.length() > 0) result.append(" · ");
            result.append(line);
        }
        return result.toString();
    }

    private String value(CharSequence value) { return value == null ? "" : value.toString().trim(); }
    private String limit(String value, int max) { return value.length() <= max ? value : value.substring(0, max); }
    private String format(long time, String pattern) {
        SimpleDateFormat formatter = new SimpleDateFormat(pattern, Locale.ROOT);
        return formatter.format(new Date(time));
    }
    private String digest(String value) throws Exception {
        byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes("UTF-8"));
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) result.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return result.toString();
    }
}
