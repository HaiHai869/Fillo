package com.example.fillo;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fillo.data.BudgetRepository;
import com.example.fillo.data.Category;
import com.example.fillo.data.Expense;
import com.example.fillo.data.Money;
import com.example.fillo.data.MonthKey;
import com.example.fillo.ui.ExpenseAdapter;
import com.example.fillo.ui.ExpenseSheet;
import com.example.fillo.ui.WaveFillView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class MainActivity extends AppCompatActivity implements ExpenseSheet.Listener {

    private static final String STATE_MONTH = "month";

    private BudgetRepository repo;
    private MonthKey month;
    private ExpenseAdapter adapter;

    private TextView monthTitle, heroLabel, heroAmount, heroSub;
    private TextView statBudget, statSpent, statPerDay, statPerDayLabel, spendingCount;
    private TextView alertTitle, alertBody;
    private MaterialButton prevMonth, nextMonth;
    private WaveFillView waveFill;
    private LinearProgressIndicator progress;
    private MaterialCardView alertCard;
    private LinearLayout categoryContainer;
    private View emptyState;
    private RecyclerView list;
    private ExtendedFloatingActionButton addButton;
    private boolean firstRender = true;

    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) BudgetAlerts.check(this);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repo = BudgetRepository.get(this);
        if (!repo.isSetUp()) {
            startActivity(new Intent(this, SetupActivity.class));
            finish();
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        BudgetAlerts.createChannel(this);

        bindViews();
        applyInsets();

        month = MonthKey.now();
        if (savedInstanceState != null) {
            int id = savedInstanceState.getInt(STATE_MONTH, month.id());
            month = new MonthKey(id / 100, id % 100 - 1);
        }

        adapter = new ExpenseAdapter(e -> ExpenseSheet.editExpense(e).show(getSupportFragmentManager(), "expense"));
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        attachSwipeToDelete();

        prevMonth.setOnClickListener(v -> {
            month = month.plus(-1);
            render();
        });
        nextMonth.setOnClickListener(v -> {
            month = month.plus(1);
            render();
        });
        findViewById(R.id.settingsButton).setOnClickListener(v -> startActivity(SetupActivity.editIntent(this)));
        addButton.setOnClickListener(v ->
                ExpenseSheet.newExpense(month.defaultExpenseTime()).show(getSupportFragmentManager(), "expense"));

        NestedScrollView scroll = findViewById(R.id.scroll);
        scroll.setOnScrollChangeListener((NestedScrollView.OnScrollChangeListener) (v, x, y, oldX, oldY) -> {
            if (y > oldY + 8 && addButton.isExtended()) addButton.shrink();
            else if (y < oldY - 8 && !addButton.isExtended()) addButton.extend();
        });

        askForNotificationPermission();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repo.isSetUp() && adapter != null) {
            BudgetAlerts.check(this);
            render();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (month != null) outState.putInt(STATE_MONTH, month.id());
    }

    private void bindViews() {
        monthTitle = findViewById(R.id.monthTitle);
        heroLabel = findViewById(R.id.heroLabel);
        heroAmount = findViewById(R.id.heroAmount);
        heroSub = findViewById(R.id.heroSub);
        statBudget = findViewById(R.id.statBudget);
        statSpent = findViewById(R.id.statSpent);
        statPerDay = findViewById(R.id.statPerDay);
        statPerDayLabel = findViewById(R.id.statPerDayLabel);
        spendingCount = findViewById(R.id.spendingCount);
        alertCard = findViewById(R.id.alertCard);
        alertTitle = findViewById(R.id.alertTitle);
        alertBody = findViewById(R.id.alertBody);
        prevMonth = findViewById(R.id.prevMonth);
        nextMonth = findViewById(R.id.nextMonth);
        waveFill = findViewById(R.id.waveFill);
        progress = findViewById(R.id.progress);
        categoryContainer = findViewById(R.id.categoryContainer);
        emptyState = findViewById(R.id.emptyState);
        list = findViewById(R.id.expenseList);
        addButton = findViewById(R.id.addButton);
    }

    private void applyInsets() {
        View content = findViewById(R.id.content);
        final int padTop = content.getPaddingTop();
        final int padBottom = content.getPaddingBottom();
        final ViewGroup.MarginLayoutParams fabLp = (ViewGroup.MarginLayoutParams) addButton.getLayoutParams();
        final int fabMargin = fabLp.bottomMargin;
        final int fabEnd = fabLp.rightMargin;
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            content.setPadding(content.getPaddingLeft() , padTop + bars.top, content.getPaddingRight(), padBottom + bars.bottom);
            v.setPadding(bars.left, 0, bars.right, 0);
            fabLp.bottomMargin = fabMargin + bars.bottom;
            fabLp.rightMargin = fabEnd;
            addButton.setLayoutParams(fabLp);
            return insets;
        });
    }

    private void askForNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return;
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) return;
        if (repo.hasAskedForNotifications()) return;
        repo.setAskedForNotifications();
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    // ---- Rendering ----

    private void render() {
        boolean animate = !firstRender;
        firstRender = false;

        long budget = repo.getBudget();
        long spent = repo.spentIn(month);
        long remaining = budget - spent;
        long threshold = repo.getThreshold();
        List<Expense> expenses = repo.expensesIn(month);

        // Month switcher – no browsing into the future.
        monthTitle.setText(month.title());
        boolean canGoNext = !month.isCurrent() && !month.isAfter(MonthKey.now());
        nextMonth.setEnabled(canGoNext);
        nextMonth.setAlpha(canGoNext ? 1f : 0.3f);

        // Hero
        heroLabel.setText(getString(R.string.month_budget, month.monthName()));
        boolean over = remaining < 0;
        heroAmount.setText(getString(over ? R.string.amount_over : R.string.amount_left,
                Money.format(over ? -remaining : remaining)));
        heroAmount.setTextColor(ContextCompat.getColor(this, over ? R.color.coral_deep : R.color.navy));
        heroSub.setText(getString(R.string.spent_of, Money.format(spent), Money.format(budget)));

        float ratio = budget > 0 ? (float) spent / budget : (spent > 0 ? 1f : 0f);
        boolean warning = budget > 0 && remaining <= threshold;
        int indicator;
        if (warning) indicator = ContextCompat.getColor(this, R.color.coral);
        else if (ratio >= 0.8f) indicator = ContextCompat.getColor(this, R.color.orange);
        else indicator = ContextCompat.getColor(this, R.color.teal);
        progress.setIndicatorColor(indicator);
        progress.setProgressCompat(Math.min(100, Math.round(ratio * 100)), animate);

        waveFill.setFill(ratio, animate);
        if (warning) {
            waveFill.setWaveColors(ContextCompat.getColor(this, R.color.coral), ContextCompat.getColor(this, R.color.coral_deep));
        } else {
            waveFill.setWaveColors(ContextCompat.getColor(this, R.color.teal), ContextCompat.getColor(this, R.color.teal_dark));
        }

        // Stats
        statBudget.setText(Money.format(budget));
        statSpent.setText(Money.format(spent));
        int daysLeft = month.daysLeftIncludingToday();
        if (daysLeft > 0) {
            statPerDayLabel.setText(R.string.stat_per_day);
            statPerDay.setText(remaining > 0 ? Money.format(remaining / daysLeft) : Money.format(0));
        } else {
            statPerDayLabel.setText(R.string.stat_per_day_ended);
            statPerDay.setText("0");
        }

        // Close-to-limit banner (only meaningful for the month you're living in)
        if (warning && month.isCurrent()) {
            String[] msg = BudgetAlerts.message(this, repo, month);
            alertTitle.setText(msg[0]);
            alertBody.setText(msg[1]);
            alertCard.setVisibility(View.VISIBLE);
        } else {
            alertCard.setVisibility(View.GONE);
        }

        renderCategories(budget);

        // List
        adapter.submitList(expenses);
        emptyState.setVisibility(expenses.isEmpty() ? View.VISIBLE : View.GONE);
        list.setVisibility(expenses.isEmpty() ? View.GONE : View.VISIBLE);
        spendingCount.setText(getResources().getQuantityString(R.plurals.items, expenses.size(), expenses.size()));
    }

    private void renderCategories(long budget) {
        categoryContainer.removeAllViews();
        Map<Category, Long> byCategory = repo.spentByCategory(month);
        List<Map.Entry<Category, Long>> entries = new ArrayList<>(byCategory.entrySet());
        entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));

        LayoutInflater inflater = LayoutInflater.from(this);
        if (entries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(R.string.no_categories);
            empty.setTextColor(ContextCompat.getColor(this, R.color.muted));
            empty.setTextSize(14);
            empty.setPadding(0, dp(12), 0, 0);
            categoryContainer.addView(empty);
            return;
        }
        for (Map.Entry<Category, Long> entry : entries) {
            Category c = entry.getKey();
            long amount = entry.getValue();
            View row = inflater.inflate(R.layout.item_category_bar, categoryContainer, false);
            ((TextView) row.findViewById(R.id.categoryName)).setText(c.emoji + "  " + getString(c.label));
            int percent = budget > 0 ? Math.round(amount * 100f / budget) : 0;
            ((TextView) row.findViewById(R.id.categoryValue))
                    .setText(getString(R.string.category_amount, Money.format(amount), percent));
            LinearProgressIndicator bar = row.findViewById(R.id.categoryBar);
            bar.setIndicatorColor(c.color);
            bar.setProgress(budget > 0 ? (int) Math.min(1000, amount * 1000 / budget) : 0);
            categoryContainer.addView(row);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    // ---- Changes ----

    @Override
    public void onExpenseSaved(Expense expense, boolean isNew) {
        if (isNew) repo.add(expense);
        else repo.update(expense);
        if (!month.contains(expense.time)) month = MonthKey.of(expense.time);
        afterChange();
    }

    @Override
    public void onExpenseDeleted(Expense expense) {
        deleteWithUndo(expense.id);
    }

    private void deleteWithUndo(String id) {
        Expense removed = repo.delete(id);
        afterChange();
        if (removed == null) return;
        Snackbar.make(findViewById(R.id.main), R.string.deleted, Snackbar.LENGTH_LONG)
                .setAnchorView(addButton)
                .setActionTextColor(ContextCompat.getColor(this, R.color.sun))
                .setAction(R.string.undo, v -> {
                    repo.add(removed);
                    afterChange();
                })
                .show();
    }

    private void afterChange() {
        MonthKey now = MonthKey.now();
        int alreadySent = repo.getAlertLevelSent(now);
        BudgetAlerts.check(this);
        render();
        // A gentle buzz the moment you cross into "close to the limit" or "over".
        if (BudgetAlerts.levelFor(repo, now) > alreadySent && month.isCurrent()) {
            alertCard.performHapticFeedback(Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS);
        }
    }

    private void attachSwipeToDelete() {
        ItemTouchHelper helper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                deleteWithUndo(adapter.getExpenseAt(pos).id);
            }
        });
        helper.attachToRecyclerView(list);
    }
}
