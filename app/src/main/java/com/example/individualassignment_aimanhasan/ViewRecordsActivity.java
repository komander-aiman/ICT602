package com.example.individualassignment_aimanhasan;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

public class ViewRecordsActivity extends AppCompatActivity {

    DatabaseHelper myDb;
    ListView listViewRecords;
    TextView tvEmptyState;
    CardView cardAnalytics;
    TextView tvAnalyticsTitle;
    TextView tvTotalSpent;
    TextView tvRecordCount;
    TextView tvAvgMonthly;
    Spinner spinnerYearFilter;

    List<RecordAdapter.RecordItem> recordItems;
    ArrayList<Integer> listIds;
    List<String> yearOptions;
    ArrayAdapter<String> spinnerAdapter;
    boolean isFirstLoad = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_view_records);

        myDb             = new DatabaseHelper(this);
        listViewRecords  = findViewById(R.id.listViewRecords);
        tvEmptyState     = findViewById(R.id.tvEmptyState);
        cardAnalytics    = findViewById(R.id.cardAnalytics);
        tvAnalyticsTitle = findViewById(R.id.tvAnalyticsTitle);
        tvTotalSpent     = findViewById(R.id.tvTotalSpent);
        tvRecordCount    = findViewById(R.id.tvRecordCount);
        tvAvgMonthly     = findViewById(R.id.tvAvgMonthly);

        recordItems = new ArrayList<>();
        listIds     = new ArrayList<>();

        spinnerYearFilter = findViewById(R.id.spinnerYearFilter);
        yearOptions       = new ArrayList<>();
        spinnerAdapter    = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, yearOptions);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYearFilter.setAdapter(spinnerAdapter);

        spinnerYearFilter.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Ignore the very first automated callback since onResume handles initial load
                if (isFirstLoad) return;
                
                String selected = yearOptions.get(position);
                if (selected.equals("All Years")) {
                    viewData(-1);
                } else {
                    viewData(Integer.parseInt(selected));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        listViewRecords.setOnItemClickListener((parent, view, position, id) -> {
            int clickedDbId = listIds.get(position);
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra("RECORD_ID", clickedDbId);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSpinnerOptions();
    }

    private void refreshSpinnerOptions() {
        List<Integer> dbYears = myDb.getDistinctYears();
        yearOptions.clear();
        yearOptions.add("All Years");
        for (Integer y : dbYears) {
            yearOptions.add(String.valueOf(y));
        }
        spinnerAdapter.notifyDataSetChanged();

        int currentSelection = spinnerYearFilter.getSelectedItemPosition();
        String selectedYearStr = (currentSelection >= 0 && currentSelection < yearOptions.size()) 
                ? yearOptions.get(currentSelection) : "All Years";
        
        if (isFirstLoad) {
            int currentYear = Calendar.getInstance().get(Calendar.YEAR);
            String currentYearStr = String.valueOf(currentYear);
            if (yearOptions.contains(currentYearStr)) {
                int pos = yearOptions.indexOf(currentYearStr);
                spinnerYearFilter.setSelection(pos);
                selectedYearStr = currentYearStr;
            }
            isFirstLoad = false;
        } else {
            if (!yearOptions.contains(selectedYearStr)) {
                selectedYearStr = "All Years";
                spinnerYearFilter.setSelection(0);
            } else {
                spinnerYearFilter.setSelection(yearOptions.indexOf(selectedYearStr));
            }
        }
        
        if (selectedYearStr.equals("All Years")) {
            viewData(-1);
        } else {
            viewData(Integer.parseInt(selectedYearStr));
        }
    }

    private void viewData(int filterYear) {
        recordItems.clear();
        listIds.clear();

        Cursor cursor;
        if (filterYear == -1) {
            cursor = myDb.getAllData();
        } else {
            cursor = myDb.getDataByYear(filterYear);
        }

        if (cursor.getCount() == 0) {
            // Empty state
            tvEmptyState.setVisibility(View.VISIBLE);
            listViewRecords.setVisibility(View.GONE);
            cardAnalytics.setVisibility(View.GONE);
            cursor.close();
            return;
        }

        tvEmptyState.setVisibility(View.GONE);
        listViewRecords.setVisibility(View.VISIBLE);
        cardAnalytics.setVisibility(View.VISIBLE);

        int currentYear = Calendar.getInstance().get(Calendar.YEAR);

        while (cursor.moveToNext()) {
            int dbId           = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_1));
            String month       = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_2));
            double totalCharges = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_5));
            int rebate         = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_4));
            double finalCost   = cursor.getDouble(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_6));

            // Safe year read — fall back to current year for old records
            int yearColIndex = cursor.getColumnIndex(DatabaseHelper.COL_7);
            int year = (yearColIndex != -1 && !cursor.isNull(yearColIndex))
                    ? cursor.getInt(yearColIndex)
                    : currentYear;

            listIds.add(dbId);
            recordItems.add(new RecordAdapter.RecordItem(
                    dbId, month, year, totalCharges, rebate, finalCost));
        }
        cursor.close();

        RecordAdapter adapter = new RecordAdapter(this, recordItems);
        listViewRecords.setAdapter(adapter);

        // ── Populate analytics card ──────────────────────────
        double totalSpent;
        double avgMonthly;
        int count;
        String title;

        if (filterYear == -1) {
            totalSpent = myDb.getTotalSpentAllTime();
            avgMonthly = myDb.getMonthlyAverageAllTime();
            count      = myDb.getRecordCountAllTime();
            title      = "📊 Summary — All Years";
        } else {
            totalSpent = myDb.getTotalSpent(filterYear);
            avgMonthly = myDb.getMonthlyAverage(filterYear);
            count      = myDb.getRecordCount(filterYear);
            title      = "📊 Summary — " + filterYear;
        }

        tvAnalyticsTitle.setText(title);
        tvTotalSpent.setText(String.format(Locale.getDefault(), "RM %.2f", totalSpent));
        tvRecordCount.setText(String.valueOf(count));
        tvAvgMonthly.setText(String.format(Locale.getDefault(), "RM %.2f", avgMonthly));
    }
}
