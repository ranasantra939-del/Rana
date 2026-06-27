package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CalculationEntity
import com.example.data.CalculationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlin.math.abs

class CalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: CalculationRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = CalculationRepository(database.calculationDao())
    }

    // Exposed States
    private val _expression = MutableStateFlow("")
    val expression: StateFlow<String> = _expression.asStateFlow()

    private val _cursorPosition = MutableStateFlow(0)
    val cursorPosition: StateFlow<Int> = _cursorPosition.asStateFlow()

    private val _isRadians = MutableStateFlow(false)
    val isRadians: StateFlow<Boolean> = _isRadians.asStateFlow()

    private val _liveResult = MutableStateFlow("")
    val liveResult: StateFlow<String> = _liveResult.asStateFlow()

    private val _showScientific = MutableStateFlow(false)
    val showScientific: StateFlow<Boolean> = _showScientific.asStateFlow()

    val history: StateFlow<List<CalculationEntity>> = repository.allCalculations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Continuous live evaluation of calculations as the user types (Instant & Ultra Fast!)
        viewModelScope.launch {
            combine(_expression, _isRadians) { expr, rad -> Pair(expr, rad) }
                .collect { (expr, rad) ->
                    val trimmed = expr.trim()
                    if (trimmed.isEmpty()) {
                        _liveResult.value = ""
                        return@collect
                    }

                    // If it is already just a clean number, no need to show preview
                    if (trimmed.toDoubleOrNull() != null) {
                        _liveResult.value = ""
                        return@collect
                    }

                    try {
                        // Check if it's potentially complete (doesn't end with operator)
                        val lastChar = trimmed.last()
                        if (lastChar in setOf('+', '-', '*', '/', '×', '÷', '^', '(')) {
                            // Incomplete expression, don't show live result
                            _liveResult.value = ""
                            return@collect
                        }

                        val res = ExpressionEvaluator(rad).evaluate(trimmed)
                        _liveResult.value = formatResult(res)
                    } catch (e: Exception) {
                        // Incomplete or invalid syntax, suppress error in live preview
                        _liveResult.value = ""
                    }
                }
        }
    }

    fun setCursorPosition(pos: Int) {
        _cursorPosition.value = pos
    }

    fun toggleScientific() {
        _showScientific.value = !_showScientific.value
    }

    fun toggleAngleUnit() {
        _isRadians.value = !_isRadians.value
    }

    fun handleInput(input: String) {
        if (input == "=") {
            evaluateAndSave()
            return
        }

        val cursor = _cursorPosition.value
        val current = _expression.value

        val (newExpr, newCursor) = when (input) {
            "AC" -> {
                _liveResult.value = ""
                "" to 0
            }
            "⌫" -> {
                if (current.isEmpty()) {
                    "" to 0
                } else if (cursor <= 0 || cursor > current.length) {
                    val drop = current.dropLast(1)
                    drop to drop.length
                } else {
                    val deleted = current.substring(0, cursor - 1) + current.substring(cursor)
                    deleted to (cursor - 1)
                }
            }
            "+/-" -> {
                // Negate or toggle sign of expression or current term
                if (current.isEmpty()) {
                    "-" to 1
                } else if (current.startsWith("-")) {
                    current.substring(1) to maxOf(0, cursor - 1)
                } else {
                    "-$current" to (cursor + 1)
                }
            }
            else -> {
                // Standard character or function insertion
                val textToInsert = when (input) {
                    "sin" -> "sin("
                    "cos" -> "cos("
                    "tan" -> "tan("
                    "log" -> "log("
                    "ln" -> "ln("
                    "sqrt" -> "sqrt("
                    else -> input
                }

                val inserted = if (cursor in 0..current.length) {
                    current.substring(0, cursor) + textToInsert + current.substring(cursor)
                } else {
                    current + textToInsert
                }
                inserted to (cursor + textToInsert.length)
            }
        }

        _expression.value = newExpr
        _cursorPosition.value = newCursor
    }

    private fun evaluateAndSave() {
        val current = _expression.value.trim()
        if (current.isEmpty()) return

        try {
            val rawResult = ExpressionEvaluator(_isRadians.value).evaluate(current)
            val formatted = formatResult(rawResult)

            // Save to database asynchronously
            viewModelScope.launch(Dispatchers.IO) {
                repository.insert(
                    CalculationEntity(
                        expression = current,
                        result = formatted
                    )
                )
            }

            // Update expression to show the evaluated result
            _expression.value = formatted
            _cursorPosition.value = formatted.length
            _liveResult.value = ""
        } catch (e: Exception) {
            _liveResult.value = "Error"
        }
    }

    fun selectHistoryItem(entity: CalculationEntity) {
        _expression.value = entity.expression
        _cursorPosition.value = entity.expression.length
        _liveResult.value = ""
    }

    fun deleteHistoryItem(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAll()
        }
    }

    private fun formatResult(value: Double): String {
        if (value.isInfinite()) return "Infinity"
        if (value.isNaN()) return "NaN"

        // If it's an integer, format cleanly
        if (value % 1.0 == 0.0) {
            return String.format("%.0f", value)
        }

        val absVal = abs(value)
        return if (absVal >= 1e12 || (absVal < 1e-6 && absVal > 0.0)) {
            val formatter = java.text.DecimalFormat("0.######E0")
            formatter.format(value)
        } else {
            val formatter = java.text.DecimalFormat("#.##########")
            formatter.format(value)
        }
    }
}
