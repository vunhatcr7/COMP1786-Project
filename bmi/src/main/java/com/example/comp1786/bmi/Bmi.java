package com.example.comp1786.bmi;

final class Bmi {
    static double weightKg(double weight, boolean pounds) {
        return pounds ? weight * 0.45359237 : weight;
    }

    static double heightMetres(double height, boolean inches) {
        return inches ? height * 0.0254 : height / 100;
    }

    static double calculate(double kg, double metres) {
        return kg / (metres * metres);
    }

    // Adult BMI thresholds: https://www.cdc.gov/bmi/adult-calculator/bmi-categories.html
    static int category(double bmi) {
        if (bmi < 18.5) return 0;
        if (bmi < 25) return 1;
        if (bmi < 30) return 2;
        return 3;
    }
}
