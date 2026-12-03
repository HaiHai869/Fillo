package com.example.fillo.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Stores the budget settings and every expense on the device. */
public final class BudgetRepository {

    private static final String PREFS = "fillo";
    private static final String KEY_SETUP_DONE = "setup_done";
    private static final String KEY_BUDGET = "budget";
    private static final String KEY_THRESHOLD = "threshold";
    private static final String KEY_EXPENSES = "expenses";
    private static final String KEY_ASKED_NOTIFICATIONS = "asked_notifications";

    /** Default warning point: 20 ILS before the limit. */
    public static final long DEFAULT_THRESHOLD = 20_00;

    private static BudgetRepository instance;

    private final SharedPreferences prefs;
    private final List<Expense> expenses = new ArrayList<>();

    private BudgetRepository(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        load();
    }

    public static synchronized BudgetRepository get(Context context) {
        if (instance == null) instance = new BudgetRepository(context);
        return instance;
    }

    // ---- Settings ----

    public boolean isSetUp() {
        return prefs.getBoolean(KEY_SETUP_DONE, false);
    }

    public long getBudget() {
        return prefs.getLong(KEY_BUDGET, 0);
    }

    public long getThreshold() {
        return prefs.getLong(KEY_THRESHOLD, DEFAULT_THRESHOLD);
    }

    public void saveSettings(long budget, long threshold) {
        prefs.edit()
                .putLong(KEY_BUDGET, budget)
                .putLong(KEY_THRESHOLD, threshold)
                .putBoolean(KEY_SETUP_DONE, true)
                .apply();
    }

    public boolean hasAskedForNotifications() {
        return prefs.getBoolean(KEY_ASKED_NOTIFICATIONS, false);
    }

    public void setAskedForNotifications() {
        prefs.edit().putBoolean(KEY_ASKED_NOTIFICATIONS, true).apply();
    }

    /** Remembers which alert level was already sent for a month so we don't spam. */
    public int getAlertLevelSent(MonthKey month) {
        return prefs.getInt("alert_" + month.id(), 0);
    }

    public void setAlertLevelSent(MonthKey month, int level) {
        prefs.edit().putInt("alert_" + month.id(), level).apply();
    }

    // ---- Expenses ----

    @Nullable
    public Expense find(String id) {
        for (Expense e : expenses) {
            if (e.id.equals(id)) return e;
        }
        return null;
    }

    public void add(Expense expense) {
        expenses.add(expense);
        save();
    }

    public void update(Expense expense) {
        for (int i = 0; i < expenses.size(); i++) {
            if (expenses.get(i).id.equals(expense.id)) {
                expenses.set(i, expense);
                save();
                return;
            }
        }
        add(expense);
    }

    @Nullable
    public Expense delete(String id) {
        Expense found = find(id);
        if (found != null) {
            expenses.remove(found);
            save();
        }
        return found;
    }

    public void clearAll() {
        expenses.clear();
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith("alert_")) editor.remove(key);
        }
        editor.apply();
        save();
    }

    /** Expenses in the month, newest first. */
    public List<Expense> expensesIn(MonthKey month) {
        List<Expense> result = new ArrayList<>();
        for (Expense e : expenses) {
            if (month.contains(e.time)) result.add(e.copy());
        }
        Collections.sort(result, (a, b) -> Long.compare(b.time, a.time));
        return result;
    }

    public long spentIn(MonthKey month) {
        long total = 0;
        for (Expense e : expenses) {
            if (month.contains(e.time)) total += e.amount;
        }
        return total;
    }

    public Map<Category, Long> spentByCategory(MonthKey month) {
        Map<Category, Long> map = new EnumMap<>(Category.class);
        for (Expense e : expenses) {
            if (!month.contains(e.time)) continue;
            Long current = map.get(e.category);
            map.put(e.category, (current == null ? 0 : current) + e.amount);
        }
        return map;
    }

    private void load() {
        expenses.clear();
        String raw = prefs.getString(KEY_EXPENSES, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                expenses.add(Expense.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException ignored) {
            // Corrupt data – start fresh rather than crash.
        }
    }

    private void save() {
        JSONArray array = new JSONArray();
        try {
            for (Expense e : expenses) array.put(e.toJson());
        } catch (JSONException ignored) {
        }
        prefs.edit().putString(KEY_EXPENSES, array.toString()).apply();
    }
}
