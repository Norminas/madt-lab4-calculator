package com.example.calculator;

import androidx.lifecycle.ViewModel;

/** State is kept for the life of this screen, including configuration changes. */
public class CalculatorViewModel extends ViewModel {
    enum Panel { NONE, HISTORY, MEMORY }

    final Calculator calculator = new Calculator();
    Panel panel = Panel.NONE;
    boolean expanded;
}
