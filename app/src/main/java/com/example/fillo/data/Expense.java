package com.example.fillo.data;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.UUID;

public class Expense {
    public final String id;
    /** Amount in agorot. */
    public long amount;
    public Category category;
    public String note;
    public long time;

    public Expense(String id, long amount, Category category, String note, long time) {
        this.id = id;
        this.amount = amount;
        this.category = category;
        this.note = note == null ? "" : note;
        this.time = time;
    }

    public static Expense create(long amount, Category category, String note, long time) {
        return new Expense(UUID.randomUUID().toString(), amount, category, note, time);
    }

    public Expense copy() {
        return new Expense(id, amount, category, note, time);
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("amount", amount);
        o.put("category", category.id);
        o.put("note", note);
        o.put("time", time);
        return o;
    }

    static Expense fromJson(JSONObject o) {
        return new Expense(
                o.optString("id", UUID.randomUUID().toString()),
                o.optLong("amount"),
                Category.fromId(o.optString("category")),
                o.optString("note", ""),
                o.optLong("time", System.currentTimeMillis()));
    }
}
