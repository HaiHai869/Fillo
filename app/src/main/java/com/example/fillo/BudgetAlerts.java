package com.example.fillo;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.fillo.data.BudgetRepository;
import com.example.fillo.data.Money;
import com.example.fillo.data.MonthKey;

/**
 * Decides when the user is close to (or over) the monthly limit and sends a notification
 * the first time each alert level is reached in a month.
 */
public final class BudgetAlerts {

    public static final int LEVEL_NONE = 0;
    /** Remaining balance is at or below the warning threshold (default ₪20). */
    public static final int LEVEL_LOW = 1;
    /** Budget fully used or exceeded. */
    public static final int LEVEL_LIMIT = 2;

    private static final String CHANNEL_ID = "budget_alerts";
    private static final int NOTIFICATION_ID = 2001;

    private BudgetAlerts() {
    }

    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID, context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.channel_description));
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(channel);
    }

    /** Alert level for a month, without side effects. */
    public static int levelFor(BudgetRepository repo, MonthKey month) {
        long budget = repo.getBudget();
        if (budget <= 0) return LEVEL_NONE;
        long remaining = budget - repo.spentIn(month);
        if (remaining <= 0) return LEVEL_LIMIT;
        if (remaining <= repo.getThreshold()) return LEVEL_LOW;
        return LEVEL_NONE;
    }

    /**
     * Re-checks the current month after a change and notifies if a new alert level was reached.
     * When the balance goes back up (expense deleted, budget raised) the alert re-arms.
     */
    public static void check(Context context) {
        BudgetRepository repo = BudgetRepository.get(context);
        MonthKey month = MonthKey.now();
        int level = levelFor(repo, month);
        int alreadySent = repo.getAlertLevelSent(month);
        if (level > alreadySent) notify(context, repo, month, level);
        if (level != alreadySent) repo.setAlertLevelSent(month, level);
    }

    private static void notify(Context context, BudgetRepository repo, MonthKey month, int level) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return; // The in-app banner still shows the warning.
        }
        createChannel(context);

        String[] text = message(context, repo, month);
        Intent intent = new Intent(context, MainActivity.class)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pending = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_fillo)
                .setColor(ContextCompat.getColor(context, level == LEVEL_LIMIT ? R.color.coral : R.color.orange))
                .setContentTitle(text[0])
                .setContentText(text[1])
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text[1]))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(pending)
                .setAutoCancel(true);
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
        } catch (SecurityException ignored) {
            // Permission revoked between the check and the call.
        }
    }

    /** Title and body for the current state of a month; also used by the in-app banner. */
    public static String[] message(Context context, BudgetRepository repo, MonthKey month) {
        long budget = repo.getBudget();
        long remaining = budget - repo.spentIn(month);
        String monthName = month.monthName();
        if (remaining < 0) {
            return new String[]{
                    context.getString(R.string.alert_over_title),
                    context.getString(R.string.alert_over_body, Money.format(-remaining), Money.format(budget), monthName)};
        }
        if (remaining == 0) {
            return new String[]{
                    context.getString(R.string.alert_zero_title),
                    context.getString(R.string.alert_zero_body, Money.format(budget), monthName)};
        }
        return new String[]{
                context.getString(R.string.alert_low_title),
                context.getString(R.string.alert_low_body, Money.format(remaining), Money.format(budget), monthName)};
    }
}
