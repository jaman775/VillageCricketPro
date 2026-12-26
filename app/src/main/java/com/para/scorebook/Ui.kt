package com.para.scorebook

import android.app.AlertDialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView

val INK = Color.parseColor("#1F2A5C")
val BALL = Color.parseColor("#B3263E")
val PAPER = Color.parseColor("#EEF0F6")
val MUTED = Color.parseColor("#676D85")

const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT

fun Context.dp(v: Int) = (v * resources.displayMetrics.density).toInt()

val INK_DEEP = Color.parseColor("#141C40")
val TINT = Color.parseColor("#E4E7F2")
val LINE = Color.parseColor("#D5D9E8")
val ON_INK_MUTED = Color.parseColor("#BCC3E3")

fun Context.shape(color: Int, radius: Int = 12, stroke: Int? = null) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
    if (stroke != null) setStroke(dp(1), stroke)
}

/** A shape that ripples when touched. */
fun Context.pressable(color: Int, radius: Int = 12, stroke: Int? = null) = RippleDrawable(
    ColorStateList.valueOf(Color.parseColor("#33808AC0")), shape(color, radius, stroke), null,
)

/** Background and text colors that follow the checked state, for chips and segments. */
fun Context.toggle(box: CompoundButton, checkedColor: Int) {
    box.buttonDrawable = null
    box.gravity = Gravity.CENTER
    box.minHeight = dp(44)
    box.textSize = 14f
    box.background = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_checked), shape(checkedColor, 10))
        addState(intArrayOf(), shape(Color.WHITE, 10, LINE))
    }
    box.setTextColor(
        ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(Color.WHITE, INK),
        )
    )
}

fun Context.text(value: String, size: Float = 16f, color: Int = INK, bold: Boolean = false) =
    TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(2), 0, dp(2))
    }

fun Context.column(vararg views: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    views.forEach { addView(it) }
}

/** Equal-width cells in one line. */
fun Context.row(vararg views: View) = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    views.forEach {
        addView(it, LinearLayout.LayoutParams(0, WRAP, 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
    }
}

/** A scorebook line: a wide name column followed by narrow figures. */
fun Context.tableRow(cells: List<String>, header: Boolean = false, nameWeight: Float = 3f) = LinearLayout(this).apply {
    orientation = LinearLayout.HORIZONTAL
    setPadding(0, dp(4), 0, dp(4))
    cells.forEachIndexed { i, c ->
        val t = text(c, if (header) 12f else 15f, if (header) MUTED else INK)
        if (i > 0) t.gravity = Gravity.END
        addView(t, LinearLayout.LayoutParams(0, WRAP, if (i == 0) nameWeight else 1f))
    }
}

fun Context.card(vararg views: View) = column(*views).apply {
    background = shape(Color.WHITE, 16)
    elevation = dp(1).toFloat()
    setPadding(dp(16), dp(14), dp(16), dp(14))
    layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { setMargins(0, 0, 0, dp(12)) }
}

fun Context.button(label: String, primary: Boolean = false, action: () -> Unit) = Button(this).apply {
    text = label
    isAllCaps = false
    textSize = 15f
    setTextColor(if (primary) Color.WHITE else INK)
    typeface = Typeface.DEFAULT_BOLD
    background = pressable(if (primary) BALL else TINT, 12)
    minHeight = dp(50)
    minimumHeight = dp(50)
    setPadding(dp(6), dp(6), dp(6), dp(6))
    stateListAnimator = null
    setOnClickListener { action() }
    layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { setMargins(0, dp(4), 0, dp(4)) }
}

fun Context.input(hint: String, value: String = "", suggestions: List<String> = emptyList()) =
    AutoCompleteTextView(this).apply {
        this.hint = hint
        setSingleLine()
        textSize = 16f
        setTextColor(INK)
        setHintTextColor(MUTED)
        field(this)
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
        setText(value)
        threshold = 0
        setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, suggestions))
        setOnClickListener { if (suggestions.isNotEmpty()) showDropDown() }
    }

private fun Context.field(box: EditText) {
    box.background = shape(Color.WHITE, 10, LINE)
    box.setPadding(dp(14), dp(12), dp(14), dp(12))
    box.layoutParams = LinearLayout.LayoutParams(MATCH, WRAP).apply { setMargins(0, dp(4), 0, dp(8)) }
}

fun Context.number(value: Int) = EditText(this).apply {
    field(this)
    inputType = InputType.TYPE_CLASS_NUMBER
    setSingleLine()
    setText(value.toString())
}

val EditText.value get() = text.toString().trim()

fun Context.check(label: String, on: Boolean = false) = CheckBox(this).apply {
    text = label
    isChecked = on
}

/** Radio buttons whose ids are their positions; [picked] reads the chosen one. */
fun Context.choices(labels: List<String>, selected: Int = 0) = RadioGroup(this).apply {
    orientation = LinearLayout.HORIZONTAL
    labels.forEachIndexed { i, label ->
        val segment = RadioButton(context).apply { id = i + 1; text = label }
        toggle(segment, INK)
        addView(segment, RadioGroup.LayoutParams(0, WRAP, 1f).apply { setMargins(dp(3), dp(4), dp(3), dp(8)) })
    }
    check(selected + 1)
}

val RadioGroup.picked get() = checkedRadioButtonId - 1

fun Context.spinner(items: List<String>) = Spinner(this).apply {
    adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, items)
    minimumHeight = dp(48)
}

/** OK stays open until [onOk] returns null; a returned string is shown as the error. */
fun Context.form(title: String, body: View, onOk: () -> String?) {
    val error = text("", 14f, BALL)
    body.setPadding(dp(4), dp(4), dp(4), dp(4))
    val scroll = ScrollView(this)
    scroll.addView(column(body, error).apply { setPadding(dp(18), dp(8), dp(18), 0) })
    val dialog = AlertDialog.Builder(this)
        .setTitle(title)
        .setView(scroll)
        .setPositiveButton("ঠিক আছে", null)
        .setNegativeButton("বাতিল", null)
        .create()
    dialog.show()
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
        val problem = onOk()
        if (problem == null) dialog.dismiss() else error.text = problem
    }
}

fun Context.confirm(message: String, onYes: () -> Unit) {
    AlertDialog.Builder(this).setMessage(message)
        .setPositiveButton("হ্যাঁ") { _, _ -> onYes() }
        .setNegativeButton("না", null)
        .show()
}

fun Context.info(title: String, body: View) {
    body.setPadding(dp(20), dp(8), dp(20), dp(8))
    val scroll = ScrollView(this)
    scroll.addView(body)
    AlertDialog.Builder(this).setTitle(title).setView(scroll).setPositiveButton("বন্ধ করুন", null).show()
}
