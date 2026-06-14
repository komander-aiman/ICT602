package com.example.individualassignment_aimanhasan;

import android.database.Cursor;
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

public class DetailActivity extends AppCompatActivity {

    private static final String KEY_TOTAL = "detail_total";
    private static final String KEY_FINAL = "detail_final";

    DatabaseHelper myDb;
    Spinner  detailSpinnerMonth;
    EditText detailEtUnits;
    EditText detailEtYear;
    SeekBar  detailSeekBarRebate;
    TextView detailTvRebateLabel;
    TextView detailTvTotal;
    TextView detailTvFinal;
    Button   btnUpdate;
    Button   btnDelete;

    int recordId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        myDb = new DatabaseHelper(this);

        // ── 1. Bind UI components ─────────────────────────────────────────────
        detailSpinnerMonth  = findViewById(R.id.detailSpinnerMonth);
        detailEtUnits       = findViewById(R.id.detailEtUnits);
        detailEtYear        = findViewById(R.id.detailEtYear);
        detailSeekBarRebate = findViewById(R.id.detailSeekBarRebate);
        detailTvRebateLabel = findViewById(R.id.detailTvRebateLabel);
        detailTvTotal       = findViewById(R.id.detailTvTotal);
        detailTvFinal       = findViewById(R.id.detailTvFinal);
        btnUpdate           = findViewById(R.id.btnUpdate);
        btnDelete           = findViewById(R.id.btnDelete);

        // ── 2. Month Spinner setup ────────────────────────────────────────────
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.month_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        detailSpinnerMonth.setAdapter(adapter);

        // ── 3. SeekBar listener ───────────────────────────────────────────────
        detailSeekBarRebate.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                detailTvRebateLabel.setText(getString(R.string.rebate_percentage, progress));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        // ── 4. Load record from database ──────────────────────────────────────
        recordId = getIntent().getIntExtra("RECORD_ID", -1);
        if (recordId != -1) {
            loadRecordData(recordId);
        } else {
            Toast.makeText(this, "Error loading record", Toast.LENGTH_SHORT).show();
            finish();
        }

        // ── 5. Restore calculated results after screen rotation ───────────────
        if (savedInstanceState != null) {
            detailTvTotal.setText(savedInstanceState.getString(KEY_TOTAL, detailTvTotal.getText().toString()));
            detailTvFinal.setText(savedInstanceState.getString(KEY_FINAL, detailTvFinal.getText().toString()));
        }

        // ── 6. Update button ──────────────────────────────────────────────────
        btnUpdate.setOnClickListener(v -> updateRecord());

        // ── 7. Delete button — confirmation dialog ────────────────────────────
        btnDelete.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Delete Record")
                        .setMessage("Are you sure you want to delete this record? This cannot be undone.")
                        .setPositiveButton("Delete", (dialog, which) -> deleteRecord())
                        .setNegativeButton("Cancel", null)
                        .show()
        );
    }

    // ── Load data from DB into all UI fields ──────────────────────────────────
    private void loadRecordData(int id) {
        Cursor cursor = myDb.getDataById(id);
        if (cursor.moveToFirst()) {
            String month    = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_2));
            double units    = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_3));
            int rebate      = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_4));
            double total    = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_5));
            double finalCost = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_6));
            // YEAR column — fall back to current year for old records without it
            int yearColIndex = cursor.getColumnIndex(DatabaseHelper.COL_7);
            int year = (yearColIndex != -1 && !cursor.isNull(yearColIndex))
                    ? cursor.getInt(yearColIndex)
                    : Calendar.getInstance().get(Calendar.YEAR);

            // Set Spinner
            ArrayAdapter<CharSequence> myAdap =
                    (ArrayAdapter<CharSequence>) detailSpinnerMonth.getAdapter();
            detailSpinnerMonth.setSelection(myAdap.getPosition(month));

            // Set fields
            detailEtUnits.setText(String.valueOf(units));
            detailEtYear.setText(String.valueOf(year));
            detailSeekBarRebate.setProgress(rebate);
            detailTvRebateLabel.setText(getString(R.string.rebate_percentage, rebate));
            detailTvTotal.setText(String.format(Locale.getDefault(), "RM %.2f", total));
            detailTvFinal.setText(String.format(Locale.getDefault(), "RM %.2f", finalCost));
        }
        cursor.close();
    }

    // ── Recalculate and update the record ─────────────────────────────────────
    private void updateRecord() {
        String unitStr = detailEtUnits.getText().toString();
        if (unitStr.isEmpty()) {
            detailEtUnits.setError("Please enter electricity units");
            return;
        }
        double units;
        try {
            units = Double.parseDouble(unitStr);
        } catch (NumberFormatException e) {
            detailEtUnits.setError("Invalid number format");
            return;
        }
        if (units < 1 || units > 1000) {
            detailEtUnits.setError("Units must be between 1 and 1000");
            return;
        }

        String yearStr = detailEtYear.getText().toString();
        if (yearStr.isEmpty()) {
            detailEtYear.setError("Please enter a year");
            return;
        }
        int year;
        try {
            year = Integer.parseInt(yearStr);
            if (year < 2000 || year > 2099) {
                detailEtYear.setError("Enter a valid year (2000–2099)");
                return;
            }
        } catch (NumberFormatException e) {
            detailEtYear.setError("Invalid year");
            return;
        }

        // Recalculate using TNB Tariff B block rates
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

        int rebatePercentage = detailSeekBarRebate.getProgress();
        double finalCost     = totalCharges * (1 - rebatePercentage / 100.0);
        String selectedMonth = detailSpinnerMonth.getSelectedItem().toString();

        // Update result TextViews live
        detailTvTotal.setText(String.format(Locale.getDefault(), "RM %.2f", totalCharges));
        detailTvFinal.setText(String.format(Locale.getDefault(), "RM %.2f", finalCost));

        boolean isUpdated = myDb.updateData(String.valueOf(recordId),
                selectedMonth, year, units, rebatePercentage, totalCharges, finalCost);

        if (isUpdated) {
            Toast.makeText(this, "Record Updated Successfully!", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Error updating record", Toast.LENGTH_SHORT).show();
        }
    }

    // ── Delete this record ────────────────────────────────────────────────────
    private void deleteRecord() {
        int deletedRows = myDb.deleteData(String.valueOf(recordId));
        if (deletedRows > 0) {
            Toast.makeText(this, "Record Deleted", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Error deleting record", Toast.LENGTH_SHORT).show();
        }
    }

    // ── Save calculated result text across rotation ───────────────────────────
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_TOTAL, detailTvTotal.getText().toString());
        outState.putString(KEY_FINAL, detailTvFinal.getText().toString());
    }
}