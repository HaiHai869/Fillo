package com.example.fillo.data;

import androidx.annotation.ColorInt;
import androidx.annotation.StringRes;

import com.example.fillo.R;

public enum Category {
    FOOD("food", R.string.cat_food, "🍔", 0xFF12B8A0),
    TRANSPORT("transport", R.string.cat_transport, "🚌", 0xFFFF6B5B),
    FUN("fun", R.string.cat_fun, "🎉", 0xFFFFC21A),
    SHOPPING("shopping", R.string.cat_shopping, "🛍️", 0xFFFF9A4D),
    BILLS("bills", R.string.cat_bills, "🧾", 0xFF14213D),
    HEALTH("health", R.string.cat_health, "💊", 0xFF4DA3FF),
    OTHER("other", R.string.cat_other, "✨", 0xFF9AA3B5);

    public final String id;
    @StringRes
    public final int label;
    public final String emoji;
    @ColorInt
    public final int color;

    Category(String id, int label, String emoji, int color) {
        this.id = id;
        this.label = label;
        this.emoji = emoji;
        this.color = color;
    }

    public static Category fromId(String id) {
        for (Category c : values()) {
            if (c.id.equals(id)) return c;
        }
        return OTHER;
    }
}
