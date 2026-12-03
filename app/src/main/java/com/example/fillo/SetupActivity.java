package com.example.fillo;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.fillo.data.BudgetRepository;
import com.example.fillo.data.Money;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** First-run setup, and later the "budget settings" screen. */
public class SetupActivity extends AppCompatActivity {

    private static final String EXTRA_EDIT = "edit";

    private BudgetRepository repo;
    private TextInputLayout budgetLayout;
    private TextInputLayout thresholdLayout;
    private TextInputEditText budgetInput;
    private TextInputEditText thresholdInput;
    private boolean editMode;

    public static Intent editIntent(Context context) {
        return new Intent(context, SetupActivity.class).putExtra(EXTRA_EDIT, true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_setup);
        repo = BudgetRepository.get(this);
        editMode = getIntent().getBooleanExtra(EXTRA_EDIT, false);

        View scroll = findViewById(R.id.setupScroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        budgetLayout = findViewById(R.id.budgetLayout);
        thresholdLayout = findViewById(R.id.thresholdLayout);
        budgetInput = findViewById(R.id.budgetInput);
        thresholdInput = findViewById(R.id.thresholdInput);
        MaterialButton save = findViewById(R.id.saveButton);
        MaterialButton clear = findViewById(R.id.clearButton);

        if (editMode) {
            ((TextView) findViewById(R.id.setupHeadline)).setText(R.string.setup_edit_title);
            ((TextView) findViewById(R.id.setupIntro)).setText(R.string.setup_edit_intro);
            save.setText(R.string.save_changes);
            clear.setVisibility(View.VISIBLE);
            clear.setOnClickListener(v -> confirmClear());
        }

        if (savedInstanceState == null) {
            if (repo.isSetUp()) budgetInput.setText(Money.plain(repo.getBudget()));
            thresholdInput.setText(Money.plain(repo.getThreshold()));
        }

        budgetInput.setOnFocusChangeListener((v, f) -> budgetLayout.setError(null));
        thresholdInput.setOnFocusChangeListener((v, f) -> thresholdLayout.setError(null));
        thresholdInput.setOnEditorActionListener((v, actionId, event) -> {
            save();
            return true;
        });
        save.setOnClickListener(v -> save());
    }

    private void save() {
        budgetLayout.setError(null);
        thresholdLayout.setError(null);

        long budget = Money.parse(String.valueOf(budgetInput.getText()));
        if (budget <= 0) {
            budgetLayout.setError(getString(R.string.error_budget));
            budgetInput.requestFocus();
            return;
        }
        long threshold = Money.parse(String.valueOf(thresholdInput.getText()));
        if (threshold < 0) {
            thresholdLayout.setError(getString(R.string.error_threshold));
            thresholdInput.requestFocus();
            return;
        }
        if (threshold >= budget) {
            thresholdLayout.setError(getString(R.string.error_threshold_too_big));
            thresholdInput.requestFocus();
            return;
        }

        repo.saveSettings(budget, threshold);
        BudgetAlerts.check(this);

        if (!editMode) {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void confirmClear() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_all_title)
                .setMessage(R.string.clear_all_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.clear, (d, w) -> {
                    repo.clearAll();
                    BudgetAlerts.check(this);
                    Snackbar.make(findViewById(R.id.setupRoot), R.string.all_cleared, Snackbar.LENGTH_SHORT).show();
                })
                .show();
    }
}
