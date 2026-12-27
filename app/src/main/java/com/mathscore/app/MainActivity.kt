package com.mathscore.app

import android.app.Activity
import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import org.json.JSONArray
import org.json.JSONObject

/** একটি স্ক্রিন। footer থাকলে নিচে আটকে থাকে। */
class Page(
    val title: String,
    val actions: List<Action> = emptyList(),
    val footer: (LinearLayout.() -> Unit)? = null,
    val body: LinearLayout.() -> Unit,
) {
    var scroll = 0
}

class Action(val icon: Int, val name: String, val run: () -> Unit)

class MainActivity : Activity() {
    val prefs by lazy { getSharedPreferences("data", MODE_PRIVATE) }
    lateinit var c: Palette
    lateinit var root: FrameLayout
    private val stack = mutableListOf<Page>()
    private var tab = 0
    private var scroller: ScrollView? = null
    private var night = false
    private var started = false

    /** 0 = ফোনের মতো, 1 = লাইট, 2 = ডার্ক */
    var themeChoice: Int
        get() = prefs.getInt("theme", if (prefs.getBoolean("dark", false)) 2 else 0)
        set(value) {
            prefs.edit().putInt("theme", value).commit()
            recreate()
        }

    private fun wantsNight(config: Configuration) = when (themeChoice) {
        1 -> false
        2 -> true
        else -> config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        night = wantsNight(resources.configuration)
        setTheme(if (night) R.style.AppDark else R.style.AppLight)
        super.onCreate(savedInstanceState)
        c = Palette(night)
        tab = savedInstanceState?.getInt("tab") ?: 0
        root = FrameLayout(this)
        root.setBackgroundColor(c.background)
        root.setOnApplyWindowInsetsListener { v, insets ->
            @Suppress("DEPRECATION")
            v.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
        setContentView(root)
        stack.add(rootPage())
        if (savedInstanceState == null) splash() else render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (wantsNight(newConfig) != night) recreate() else if (started) refresh()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            render()
        } else finish()
    }

    // ---------- চলাচল ----------
    private fun rootPage(): Page = when (tab) {
        0 -> matchesPage()
        1 -> teamsPage()
        2 -> tournamentsPage()
        3 -> statsPage()
        else -> settingsPage()
    }

    fun go(page: Page) {
        stack.last().scroll = scroller?.scrollY ?: 0
        stack.add(page)
        render()
    }

    fun replace(page: Page) {
        stack.removeAt(stack.lastIndex)
        stack.add(page)
        render()
    }

    fun back() = onBackPressed()

    fun refresh() {
        stack.last().scroll = scroller?.scrollY ?: 0
        render()
    }

    private fun splash() {
        root.removeAllViews()
        val box = column()
        box.gravity = Gravity.CENTER
        box.addView(logo(96), LinearLayout.LayoutParams(dp(96), dp(96)))
        box.addView(words("মাঠস্কোর", 28f, c.ink, true).apply { setPadding(0, dp(18), 0, 0) }, LinearLayout.LayoutParams(-2, -2))
        root.addView(box, FrameLayout.LayoutParams(-1, -1))
        root.postDelayed({
            if (!isFinishing && !isDestroyed && !started) {
                if (prefs.getBoolean("seen", false)) render() else welcome()
            }
        }, 650)
    }

    private fun welcome() {
        root.removeAllViews()
        val box = column()
        box.setPadding(dp(28), dp(36), dp(28), dp(20))
        val content = column()
        content.addView(logo(72), LinearLayout.LayoutParams(dp(72), dp(72)))
        content.addView(words("মাঠস্কোরে\nস্বাগতম", 34f, c.ink, true).apply { setPadding(0, dp(20), 0, dp(20)) })
        for ((icon, head, detail) in listOf(
            Triple(R.drawable.ic_matches, "বল ধরে ধরে স্কোর", "এক চাপে রান, আউট আর অতিরিক্ত"),
            Triple(R.drawable.ic_stats, "প্রতিটি খেলোয়াড়ের রেকর্ড", "ম্যাচ ও প্রতিপক্ষ অনুযায়ী"),
            Triple(R.drawable.ic_trophy, "টুর্নামেন্ট", "পয়েন্ট টেবিল নিজে থেকেই হয়"),
        )) content.addView(feature(icon, head, detail))
        val scroll = ScrollView(this)
        scroll.addView(content)
        box.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        primaryButton(box, "শুরু করুন") {
            prefs.edit().putBoolean("seen", true).apply()
            render()
        }
        root.addView(box, FrameLayout.LayoutParams(minOf(resources.displayMetrics.widthPixels, dp(520)), -1, Gravity.CENTER_HORIZONTAL))
    }

    private fun render() {
        started = true
        val page = stack.last()
        val atRoot = stack.size == 1
        val wide = minOf(resources.displayMetrics.widthPixels, dp(640))
        val screen = column()
        screen.addView(header(page, atRoot))
        val body = column()
        body.setPadding(dp(16), dp(4), dp(16), dp(24))
        page.body(body)
        val scroll = ScrollView(this)
        scroll.isVerticalScrollBarEnabled = false
        scroll.addView(body)
        screen.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        scroller = scroll
        page.footer?.let { fill ->
            val footer = column()
            footer.setPadding(dp(12), dp(8), dp(12), dp(8))
            footer.fill()
            screen.addView(hairline())
            screen.addView(footer)
        }
        if (atRoot) {
            screen.addView(hairline())
            screen.addView(tabBar())
        }
        root.removeAllViews()
        root.addView(screen, FrameLayout.LayoutParams(wide, -1, Gravity.CENTER_HORIZONTAL))
        scroll.post { scroll.scrollTo(0, page.scroll) }
    }

    private fun header(page: Page, atRoot: Boolean): View {
        val bar = LinearLayout(this)
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(if (atRoot) 20 else 8), dp(if (atRoot) 14 else 4), dp(8), dp(if (atRoot) 8 else 4))
        if (!atRoot) bar.addView(iconButton(R.drawable.ic_back, "পেছনে", c.accent) { back() })
        else if (tab == 0) bar.addView(logo(30), LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(10) })
        val name = words(page.title, if (atRoot) 30f else 18f, c.ink, true)
        name.maxLines = 1
        name.ellipsize = android.text.TextUtils.TruncateAt.END
        if (!atRoot) name.setPadding(dp(4), 0, 0, 0)
        bar.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
        for (a in page.actions) bar.addView(iconButton(a.icon, a.name, c.accent, a.run))
        bar.minimumHeight = dp(56)
        return bar
    }

    private fun tabBar(): View {
        val bar = LinearLayout(this)
        val items = listOf(
            R.drawable.ic_matches to "ম্যাচ", R.drawable.ic_team to "দল", R.drawable.ic_trophy to "টুর্নামেন্ট",
            R.drawable.ic_stats to "পরিসংখ্যান", R.drawable.ic_settings to "সেটিংস",
        )
        items.forEachIndexed { i, (res, name) ->
            val color = if (i == tab) c.accent else c.secondary
            val item = column()
            item.gravity = Gravity.CENTER
            item.addView(picture(res, color), LinearLayout.LayoutParams(dp(24), dp(24)))
            item.addView(words(name, 11f, color, i == tab), LinearLayout.LayoutParams(-2, -2))
            item.contentDescription = name
            item.setOnClickListener {
                tab = i
                stack.clear()
                stack.add(rootPage())
                render()
            }
            bar.addView(item, LinearLayout.LayoutParams(0, dp(58), 1f))
        }
        return bar
    }

    // ---------- ডেটা (আগের সংস্করণের গঠন) ----------
    fun read(key: String) = JSONArray(prefs.getString(key, "[]")).objects()
    fun write(key: String, list: List<JSONObject>) = prefs.edit().putString(key, JSONArray(list).toString()).apply()
    fun put(key: String, row: JSONObject) {
        val list = read(key).toMutableList()
        val i = list.indexOfFirst { it.getString("id") == row.getString("id") }
        if (i < 0) list.add(0, row) else list[i] = row
        write(key, list)
    }
    fun remove(key: String, id: String) = write(key, read(key).filter { it.getString("id") != id })
    fun matches() = read("matches").map { Match.from(it) }
    fun save(m: Match) = put("matches", m.row())
    fun newId() = (System.currentTimeMillis() * 1000).toString()
    fun date(m: Match): String {
        val t = m.id.toLongOrNull() ?: return ""
        return bn(java.text.SimpleDateFormat("d/M/yyyy", java.util.Locale.US).format(java.util.Date(t / 1000)))
    }
}
