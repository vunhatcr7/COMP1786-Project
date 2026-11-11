package com.example.comp1786.bmi;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.Editable;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.Locale;

public class MainActivity extends Activity {
    private EditText weight, height;
    private Spinner weightUnit, heightUnit;
    private TextView result;
    private LinearLayout form;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(form);
        scroll.setOnApplyWindowInsetsListener((v, insets) -> {
            form.setPadding(dp(24) + insets.getSystemWindowInsetLeft(),
                    dp(24) + insets.getSystemWindowInsetTop(),
                    dp(24) + insets.getSystemWindowInsetRight(),
                    dp(24) + insets.getSystemWindowInsetBottom());
            return insets;
        });
        setContentView(scroll);
        label("BMI Calculator", 30);
        label("For adults aged 20 and over", 16);
        weight = input("Weight", 101);
        weightUnit = units("Weight unit", 102, "kg", "lb");
        height = input("Height", 103);
        heightUnit = units("Height unit", 104, "cm", "in");
        Button button = new Button(this);
        button.setText("Calculate BMI");
        form.addView(button);
        result = label("", 24);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        button.setOnClickListener(v -> calculate());
    }

    private TextView label(String text, int size) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextSize(size);
        label.setPadding(0, dp(8), 0, dp(8));
        form.addView(label);
        return label;
    }

    private EditText input(String name, int id) {
        label(name, 16).setLabelFor(id);
        EditText field = new EditText(this);
        field.setId(id);
        field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        field.setSingleLine(true);
        field.setHint("Enter " + name.toLowerCase(Locale.ROOT));
        field.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (result != null) result.setText("");
            }
            public void afterTextChanged(Editable s) {}
        });
        form.addView(field);
        return field;
    }

    private Spinner units(String name, int id, String metric, String imperial) {
        label(name, 14).setLabelFor(id);
        Spinner spinner = new Spinner(this);
        spinner.setId(id);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, new String[]{metric, imperial});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setMinimumHeight(dp(48));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (result != null) result.setText("");
            }
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        form.addView(spinner);
        return spinner;
    }

    private void calculate() {
        result.setText("");
        double kg = Bmi.weightKg(number(weight), weightUnit.getSelectedItemPosition() == 1);
        double metres = Bmi.heightMetres(number(height), heightUnit.getSelectedItemPosition() == 1);
        boolean validWeight = kg >= 20 && kg <= 500;
        boolean validHeight = metres >= 0.8 && metres <= 2.75;
        weight.setError(validWeight ? null : "Enter a weight equivalent to 20–500 kg.");
        height.setError(validHeight ? null : "Enter a height equivalent to 80–275 cm.");
        if (!validWeight || !validHeight) {
            (validWeight ? height : weight).requestFocus();
            return;
        }
        double bmi = Bmi.calculate(kg, metres);
        int category = Bmi.category(bmi);
        String[] categories = {"Underweight", "Healthy weight", "Overweight", "Obesity"};
        int[] colours = {0xFF224E82, 0xFF16623A, 0xFF884500, 0xFF9B253C};
        result.setTextColor(colours[category]);
        result.setText(String.format(Locale.getDefault(), "BMI %.2f kg/m²%n%s", bmi,
                categories[category]));
    }

    private double number(EditText field) {
        try {
            return Double.parseDouble(field.getText().toString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
