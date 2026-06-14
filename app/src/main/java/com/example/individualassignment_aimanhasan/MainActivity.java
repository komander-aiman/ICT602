package com.example.individualassignment_aimanhasan;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.Calendar;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // Keys for saving state across screen rotation
    private static final String KEY_UNITS  = "saved_units";
    private static final String KEY_TOTAL  = "saved_total";
    private static final String KEY_FINAL  = "saved_final";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        final DatabaseHelper myDb = new DatabaseHelper(this);

        // ── 1. Bind all UI components ─────────────────────────────────────────
        Spinner  spinnerMonth    = findViewById(R.id.spinnerMonth);
        EditText etUnits         = findViewById(R.id.etUnits);
        EditText etYear          = findViewById(R.id.etYear);
        SeekBar  seekBarRebate   = findViewById(R.id.seekBarRebate);
        TextView tvRebateLabel   = findViewById(R.id.tvRebateLabel);
        TextView tvTotalCharges  = findViewById(R.id.tvTotalCharges);
        TextView tvFinalCost     = findViewById(R.id.tvFinalCost);
        TextView btnTariffInfo   = findViewById(R.id.btnTariffInfo);
        Button   btnCalculate    = findViewById(R.id.btnCalculate);
        Button   btnViewRecords  = findViewById(R.id.btnViewRecords);
        Button   btnAbout        = findViewById(R.id.btnAbout);

        // ── 2. Pre-fill current year ──────────────────────────────────────────
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        etYear.setText(String.valueOf(currentYear));

        // ── 3. Restore state after screen rotation ────────────────────────────
        if (savedInstanceState != null) {
            etUnits.setText(savedInstanceState.getString(KEY_UNITS, ""));
            tvTotalCharges.setText(savedInstanceState.getString(KEY_TOTAL, "RM 0.00"));
            tvFinalCost.setText(savedInstanceState.getString(KEY_FINAL, "RM 0.00"));
        }

        // ── 4. Month Spinner ──────────────────────────────────────────────────
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.month_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(adapter);

        // ── 5. SeekBar → live rebate label update ─────────────────────────────
        seekBarRebate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvRebateLabel.setText(getString(R.string.rebate_percentage, progress));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // ── 6. Tariff info popup ──────────────────────────────────────────────
        btnTariffInfo.setOnClickListener(v -> showTariffDialog());

        // ── 7. Calculate button ───────────────────────────────────────────────
        btnCalculate.setOnClickListener(v -> {
            // A. Validate units input
            String unitStr = etUnits.getText().toString();
            if (unitStr.isEmpty()) {
                etUnits.setError("Please enter electricity units");
                return;
            }
            double units;
            try {
                units = Double.parseDouble(unitStr);
            } catch (NumberFormatException e) {
                etUnits.setError("Invalid number format");
                return;
            }
            if (units < 1 || units > 1000) {
                etUnits.setError("Units must be between 1 and 1000");
                return;
            }

            // B. Validate year input
            String yearStr = etYear.getText().toString();
            if (yearStr.isEmpty()) {
                etYear.setError("Please enter a year");
                return;
            }
            int year;
            try {
                year = Integer.parseInt(yearStr);
                if (year < 2000 || year > 2099) {
                    etYear.setError("Enter a valid year (2000–2099)");
                    return;
                }
            } catch (NumberFormatException e) {
                etYear.setError("Invalid year");
                return;
            }

            // C. Block-rate billing calculation (TNB Tariff B)
            double totalCharges;
            if (units <= 200) {
                totalCharges = units * 0.218;
            } else if (units <= 300) {
                totalCharges = (200 * 0.218) + ((units - 200) * 0.334);
            } else if (units <= 600) {
                totalCharges = (200 * 0.218) + (100 * 0.334) + ((units - 300) * 0.516);
            } else {
                totalCharges = (200 * 0.218) + (100 * 0.334) + (300 * 0.516) + ((units - 600) * 0.546);
            }

            // D. Rebate & final cost
            int rebatePercentage = seekBarRebate.getProgress();
            double rebateAmount  = totalCharges * (rebatePercentage / 100.0);
            double finalCost     = totalCharges - rebateAmount;

            // E. Display results
            tvTotalCharges.setText(String.format(Locale.getDefault(), "RM %.2f", totalCharges));
            tvFinalCost.setText(String.format(Locale.getDefault(), "RM %.2f", finalCost));

            // F. Duplicate month/year check before saving
            String selectedMonth = spinnerMonth.getSelectedItem().toString();
            int duplicateId = myDb.findDuplicateId(selectedMonth, year);

            final double finalTotalCharges = totalCharges;
            final double finalCostValue    = finalCost;

            if (duplicateId != -1) {
                // A record for this month/year already exists — ask user what to do
                new AlertDialog.Builder(this)
                        .setTitle("⚠️ Duplicate Record Found")
                        .setMessage("A record for " + selectedMonth + " " + year +
                                " already exists.\n\nWould you like to update it with these new values?")
                        .setPositiveButton("Update", (dialog, which) -> {
                            boolean updated = myDb.updateData(
                                    String.valueOf(duplicateId),
                                    selectedMonth, year, units, rebatePercentage,
                                    finalTotalCharges, finalCostValue);
                            Toast.makeText(this,
                                    updated ? "Record Updated!" : "Error updating record",
                                    Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            } else {
                // No duplicate — insert new record
                boolean isInserted = myDb.insertData(
                        selectedMonth, year, units, rebatePercentage,
                        finalTotalCharges, finalCostValue);
                Toast.makeText(this,
                        isInserted ? "Calculation Saved!" : "Error Saving Data",
                        Toast.LENGTH_SHORT).show();
            }
        });

        // ── 8. Navigation buttons ─────────────────────────────────────────────
        btnViewRecords.setOnClickListener(v ->
                startActivity(new Intent(this, ViewRecordsActivity.class)));

        btnAbout.setOnClickListener(v ->
                startActivity(new Intent(this, AboutActivity.class)));
    }

    // ── 9. Save state before screen rotation ─────────────────────────────────
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        EditText etUnits        = findViewById(R.id.etUnits);
        TextView tvTotalCharges = findViewById(R.id.tvTotalCharges);
        TextView tvFinalCost    = findViewById(R.id.tvFinalCost);

        outState.putString(KEY_UNITS, etUnits.getText().toString());
        outState.putString(KEY_TOTAL, tvTotalCharges.getText().toString());
        outState.putString(KEY_FINAL, tvFinalCost.getText().toString());
    }

    // ── Helper: TNB tariff info dialog ────────────────────────────────────────
    private void showTariffDialog() {
        new AlertDialog.Builder(this)
                .setTitle("⚡ TNB Tariff B — Domestic Rates")
                .setMessage(
                        "Block 1 (1–200 kWh):\t\tRM 0.218 / kWh\n" +
                        "Block 2 (201–300 kWh):\tRM 0.334 / kWh\n" +
                        "Block 3 (301–600 kWh):\tRM 0.516 / kWh\n" +
                        "Block 4 (above 600 kWh):\tRM 0.546 / kWh\n\n" +
                        "Rates are cumulative (block-rated).\n" +
                        "Source: TNB Domestic Tariff B\n" +
                        "Effective: January 2024\n\n" +
                        "For the latest rates, visit:\ntnb.com.my/residential/pricing-tariffs"
                )
                .setPositiveButton("Got it", null)
                .show();
    }
}
