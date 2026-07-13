package com.example.calculator

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import net.objecthunter.exp4j.ExpressionBuilder
import net.objecthunter.exp4j.function.Function
import java.text.DecimalFormat

class MainActivity : AppCompatActivity() {

    private lateinit var tvExpression: TextView
    private lateinit var tvResult: TextView
    private var lastNumeric: Boolean = false
    private var stateError: Boolean = false
    private var lastDot: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvExpression = findViewById(R.id.tvExpression)
        tvResult = findViewById(R.id.tvResult)

        setNumericOnClickListener()
        setOperatorOnClickListener()
        setScientificOnClickListener()

        findViewById<Button>(R.id.btnClear).setOnClickListener {
            tvExpression.text = ""
            tvResult.text = "0"
            lastNumeric = false
            stateError = false
            lastDot = false
        }

        findViewById<Button>(R.id.btnBackspace).setOnClickListener {
            val text = tvExpression.text.toString()
            if (text.isNotEmpty()) {
                tvExpression.text = text.substring(0, text.length - 1)
                val newText = tvExpression.text.toString()
                lastNumeric = newText.isNotEmpty() && (newText.last().isDigit() || newText.last() == ')' || newText.last() == 'π' || newText.last() == 'e' || newText.last() == '!')
                lastDot = newText.contains(".") // Simplified check
                try {
                    onEqual()
                } catch (e: Exception) {
                    tvResult.text = ""
                }
            }
            if (tvExpression.text.isEmpty()) {
                tvResult.text = "0"
            }
        }

        findViewById<Button>(R.id.btnEqual).setOnClickListener {
            onEqual()
            if (!stateError && tvResult.text != "Error") {
                tvExpression.text = tvResult.text
                lastNumeric = true
                lastDot = tvExpression.text.contains(".")
            }
        }
    }

    private fun setNumericOnClickListener() {
        val buttons = listOf(
            R.id.btn0, R.id.btn1, R.id.btn2, R.id.btn3, R.id.btn4,
            R.id.btn5, R.id.btn6, R.id.btn7, R.id.btn8, R.id.btn9, R.id.btnDot
        )
        val listener = { v: android.view.View ->
            val button = v as Button
            val text = button.text.toString()
            if (stateError) {
                tvExpression.text = text
                stateError = false
            } else {
                if (button.id == R.id.btnDot) {
                    if (!lastDot) {
                        tvExpression.append(text)
                        lastDot = true
                        lastNumeric = false
                    }
                } else {
                    tvExpression.append(text)
                    lastNumeric = true
                }
            }
            onEqual()
        }
        buttons.forEach { findViewById<Button>(it).setOnClickListener(listener) }
    }

    private fun setOperatorOnClickListener() {
        val buttons = listOf(
            R.id.btnAdd, R.id.btnMinus, R.id.btnMultiply, R.id.btnDivide, R.id.btnPercent
        )
        val listener = { v: android.view.View ->
            val button = v as Button
            if ((lastNumeric || tvExpression.text.toString().endsWith(")") || tvExpression.text.toString().endsWith("!")) && !stateError) {
                val op = when (button.id) {
                    R.id.btnAdd -> "+"
                    R.id.btnMinus -> "-"
                    R.id.btnMultiply -> "×"
                    R.id.btnDivide -> "÷"
                    R.id.btnPercent -> "%"
                    else -> ""
                }
                tvExpression.append(op)
                lastNumeric = false
                lastDot = false
            }
        }
        buttons.forEach { findViewById<Button>(it).setOnClickListener(listener) }
    }

    private fun setScientificOnClickListener() {
        findViewById<Button>(R.id.btnSin).setOnClickListener { appendFunction("sin(") }
        findViewById<Button>(R.id.btnCos).setOnClickListener { appendFunction("cos(") }
        findViewById<Button>(R.id.btnTan).setOnClickListener { appendFunction("tan(") }
        findViewById<Button>(R.id.btnLog).setOnClickListener { appendFunction("log10(") }
        findViewById<Button>(R.id.btnLn).setOnClickListener { appendFunction("log(") }
        findViewById<Button>(R.id.btnSqrt).setOnClickListener { appendFunction("sqrt(") }
        findViewById<Button>(R.id.btnPi).setOnClickListener { 
            if (lastNumeric || tvExpression.text.endsWith(")")) tvExpression.append("×")
            tvExpression.append("π")
            lastNumeric = true
            onEqual()
        }
        findViewById<Button>(R.id.btnE).setOnClickListener {
            if (lastNumeric || tvExpression.text.endsWith(")")) tvExpression.append("×")
            tvExpression.append("e")
            lastNumeric = true
            onEqual()
        }
        findViewById<Button>(R.id.btnPower).setOnClickListener {
            if (lastNumeric || tvExpression.text.endsWith(")") || tvExpression.text.endsWith("!")) {
                tvExpression.append("^")
                lastNumeric = false
                onEqual()
            }
        }
        findViewById<Button>(R.id.btnFactorial).setOnClickListener {
            if (lastNumeric || tvExpression.text.endsWith(")")) {
                tvExpression.append("!")
                lastNumeric = true
                onEqual()
            }
        }
        findViewById<Button>(R.id.btnBrackets).setOnClickListener {
            val text = tvExpression.text.toString()
            val openBrackets = text.count { it == '(' }
            val closeBrackets = text.count { it == ')' }
            
            if (lastNumeric || text.endsWith(")") || text.endsWith("!")) {
                if (openBrackets > closeBrackets) {
                    tvExpression.append(")")
                    lastNumeric = true
                } else {
                    tvExpression.append("×(")
                    lastNumeric = false
                }
            } else {
                tvExpression.append("(")
                lastNumeric = false
            }
            onEqual()
        }
    }

    private fun appendFunction(func: String) {
        if (lastNumeric || tvExpression.text.endsWith(")") || tvExpression.text.endsWith("!")) {
            tvExpression.append("×")
        }
        tvExpression.append(func)
        lastNumeric = false
        stateError = false
    }

    private fun onEqual() {
        val txt = tvExpression.text.toString()
        if (txt.isEmpty()) return

        var expressionStr = txt
            .replace("×", "*")
            .replace("÷", "/")
            .replace("π", "PI")
            .replace("e", "e")
            .replace("%", "/100")
        
        // Handle Factorial manually as exp4j doesn't support '!'
        // We'll replace x! with fact(x)
        val factorialRegex = "(\\d+(\\.\\d+)?|PI|e|\\([^()]*\\))!".toRegex()
        while (expressionStr.contains(factorialRegex)) {
            expressionStr = expressionStr.replace(factorialRegex, "fact($1)")
        }
        
        // Handle implicit multiplication
        expressionStr = expressionStr.replace("(\\d)(PI|e|\\()".toRegex(), "$1*$2")
        expressionStr = expressionStr.replace("(PI|e|\\))(\\d|PI|e|\\()".toRegex(), "$1*$2")

        val openBrackets = expressionStr.count { it == '(' }
        val closeBrackets = expressionStr.count { it == ')' }
        repeat(openBrackets - closeBrackets) {
            expressionStr += ")"
        }

        try {
            val factorialFunc = object : Function("fact", 1) {
                override fun apply(vararg args: Double): Double {
                    val arg = args[0]
                    if (arg < 0 || arg > 170) return Double.NaN // Factorial limit for Double
                    var result = 1.0
                    for (i in 1..arg.toInt()) {
                        result *= i
                    }
                    return result
                }
            }

            val expression = ExpressionBuilder(expressionStr)
                .functions(factorialFunc)
                .build()
            val result = expression.evaluate()
            
            if (result.isNaN()) {
                tvResult.text = "Error"
            } else {
                tvResult.text = DecimalFormat("0.##########").format(result)
            }
            stateError = false
        } catch (ex: Exception) {
            // tvResult.text = "Error"
        }
    }
}
