package com.example.agrosmartapp;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.TextView;

import androidx.annotation.Nullable;

public class month_year_picker extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_month_year_picker);

        NumberPicker yearPicker = findViewById(R.id.year_picker);
        NumberPicker monthPicker = findViewById(R.id.month_picker);

        // Range of NumberPicker values
        yearPicker.setMinValue(2000);
        yearPicker.setMaxValue(2099);
        yearPicker.setWrapSelectorWheel(true);

        monthPicker.setMinValue(0);
        monthPicker.setMaxValue(11);
        monthPicker.setWrapSelectorWheel(true);

        // monthPicker content
        String[] months = {"January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
        monthPicker.setDisplayedValues(months);


        // Call method to add background color to the number “0"
        highlightCurrentValue(yearPicker); // Highlight "2000" in yearPicker
        highlightCurrentValue(monthPicker); // Highlight “January” in monthPicker
    }

    private void highlightCurrentValue(NumberPicker picker) {
        picker.setOnValueChangedListener((numberPicker, oldVal, newVal) -> {
            // Iterate through all child views
            for (int i = 0; i < picker.getChildCount(); i++) {
                View child = picker.getChildAt(i);
                if (child instanceof EditText) {
                    EditText editText = (EditText) child;
                    if ((picker.getId() == R.id.year_picker && newVal == 2000) ||
                            (picker.getId() == R.id.month_picker && newVal == 0)) {
                        editText.setBackgroundColor(Color.parseColor("#EFF5F5")); // Setting the highlighting background
                    } else {
                        editText.setBackgroundColor(Color.TRANSPARENT);
                    }
                }
            }
        });
    }
}