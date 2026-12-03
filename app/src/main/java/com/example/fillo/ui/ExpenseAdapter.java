package com.example.fillo.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fillo.R;
import com.example.fillo.data.Expense;
import com.example.fillo.data.Money;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ExpenseAdapter extends ListAdapter<Expense, ExpenseAdapter.Holder> {

    public interface OnExpenseClick {
        void onClick(Expense expense);
    }

    private final OnExpenseClick listener;

    public ExpenseAdapter(OnExpenseClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        Expense e = getItem(position);
        Context ctx = h.itemView.getContext();
        String categoryName = ctx.getString(e.category.label);

        h.emoji.setText(e.category.emoji);
        ViewCompat.setBackgroundTintList(h.emoji,
                ColorStateList.valueOf(ColorUtils.setAlphaComponent(e.category.color, 0x33)));
        h.title.setText(e.note.isEmpty() ? categoryName : e.note);
        h.subtitle.setText(categoryName + " · " + formatDate(ctx, e.time));
        h.amount.setText("−" + Money.format(e.amount));
        h.itemView.setOnClickListener(v -> listener.onClick(e));
    }

    public Expense getExpenseAt(int position) {
        return getItem(position);
    }

    static String formatDate(Context ctx, long time) {
        if (DateUtils.isToday(time)) return ctx.getString(R.string.today);
        if (DateUtils.isToday(time + DateUtils.DAY_IN_MILLIS)) return ctx.getString(R.string.yesterday);
        return new SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(new Date(time));
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView emoji;
        final TextView title;
        final TextView subtitle;
        final TextView amount;

        Holder(View v) {
            super(v);
            emoji = v.findViewById(R.id.emoji);
            title = v.findViewById(R.id.title);
            subtitle = v.findViewById(R.id.subtitle);
            amount = v.findViewById(R.id.amount);
        }
    }

    private static final DiffUtil.ItemCallback<Expense> DIFF = new DiffUtil.ItemCallback<Expense>() {
        @Override
        public boolean areItemsTheSame(@NonNull Expense a, @NonNull Expense b) {
            return a.id.equals(b.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Expense a, @NonNull Expense b) {
            return a.amount == b.amount && a.time == b.time
                    && a.category == b.category && a.note.equals(b.note);
        }
    };
}
