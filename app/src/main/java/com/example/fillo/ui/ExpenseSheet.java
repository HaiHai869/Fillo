package com.example.fillo.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.fillo.R;
import com.example.fillo.data.BudgetRepository;
import com.example.fillo.data.Category;
import com.example.fillo.data.Expense;
import com.example.fillo.data.Money;
import com.example.fillo.data.MonthKey;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Calendar;
import java.util.TimeZone;

/** Bottom sheet to add a new expense or edit/delete an existing one. */
public class ExpenseSheet extends BottomSheetDialogFragment {

    public interface Listener {
        void onExpenseSaved(Expense expense, boolean isNew);

        void onExpenseDeleted(Expense expense);
    }

    private static final String ARG_ID = "id";
    private static final String ARG_TIME = "time";
    private static final String STATE_TIME = "state_time";

    private BudgetRepository repo;
    @Nullable
    private Expense original;
    private long time;

    private TextInputLayout amountLayout;
    private TextInputEditText amountInput;
    private TextInputEditText noteInput;
    private ChipGroup chips;
    private Chip dateChip;

    public static ExpenseSheet newExpense(long defaultTime) {
        ExpenseSheet sheet = new ExpenseSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_TIME, defaultTime);
        sheet.setArguments(args);
        return sheet;
    }

    public static ExpenseSheet editExpense(Expense expense) {
        ExpenseSheet sheet = new ExpenseSheet();
        Bundle args = new Bundle();
        args.putString(ARG_ID, expense.id);
        args.putLong(ARG_TIME, expense.time);
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_expense, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = BudgetRepository.get(requireContext());
        Bundle args = requireArguments();
        String id = args.getString(ARG_ID);
        original = id == null ? null : repo.find(id);
        time = savedInstanceState != null
                ? savedInstanceState.getLong(STATE_TIME)
                : args.getLong(ARG_TIME, System.currentTimeMillis());

        amountLayout = view.findViewById(R.id.amountLayout);
        amountInput = view.findViewById(R.id.amountInput);
        noteInput = view.findViewById(R.id.noteInput);
        chips = view.findViewById(R.id.categoryChips);
        dateChip = view.findViewById(R.id.dateChip);
        MaterialButton saveButton = view.findViewById(R.id.saveButton);
        MaterialButton deleteButton = view.findViewById(R.id.deleteButton);
        android.widget.TextView title = view.findViewById(R.id.sheetTitle);

        boolean editing = original != null;
        title.setText(editing ? R.string.edit_spending_title : R.string.add_spending_title);
        deleteButton.setVisibility(editing ? View.VISIBLE : View.GONE);

        buildChips(editing ? original.category : Category.FOOD);

        if (editing && savedInstanceState == null) {
            amountInput.setText(Money.plain(original.amount));
            noteInput.setText(original.note);
        }

        amountInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                amountLayout.setError(null);
                updatePreview();
            }
        });
        amountInput.setOnEditorActionListener((v, actionId, event) -> {
            save();
            return true;
        });

        dateChip.setOnClickListener(v -> pickDate());
        updateDateChip();
        updatePreview();

        saveButton.setOnClickListener(v -> save());
        deleteButton.setOnClickListener(v -> {
            if (original != null && getActivity() instanceof Listener) {
                ((Listener) getActivity()).onExpenseDeleted(original);
            }
            dismiss();
        });

        if (!editing) {
            amountInput.requestFocus();
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        if (getDialog() instanceof BottomSheetDialog) {
            BottomSheetDialog dialog = (BottomSheetDialog) getDialog();
            dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            dialog.getBehavior().setSkipCollapsed(true);
            if (original == null && dialog.getWindow() != null) {
                dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                        | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            }
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_TIME, time);
    }

    private void buildChips(Category selected) {
        Context ctx = requireContext();
        int navy = ContextCompat.getColor(ctx, R.color.navy);
        for (Category c : Category.values()) {
            Chip chip = new Chip(ctx, null, com.google.android.material.R.attr.chipStyle);
            chip.setId(View.generateViewId());
            chip.setTag(c);
            chip.setText(c.emoji + "  " + getString(c.label));
            chip.setCheckable(true);
            chip.setCheckedIconVisible(false);
            chip.setTextColor(navy);
            chip.setTextSize(15);
            chip.setChipStrokeWidth(0f);
            int[][] states = {new int[]{android.R.attr.state_checked}, new int[]{}};
            int[] colors = {ColorUtils.setAlphaComponent(c.color, 0x55), ContextCompat.getColor(ctx, R.color.cream)};
            chip.setChipBackgroundColor(new ColorStateList(states, colors));
            chips.addView(chip);
            if (c == selected) chip.setChecked(true);
        }
    }

    private Category selectedCategory() {
        Chip chip = chips.findViewById(chips.getCheckedChipId());
        return chip == null ? Category.OTHER : (Category) chip.getTag();
    }

    private void pickDate() {
        Calendar local = Calendar.getInstance();
        local.setTimeInMillis(time);
        Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH));

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.pick_date)
                .setSelection(utc.getTimeInMillis())
                .build();
        picker.addOnPositiveButtonClickListener(selection -> {
            Calendar picked = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            picked.setTimeInMillis(selection);
            Calendar result = Calendar.getInstance();
            result.setTimeInMillis(time);
            result.set(picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH));
            time = result.getTimeInMillis();
            updateDateChip();
            updatePreview();
        });
        picker.show(getChildFragmentManager(), "date");
    }

    private void updateDateChip() {
        dateChip.setText(ExpenseAdapter.formatDate(requireContext(), time));
    }

    /** Live "₪X left after this" hint under the amount. */
    private void updatePreview() {
        long amount = Money.parse(String.valueOf(amountInput.getText()));
        if (amount <= 0 || repo.getBudget() <= 0) {
            amountLayout.setHelperText(null);
            return;
        }
        MonthKey month = MonthKey.of(time);
        long spent = repo.spentIn(month);
        if (original != null && month.contains(original.time)) spent -= original.amount;
        long after = repo.getBudget() - spent - amount;

        Context ctx = requireContext();
        int color;
        if (after < 0) {
            amountLayout.setHelperText(getString(R.string.after_over, Money.format(-after)));
            color = ContextCompat.getColor(ctx, R.color.coral_deep);
        } else {
            amountLayout.setHelperText(getString(R.string.after_left, Money.format(after)));
            color = ContextCompat.getColor(ctx,
                    after <= repo.getThreshold() ? R.color.coral_deep : R.color.teal_dark);
        }
        amountLayout.setHelperTextColor(ColorStateList.valueOf(color));
    }

    private void save() {
        long amount = Money.parse(String.valueOf(amountInput.getText()));
        if (amount <= 0) {
            amountLayout.setError(getString(R.string.error_amount));
            return;
        }
        String note = String.valueOf(noteInput.getText()).trim();
        Category category = selectedCategory();
        boolean isNew = original == null;
        Expense expense = isNew
                ? Expense.create(amount, category, note, time)
                : new Expense(original.id, amount, category, note, time);
        if (getActivity() instanceof Listener) {
            ((Listener) getActivity()).onExpenseSaved(expense, isNew);
        }
        dismiss();
    }
}
