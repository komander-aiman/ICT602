package com.example.individualassignment_aimanhasan;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import java.util.List;
import java.util.Locale;

public class RecordAdapter extends ArrayAdapter<RecordAdapter.RecordItem> {

    public static class RecordItem {
        public int    id;
        public String month;
        public int    year;
        public double totalCharges;
        public int    rebate;
        public double finalCost;

        public RecordItem(int id, String month, int year,
                          double totalCharges, int rebate, double finalCost) {
            this.id           = id;
            this.month        = month;
            this.year         = year;
            this.totalCharges = totalCharges;
            this.rebate       = rebate;
            this.finalCost    = finalCost;
        }
    }

    public RecordAdapter(Context context, List<RecordItem> items) {
        super(context, 0, items);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        RecordItem item = getItem(position);

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.list_item_record, parent, false);
        }

        TextView tvMonthAbbr = convertView.findViewById(R.id.tvItemMonthAbbr);
        TextView tvMonth     = convertView.findViewById(R.id.tvItemMonth);
        TextView tvTotal     = convertView.findViewById(R.id.tvItemTotalCharges);
        TextView tvRebate    = convertView.findViewById(R.id.tvItemRebate);
        TextView tvFinalCost = convertView.findViewById(R.id.tvItemFinalCost);

        if (item != null) {
            // 3-letter month abbreviation in the badge
            String abbr = item.month.length() >= 3
                    ? item.month.substring(0, 3).toUpperCase()
                    : item.month.toUpperCase();
            tvMonthAbbr.setText(abbr);

            // "January 2026" as the full label
            tvMonth.setText(item.month + " " + item.year);
            tvTotal.setText(String.format(Locale.getDefault(),
                    "Before rebate: RM %.2f", item.totalCharges));
            tvRebate.setText(String.format(Locale.getDefault(),
                    "Rebate applied: %d%%", item.rebate));
            tvFinalCost.setText(String.format(Locale.getDefault(),
                    "RM %.2f", item.finalCost));
        }

        return convertView;
    }
}
