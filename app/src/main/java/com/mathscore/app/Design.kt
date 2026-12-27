package com.mathscore.app

import android.app.Dialog
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** ডিজাইন সিস্টেম: রং, ৪-এর গুণিতকে ফাঁক, ১৪dp কোণা */
class Palette(val dark: Boolean) {
    val background = pick(0xFFF4F5F2, 0xFF000000)
    val surface = pick(0xFFFFFFFF, 0xFF1A1C1B)
    val fill = pick(0xFFE8EAE6, 0xFF2A2D2B)
    val ink = pick(0xFF10211A, 0xFFF2F4F1)
    val secondary = pick(0xFF66706B, 0xFF9AA39E)
    val line = pick(0xFFE0E3DE, 0xFF2E312F)
    val accent = pick(0xFF147A50, 0xFFBEF25C)
    val onAccent = pick(0xFFFFFFFF, 0xFF10211A)
    val red = pick(0xFFD93036, 0xFFFF6961)
    val amber = pick(0xFFB86E00, 0xFFFFB84D)
    private fun pick(light: Long, night: Long) = (if (dark) night else light).toInt()
}

const val WHITE = -1

fun MainActivity.dp(v: Int) = (v * resources.displayMetrics.density).toInt()
fun MainActivity.column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

fun MainActivity.shape(color: Int, radius: Int = 14, border: Int = 0) = GradientDrawable().apply {
    setColor(color)
    cornerRadius = dp(radius).toFloat()
    if (border != 0) setStroke(dp(1), border)
}

/** চাপ দিলে হালকা সাড়া */
fun MainActivity.touchable(content: GradientDrawable?) =
    RippleDrawable(ColorStateList.valueOf(if (c.dark) 0x33FFFFFF else 0x1A000000), content, content ?: ColorDrawable(WHITE))

fun MainActivity.words(value: String, size: Float = 16f, color: Int = c.ink, strong: Boolean = false) = TextView(this).apply {
    text = value
    textSize = size
    setTextColor(color)
    typeface = Typeface.create(if (strong) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
    fontFeatureSettings = "tnum"
}

fun MainActivity.picture(res: Int, color: Int) = ImageView(this).apply {
    setImageResource(res)
    setColorFilter(color)
    scaleType = ImageView.ScaleType.FIT_CENTER
}

fun MainActivity.logo(size: Int) = ImageView(this).apply {
    setImageResource(R.drawable.logo_mark)
    setColorFilter(c.accent)
    contentDescription = "মাঠস্কোর লোগো"
    layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
}

fun MainActivity.hairline() = View(this).apply {
    setBackgroundColor(c.line)
    layoutParams = LinearLayout.LayoutParams(-1, maxOf(1, dp(1) / 2))
}

fun MainActivity.iconButton(res: Int, name: String, color: Int, onClick: () -> Unit): View {
    val v = picture(res, color)
    v.contentDescription = name
    v.setPadding(dp(11), dp(11), dp(11), dp(11))
    v.background = touchable(null)
    v.layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
    v.setOnClickListener { onClick() }
    return v
}

fun MainActivity.avatar(name: String, size: Int = 40): TextView {
    val tones = intArrayOf(0xFF2F6F5E.toInt(), 0xFF4A6275.toInt(), 0xFF7A5C49.toInt(), 0xFF66588A.toInt(), 0xFF8A4F5C.toInt(), 0xFF5F6F3A.toInt())
    val v = words(name.trim().take(1), size * .4f, WHITE, true)
    v.gravity = Gravity.CENTER
    v.background = shape(tones[Math.floorMod(name.hashCode(), tones.size)], size)
    v.layoutParams = LinearLayout.LayoutParams(dp(size), dp(size))
    return v
}

fun MainActivity.feature(icon: Int, head: String, detail: String): View {
    val row = LinearLayout(this)
    row.setPadding(0, dp(12), 0, dp(12))
    row.addView(picture(icon, c.accent), LinearLayout.LayoutParams(dp(32), dp(32)).apply { rightMargin = dp(16) })
    val info = column()
    info.addView(words(head, 17f, c.ink, true))
    info.addView(words(detail, 15f, c.secondary))
    row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
    return row
}

// ---------- পাতার অংশ ----------

fun MainActivity.caption(into: LinearLayout, value: String) {
    into.addView(words(value, 13f, c.secondary, true).apply { setPadding(dp(4), dp(18), dp(4), dp(7)) })
}

/** গোল কোণার একটি দল; ভেতরের সারিগুলোর মাঝে সরু রেখা */
fun MainActivity.group(into: LinearLayout, title: String? = null, fill: LinearLayout.() -> Unit): LinearLayout {
    if (title != null) caption(into, title)
    val box = column()
    box.background = shape(c.surface, 14, if (c.dark) 0 else c.line)
    box.clipToOutline = true
    box.fill()
    into.addView(box, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(10) })
    return box
}

fun MainActivity.entry(
    into: LinearLayout, title: String, detail: String? = null, value: String? = null, lead: View? = null,
    color: Int = c.ink, chevron: Boolean = false, onHold: (() -> Unit)? = null, onClick: (() -> Unit)? = null,
) {
    if (into.childCount > 0) into.addView(hairline().apply { (layoutParams as LinearLayout.LayoutParams).marginStart = dp(16) })
    val row = LinearLayout(this)
    row.gravity = Gravity.CENTER_VERTICAL
    row.minimumHeight = dp(52)
    row.setPadding(dp(16), dp(9), dp(12), dp(9))
    if (lead != null) {
        row.addView(lead)
        (lead.layoutParams as LinearLayout.LayoutParams).rightMargin = dp(12)
    }
    val info = column()
    info.addView(words(title, 16f, color))
    if (detail != null) info.addView(words(detail, 13f, c.secondary))
    row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
    if (value != null) row.addView(words(value, 16f, c.secondary).apply { setPadding(dp(8), 0, dp(4), 0) })
    if (chevron) row.addView(picture(R.drawable.ic_chevron, c.secondary), LinearLayout.LayoutParams(dp(14), dp(14)))
    if (onClick != null) {
        row.background = touchable(null)
        row.setOnClickListener { onClick() }
    }
    if (onHold != null) row.setOnLongClickListener { onHold(); true }
    into.addView(row)
}

private fun MainActivity.pill(into: LinearLayout, label: String, back: Int, front: Int, onClick: () -> Unit): TextView {
    val b = words(label, 16f, front, true)
    b.gravity = Gravity.CENTER
    b.minHeight = dp(50)
    b.setPadding(dp(16), dp(8), dp(16), dp(8))
    b.background = touchable(shape(back, 14))
    b.setOnClickListener { onClick() }
    into.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6); bottomMargin = dp(6) })
    return b
}

fun MainActivity.primaryButton(into: LinearLayout, label: String, onClick: () -> Unit) = pill(into, label, c.accent, c.onAccent, onClick)
fun MainActivity.plainButton(into: LinearLayout, label: String, color: Int = c.accent, onClick: () -> Unit) = pill(into, label, c.fill, color, onClick)

/** iOS ধাঁচের ভাগ করা নিয়ন্ত্রণ */
fun MainActivity.segmented(into: LinearLayout, options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val bar = LinearLayout(this)
    bar.background = shape(c.fill, 11)
    bar.setPadding(dp(3), dp(3), dp(3), dp(3))
    options.forEachIndexed { i, name ->
        val item = words(name, 13f, c.ink, i == selected)
        item.gravity = Gravity.CENTER
        item.maxLines = 1
        if (i == selected) item.background = shape(if (c.dark) 0xFF565B58.toInt() else c.surface, 9)
        item.setOnClickListener { onPick(i) }
        bar.addView(item, LinearLayout.LayoutParams(0, dp(34), 1f))
    }
    into.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4); bottomMargin = dp(10) })
}

/** চালু-বন্ধ করা যায় এমন ছোট বোতামের সারি */
fun MainActivity.chips(into: LinearLayout, options: List<String>, isOn: (Int) -> Boolean, onTap: (Int) -> Unit) {
    val bar = LinearLayout(this)
    options.forEachIndexed { i, name ->
        val on = isOn(i)
        val item = words(name, 14f, if (on) c.onAccent else c.ink, on)
        item.gravity = Gravity.CENTER
        item.maxLines = 1
        item.background = touchable(shape(if (on) c.accent else c.surface, 20, if (on) 0 else c.line))
        item.setOnClickListener { onTap(i) }
        bar.addView(item, LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
    }
    into.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
}

/** − সংখ্যা +  (পাতা আবার না এঁকেই বদলায়) */
fun MainActivity.stepper(into: LinearLayout, title: String, start: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    if (into.childCount > 0) into.addView(hairline())
    val row = LinearLayout(this)
    row.gravity = Gravity.CENTER_VERTICAL
    row.setPadding(dp(16), dp(4), dp(6), dp(4))
    row.addView(words(title), LinearLayout.LayoutParams(0, -2, 1f))
    var value = start
    val shown = words(bn(value), 18f, c.ink, true)
    shown.gravity = Gravity.CENTER
    fun change(by: Int) {
        value = (value + by).coerceIn(min, max)
        shown.text = bn(value)
        onChange(value)
    }
    row.addView(iconButton(R.drawable.ic_minus, "$title কমান", c.accent) { change(-1) })
    row.addView(shown, LinearLayout.LayoutParams(dp(44), -2))
    row.addView(iconButton(R.drawable.ic_plus, "$title বাড়ান", c.accent) { change(1) })
    into.addView(row)
}

fun MainActivity.input(into: LinearLayout, hintText: String, value: String, lines: Int = 1, onChange: (String) -> Unit): EditText {
    if (into.childCount > 0) into.addView(hairline())
    val field = EditText(this)
    field.hint = hintText
    field.setText(value)
    field.textSize = 16f
    field.setTextColor(c.ink)
    field.setHintTextColor(c.secondary)
    field.background = null
    field.setPadding(dp(16), dp(14), dp(16), dp(14))
    if (lines == 1) field.setSingleLine() else {
        field.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        field.minLines = lines
        field.gravity = Gravity.TOP
    }
    field.addTextChangedListener(object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) = onChange(s.toString())
    })
    into.addView(field, LinearLayout.LayoutParams(-1, -2))
    return field
}

fun MainActivity.empty(into: LinearLayout, art: Int, title: String, message: String) {
    val box = column()
    box.gravity = Gravity.CENTER_HORIZONTAL
    box.setPadding(dp(24), dp(36), dp(24), dp(20))
    box.addView(picture(art, c.accent), LinearLayout.LayoutParams(dp(130), dp(130)))
    box.addView(words(title, 20f, c.ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(6)) })
    box.addView(words(message, 15f, c.secondary).apply { gravity = Gravity.CENTER })
    into.addView(box)
}

/** প্রথম সারি শিরোনাম; onRow দিলে সারিতে চাপা যায় */
fun MainActivity.grid(into: LinearLayout, rows: List<List<String>>, title: String? = null, onRow: ((Int) -> Unit)? = null) {
    group(into, title) {
        setPadding(dp(14), dp(4), dp(14), dp(4))
        rows.forEachIndexed { i, cells ->
            if (i > 0) addView(hairline())
            val row = LinearLayout(context)
            row.gravity = Gravity.CENTER_VERTICAL
            row.minimumHeight = dp(if (i == 0) 32 else 44)
            cells.forEachIndexed { j, value ->
                val first = j == 0
                val color = if (i == 0) c.secondary else if (first && onRow != null) c.accent else c.ink
                val cell = words(value, if (i == 0) 12f else 14f, color, first && i > 0)
                cell.gravity = if (first) Gravity.START else Gravity.END
                row.addView(cell, LinearLayout.LayoutParams(0, -2, if (first) 2.8f else 1f))
            }
            if (onRow != null && i > 0) {
                row.background = touchable(null)
                row.setOnClickListener { onRow(i - 1) }
            }
            addView(row)
        }
    }
}

// ---------- নিচ থেকে ওঠা শিট ও বার্তা ----------
fun MainActivity.sheet(title: String, fill: LinearLayout.(Dialog) -> Unit): Dialog {
    val dialog = Dialog(this)
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
    val panel = column()
    panel.background = shape(c.background, 24)
    panel.setPadding(dp(16), dp(10), dp(16), dp(16))
    panel.addView(View(this).apply { background = shape(c.line, 3) }, LinearLayout.LayoutParams(dp(36), dp(5)).apply { gravity = Gravity.CENTER_HORIZONTAL })
    panel.addView(words(title, 18f, c.ink, true).apply { gravity = Gravity.CENTER; setPadding(0, dp(12), 0, dp(12)) })
    val body = column()
    body.fill(dialog)
    val scroll = ScrollView(this)
    scroll.addView(body)
    panel.addView(scroll, LinearLayout.LayoutParams(-1, -2))
    dialog.setContentView(panel)
    dialog.show()
    dialog.window?.let {
        it.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        it.setGravity(Gravity.BOTTOM)
        it.setLayout(minOf(resources.displayMetrics.widthPixels, dp(640)), ViewGroup.LayoutParams.WRAP_CONTENT)
    }
    return dialog
}

fun MainActivity.choose(title: String, options: List<String>, onPick: (Int) -> Unit) {
    sheet(title) { dialog ->
        group(this) {
            options.forEachIndexed { i, name -> entry(this, name) { dialog.dismiss(); onPick(i) } }
        }
    }
}

fun MainActivity.confirm(title: String, action: String, onYes: () -> Unit) {
    sheet(title) { dialog ->
        plainButton(this, action, c.red) { dialog.dismiss(); onYes() }
        plainButton(this, "বাতিল") { dialog.dismiss() }
    }
}

/** কাজ হলো কি না তা জানানো ছোট বার্তা */
fun MainActivity.notice(message: String) {
    val v = words(message, 14f, c.background, true)
    v.background = shape(c.ink, 22)
    v.setPadding(dp(18), dp(11), dp(18), dp(11))
    v.gravity = Gravity.CENTER
    v.elevation = dp(8).toFloat()
    root.addView(v, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { setMargins(dp(24), dp(10), dp(24), 0) })
    v.announceForAccessibility(message)
    v.postDelayed({ root.removeView(v) }, 2200)
}

fun MainActivity.toggle(into: LinearLayout, title: String, on: Boolean, onChange: (Boolean) -> Unit) {
    if (into.childCount > 0) into.addView(hairline())
    val v = android.widget.Switch(this)
    v.text = title
    v.textSize = 16f
    v.setTextColor(c.ink)
    v.isChecked = on
    v.minHeight = dp(52)
    v.setPadding(dp(16), 0, dp(12), 0)
    v.setOnCheckedChangeListener { _, value -> onChange(value) }
    into.addView(v, LinearLayout.LayoutParams(-1, -2))
}
