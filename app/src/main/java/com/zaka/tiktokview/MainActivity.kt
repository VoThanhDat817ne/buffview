package com.zaka.tiktokview

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private companion object {
        const val DEFAULT_API_URL = "https://subsieutoc.com/api/v2"
        const val DEFAULT_VND_RATE = 25000
    }

    // Header
    private lateinit var tvSubtitle: TextView
    private lateinit var tvBalance: TextView
    private lateinit var progressBar: ProgressBar

    // Tabs
    private lateinit var tabOrder: ScrollView
    private lateinit var tabOrders: LinearLayout
    private lateinit var tabSettings: ScrollView
    private lateinit var navOrder: Button
    private lateinit var navOrders: Button
    private lateinit var navSettings: Button

    // Order tab views
    private lateinit var bannerNoKey: LinearLayout
    private lateinit var btnGoSettings: Button
    private lateinit var chipAll: TextView
    private lateinit var chipTikTokView: TextView
    private lateinit var chipTikTok: TextView
    private lateinit var chipFacebook: TextView
    private lateinit var chipYoutube: TextView
    private lateinit var chipInstagram: TextView
    private lateinit var etSearch: EditText
    private lateinit var btnReloadServices: Button
    private lateinit var spCategory: Spinner
    private lateinit var spService: Spinner
    private lateinit var tvSvcTitle: TextView
    private lateinit var tvSvcRefillBadge: TextView
    private lateinit var tvSvcMeta: TextView
    private lateinit var btnPasteLink: TextView
    private lateinit var btnClearLink: TextView
    private lateinit var etLink: EditText
    private lateinit var etQuantity: EditText
    private lateinit var layoutComments: LinearLayout
    private lateinit var etComments: EditText
    private lateinit var tvOrderSummarySub: TextView
    private lateinit var tvEstimatedCost: TextView
    private lateinit var btnSubmitOrder: Button
    private lateinit var tvOrderResult: TextView

    // Orders tab views
    private lateinit var tvOrdersHeader: TextView
    private lateinit var btnLookupOrder: Button
    private lateinit var btnRefreshAllOrders: Button
    private lateinit var tvEmptyOrders: TextView
    private lateinit var layoutOrdersList: LinearLayout

    // Settings tab views
    private lateinit var etApiUrl: EditText
    private lateinit var etApiKey: EditText
    private lateinit var cbShowKey: CheckBox
    private lateinit var cbAutoExtractLink: CheckBox
    private lateinit var cbConvertVnd: CheckBox
    private lateinit var etVndRate: EditText
    private lateinit var btnSaveApi: Button
    private lateinit var tvApiStatus: TextView
    private lateinit var btnClearHistory: Button

    // State
    private lateinit var prefs: SharedPreferences
    private lateinit var orderStore: OrderStore
    private val api = SmmApiClient()

    private var currentCurrency = "VND"
    private var allServices: List<SmmService> = emptyList()
    private var filteredCategories: List<String> = emptyList()
    private var displayedServices: List<SmmService> = emptyList()
    private var selectedService: SmmService? = null
    private var activeQuickFilter: String = "tiktok_view"
    private var isSubmitting = false
    private var pendingSelectServiceId: Int? = null

    private val numFmt = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
    private val decFmt = DecimalFormat("#,##0.####", DecimalFormatSymbols(Locale.US))
    private val dateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("nonbuff_smm", Context.MODE_PRIVATE)
        orderStore = OrderStore(this)

        bindViews()
        restorePrefs()
        setupListeners()
        updateQuickChipStyles()
        renderOrdersList()

        if (getApiKey().isBlank()) {
            bannerNoKey.visibility = View.VISIBLE
            switchTab(2)
        } else {
            bannerNoKey.visibility = View.GONE
            switchTab(0)
            loadInitialData(showToast = false)
        }
    }

    private fun bindViews() {
        tvSubtitle = findViewById(R.id.tvSubtitle)
        tvBalance = findViewById(R.id.tvBalance)
        progressBar = findViewById(R.id.progressBar)

        tabOrder = findViewById(R.id.tabOrder)
        tabOrders = findViewById(R.id.tabOrders)
        tabSettings = findViewById(R.id.tabSettings)
        navOrder = findViewById(R.id.navOrder)
        navOrders = findViewById(R.id.navOrders)
        navSettings = findViewById(R.id.navSettings)

        bannerNoKey = findViewById(R.id.bannerNoKey)
        btnGoSettings = findViewById(R.id.btnGoSettings)
        chipAll = findViewById(R.id.chipAll)
        chipTikTokView = findViewById(R.id.chipTikTokView)
        chipTikTok = findViewById(R.id.chipTikTok)
        chipFacebook = findViewById(R.id.chipFacebook)
        chipYoutube = findViewById(R.id.chipYoutube)
        chipInstagram = findViewById(R.id.chipInstagram)
        etSearch = findViewById(R.id.etSearch)
        btnReloadServices = findViewById(R.id.btnReloadServices)
        spCategory = findViewById(R.id.spCategory)
        spService = findViewById(R.id.spService)
        tvSvcTitle = findViewById(R.id.tvSvcTitle)
        tvSvcRefillBadge = findViewById(R.id.tvSvcRefillBadge)
        tvSvcMeta = findViewById(R.id.tvSvcMeta)
        btnPasteLink = findViewById(R.id.btnPasteLink)
        btnClearLink = findViewById(R.id.btnClearLink)
        etLink = findViewById(R.id.etLink)
        etQuantity = findViewById(R.id.etQuantity)
        layoutComments = findViewById(R.id.layoutComments)
        etComments = findViewById(R.id.etComments)
        tvOrderSummarySub = findViewById(R.id.tvOrderSummarySub)
        tvEstimatedCost = findViewById(R.id.tvEstimatedCost)
        btnSubmitOrder = findViewById(R.id.btnSubmitOrder)
        tvOrderResult = findViewById(R.id.tvOrderResult)

        tvOrdersHeader = findViewById(R.id.tvOrdersHeader)
        btnLookupOrder = findViewById(R.id.btnLookupOrder)
        btnRefreshAllOrders = findViewById(R.id.btnRefreshAllOrders)
        tvEmptyOrders = findViewById(R.id.tvEmptyOrders)
        layoutOrdersList = findViewById(R.id.layoutOrdersList)

        etApiUrl = findViewById(R.id.etApiUrl)
        etApiKey = findViewById(R.id.etApiKey)
        cbShowKey = findViewById(R.id.cbShowKey)
        cbAutoExtractLink = findViewById(R.id.cbAutoExtractLink)
        cbConvertVnd = findViewById(R.id.cbConvertVnd)
        etVndRate = findViewById(R.id.etVndRate)
        btnSaveApi = findViewById(R.id.btnSaveApi)
        tvApiStatus = findViewById(R.id.tvApiStatus)
        btnClearHistory = findViewById(R.id.btnClearHistory)
    }

    private fun restorePrefs() {
        etApiUrl.setText(prefs.getString("api_url", DEFAULT_API_URL))
        etApiKey.setText(prefs.getString("api_key", ""))
        cbAutoExtractLink.isChecked = prefs.getBoolean("auto_extract", true)
        cbConvertVnd.isChecked = prefs.getBoolean("convert_vnd", true)
        etVndRate.setText(prefs.getInt("vnd_rate", DEFAULT_VND_RATE).toString())
        etQuantity.setText(prefs.getString("last_qty", "1000"))
        currentCurrency = prefs.getString("currency", "USD") ?: "USD"
        updateSubtitle()
    }

    private fun isConvertVnd(): Boolean = prefs.getBoolean("convert_vnd", true)

    private fun getVndRate(): Int =
        prefs.getInt("vnd_rate", DEFAULT_VND_RATE).coerceIn(1000, 1_000_000)

    private fun getApiUrl(): String =
        prefs.getString("api_url", DEFAULT_API_URL).orEmpty().trim().ifEmpty { DEFAULT_API_URL }

    private fun getApiKey(): String =
        prefs.getString("api_key", "").orEmpty().trim()

    private fun updateSubtitle() {
        val host = getApiUrl()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore('/')
        tvSubtitle.text = if (host.isNotBlank()) "API: $host" else "SMM API v2 Client"
    }

    private fun setupListeners() {
        navOrder.setOnClickListener { switchTab(0) }
        navOrders.setOnClickListener {
            switchTab(1)
            renderOrdersList()
        }
        navSettings.setOnClickListener { switchTab(2) }
        btnGoSettings.setOnClickListener { switchTab(2) }

        tvBalance.setOnClickListener {
            if (getApiKey().isBlank()) {
                switchTab(2)
                toast("Vui lòng nhập API Key trước")
            } else {
                loadInitialData(showToast = true)
            }
        }

        // Quick filter chips
        val chipMap = mapOf(
            chipAll to "all",
            chipTikTokView to "tiktok_view",
            chipTikTok to "tiktok",
            chipFacebook to "facebook",
            chipYoutube to "youtube",
            chipInstagram to "instagram",
        )
        for ((view, key) in chipMap) {
            view.setOnClickListener {
                activeQuickFilter = key
                updateQuickChipStyles()
                applyFilters()
            }
        }

        btnReloadServices.setOnClickListener { loadInitialData(showToast = true) }

        val recalcWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = updateCostEstimate()
        }
        etLink.addTextChangedListener(recalcWatcher)
        etQuantity.addTextChangedListener(recalcWatcher)
        etComments.addTextChangedListener(recalcWatcher)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = applyFilters()
        })

        // Quantity quick buttons
        val qtyPresets = mapOf(
            R.id.qty100 to "100",
            R.id.qty500 to "500",
            R.id.qty1000 to "1000",
            R.id.qty2000 to "2000",
            R.id.qty5000 to "5000",
            R.id.qty10000 to "10000",
        )
        for ((id, qty) in qtyPresets) {
            findViewById<TextView>(id).setOnClickListener {
                etQuantity.setText(qty)
                etQuantity.setSelection(qty.length)
            }
        }

        btnPasteLink.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val text = cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty().trim()
            if (text.isEmpty()) {
                toast("Bộ nhớ tạm đang trống")
            } else {
                val cleaned = SmmApiClient.extractLinks(text, cbAutoExtractLink.isChecked).joinToString("\n")
                etLink.setText(cleaned)
                etLink.setSelection(cleaned.length)
            }
        }

        btnClearLink.setOnClickListener {
            etLink.setText("")
            tvOrderResult.visibility = View.GONE
        }

        spCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                populateServicesForCategory(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        spService.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position in displayedServices.indices) {
                    onServiceSelected(displayedServices[position])
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        btnSubmitOrder.setOnClickListener { confirmAndSubmitOrder() }

        // Orders tab actions
        btnRefreshAllOrders.setOnClickListener { refreshAllOrders() }
        btnLookupOrder.setOnClickListener { showLookupOrderDialog() }

        // Settings tab actions
        cbShowKey.setOnCheckedChangeListener { _, isChecked ->
            val pos = etApiKey.selectionStart
            etApiKey.inputType = if (isChecked) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            if (pos >= 0) etApiKey.setSelection(pos.coerceAtMost(etApiKey.text.length))
        }

        cbAutoExtractLink.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("auto_extract", isChecked).apply()
        }

        cbConvertVnd.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("convert_vnd", isChecked).apply()
            refreshCurrencyViews()
        }

        etVndRate.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                val r = s?.toString()?.trim()?.toIntOrNull()
                if (r != null && r in 1000..1_000_000) {
                    prefs.edit().putInt("vnd_rate", r).apply()
                    refreshCurrencyViews()
                }
            }
        })

        btnSaveApi.setOnClickListener { saveAndTestApi() }

        btnClearHistory.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Xóa lịch sử đơn?")
                .setMessage("Chỉ xóa danh sách lưu trên máy, không ảnh hưởng đơn đang chạy trên web.")
                .setPositiveButton("Xóa") { _, _ ->
                    orderStore.clearAll()
                    renderOrdersList()
                    toast("Đã xóa lịch sử đơn trên máy")
                }
                .setNegativeButton("Hủy", null)
                .show()
        }
    }

    private fun switchTab(index: Int) {
        tabOrder.visibility = if (index == 0) View.VISIBLE else View.GONE
        tabOrders.visibility = if (index == 1) View.VISIBLE else View.GONE
        tabSettings.visibility = if (index == 2) View.VISIBLE else View.GONE

        val activeBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent))
        val inactiveBg = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.card2))
        val activeText = ContextCompat.getColor(this, R.color.text)
        val inactiveText = ContextCompat.getColor(this, R.color.textDim)

        val navs = listOf(navOrder, navOrders, navSettings)
        navs.forEachIndexed { i, btn ->
            btn.backgroundTintList = if (i == index) activeBg else inactiveBg
            btn.setTextColor(if (i == index) activeText else inactiveText)
        }
    }

    private fun updateQuickChipStyles() {
        val chips = listOf(
            chipAll to "all",
            chipTikTokView to "tiktok_view",
            chipTikTok to "tiktok",
            chipFacebook to "facebook",
            chipYoutube to "youtube",
            chipInstagram to "instagram",
        )
        for ((tv, key) in chips) {
            val active = key == activeQuickFilter
            tv.setBackgroundResource(if (active) R.drawable.bg_chip_active else R.drawable.bg_chip)
            tv.setTextColor(
                ContextCompat.getColor(this, if (active) R.color.text else R.color.textDim)
            )
        }
    }

    private fun setLoading(loading: Boolean) {
        progressBar.visibility = if (loading) View.VISIBLE else View.GONE
    }

    // ---------- API loading ----------

    private fun refreshCurrencyViews() {
        val lastBal = prefs.getFloat("last_balance", -1f)
        if (lastBal >= 0f) {
            tvBalance.text = formatMoneyCompact(lastBal.toDouble(), currentCurrency)
        }
        if (allServices.isNotEmpty()) {
            val prevCatIdx = spCategory.selectedItemPosition
            val prevSvcId = selectedService?.id
            if (prevSvcId != null) pendingSelectServiceId = prevSvcId
            if (prevCatIdx in filteredCategories.indices) {
                populateServicesForCategory(prevCatIdx)
            } else {
                applyFilters()
            }
        }
        updateCostEstimate()
        renderOrdersList()
    }

    private fun saveAndTestApi() {
        val url = etApiUrl.text.toString().trim().ifEmpty { DEFAULT_API_URL }
        val key = etApiKey.text.toString().trim()
        val rate = etVndRate.text.toString().trim().toIntOrNull()?.coerceIn(1000, 1_000_000) ?: DEFAULT_VND_RATE
        etVndRate.setText(rate.toString())
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            toast("API URL phải bắt đầu bằng https://")
            return
        }
        if (key.isBlank()) {
            toast("Vui lòng dán API Key")
            return
        }
        prefs.edit()
            .putString("api_url", url)
            .putString("api_key", key)
            .putBoolean("auto_extract", cbAutoExtractLink.isChecked)
            .putBoolean("convert_vnd", cbConvertVnd.isChecked)
            .putInt("vnd_rate", rate)
            .apply()
        updateSubtitle()
        bannerNoKey.visibility = View.GONE
        tvApiStatus.text = "Đang kiểm tra kết nối tới $url..."
        tvApiStatus.setTextColor(ContextCompat.getColor(this, R.color.textDim))

        lifecycleScope.launch {
            setLoading(true)
            try {
                val bal = api.fetchBalance(url, key)
                currentCurrency = bal.currency
                prefs.edit()
                    .putString("currency", currentCurrency)
                    .putFloat("last_balance", bal.balance.toFloat())
                    .apply()
                tvBalance.text = formatMoneyCompact(bal.balance, bal.currency)

                val services = api.fetchServices(url, key)
                allServices = services
                if (activeQuickFilter == "tiktok_view" && filterServiceList(services, "tiktok_view", "").isEmpty()) {
                    activeQuickFilter = "all"
                    updateQuickChipStyles()
                }
                applyFilters()

                tvApiStatus.text = "Kết nối thành công!\nSố dư: ${formatMoney(bal.balance, bal.currency)}\nĐã tải: ${services.size} gói dịch vụ"
                tvApiStatus.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.success))
                toast("Kết nối thành công (${services.size} gói)")
                switchTab(0)
            } catch (e: Exception) {
                tvApiStatus.text = "Lỗi kết nối: ${e.message}"
                tvApiStatus.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.danger))
                toast("Lỗi: ${e.message}")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun loadInitialData(showToast: Boolean) {
        val url = getApiUrl()
        val key = getApiKey()
        if (key.isBlank()) {
            bannerNoKey.visibility = View.VISIBLE
            return
        }
        lifecycleScope.launch {
            setLoading(true)
            try {
                val bal = api.fetchBalance(url, key)
                currentCurrency = bal.currency
                prefs.edit()
                    .putString("currency", currentCurrency)
                    .putFloat("last_balance", bal.balance.toFloat())
                    .apply()
                tvBalance.text = formatMoneyCompact(bal.balance, bal.currency)

                val services = api.fetchServices(url, key)
                allServices = services
                if (activeQuickFilter == "tiktok_view" && filterServiceList(services, "tiktok_view", "").isEmpty()) {
                    activeQuickFilter = "all"
                    updateQuickChipStyles()
                }
                applyFilters()
                if (showToast) toast("Đã cập nhật số dư & ${services.size} gói dịch vụ")
            } catch (e: Exception) {
                tvBalance.text = "Lỗi API"
                if (showToast) toast("Lỗi tải dữ liệu: ${e.message}")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun refreshBalanceSilent() {
        val url = getApiUrl()
        val key = getApiKey()
        if (key.isBlank()) return
        lifecycleScope.launch {
            runCatching {
                val bal = api.fetchBalance(url, key)
                currentCurrency = bal.currency
                prefs.edit().putFloat("last_balance", bal.balance.toFloat()).apply()
                tvBalance.text = formatMoneyCompact(bal.balance, bal.currency)
            }
        }
    }

    // ---------- Filtering & spinners ----------

    private fun filterServiceList(source: List<SmmService>, chip: String, query: String): List<SmmService> {
        val q = query.trim().lowercase(Locale.ROOT)
        return source.filter { s ->
            val hay = "${s.id} ${s.category} ${s.name}".lowercase(Locale.ROOT)
            val matchChip = when (chip) {
                "tiktok_view" -> hay.contains("tiktok") && (hay.contains("view") || hay.contains("lượt xem"))
                "tiktok" -> hay.contains("tiktok")
                "facebook" -> hay.contains("facebook") || hay.contains("fb ")
                "youtube" -> hay.contains("youtube") || hay.contains("yt")
                "instagram" -> hay.contains("instagram") || hay.contains("ig ")
                else -> true
            }
            val matchQuery = q.isEmpty() || hay.contains(q)
            matchChip && matchQuery
        }
    }

    private fun applyFilters() {
        val query = etSearch.text.toString()
        val matched = filterServiceList(allServices, activeQuickFilter, query)
        val cats = matched.map { it.category }.distinct()
        filteredCategories = cats

        if (cats.isEmpty()) {
            spCategory.adapter = makeSpinnerAdapter(listOf("(Không có danh mục phù hợp)"))
            displayedServices = emptyList()
            spService.adapter = makeSpinnerAdapter(listOf("(Không có gói dịch vụ phù hợp)"))
            selectedService = null
            tvSvcTitle.text = "Không tìm thấy gói phù hợp"
            tvSvcRefillBadge.visibility = View.GONE
            tvSvcMeta.text = "Thử chọn tab Tất cả hoặc xóa từ khóa tìm kiếm"
            updateCostEstimate()
            return
        }

        spCategory.adapter = makeSpinnerAdapter(cats)
        populateServicesForCategory(0)
    }

    private fun populateServicesForCategory(catIndex: Int) {
        if (catIndex !in filteredCategories.indices) return
        val catName = filteredCategories[catIndex]
        val query = etSearch.text.toString()
        val matched = filterServiceList(allServices, activeQuickFilter, query)
            .filter { it.category == catName }

        displayedServices = matched
        val labels = matched.map { s ->
            "[#${s.id}] ${s.name} — ${formatMoney(s.rate, currentCurrency)}/1k"
        }
        spService.adapter = makeSpinnerAdapter(labels)
        if (matched.isNotEmpty()) {
            val targetIdx = pendingSelectServiceId?.let { pid ->
                matched.indexOfFirst { it.id == pid }.takeIf { it >= 0 }
            } ?: 0
            pendingSelectServiceId = null
            if (targetIdx > 0) spService.setSelection(targetIdx)
            onServiceSelected(matched[targetIdx])
        }
    }

    private fun onServiceSelected(service: SmmService) {
        selectedService = service
        tvSvcTitle.text = "[#${service.id}] ${service.name}"
        tvSvcRefillBadge.visibility = if (service.refill) View.VISIBLE else View.GONE
        tvSvcMeta.text = "Loại: ${service.type} · Giá: ${formatMoney(service.rate, currentCurrency)}/1.000 · " +
            "Min: ${numFmt.format(service.min)} · Max: ${numFmt.format(service.max)}"

        val needComments = service.requiresComments()
        layoutComments.visibility = if (needComments) View.VISIBLE else View.GONE
        etQuantity.isEnabled = !needComments

        val curQty = etQuantity.text.toString().trim().toIntOrNull() ?: 0
        if (!needComments && (curQty < service.min || curQty > service.max)) {
            val defaultQty = service.min.coerceAtLeast(1000).coerceAtMost(service.max)
            etQuantity.setText(defaultQty.toString())
        }
        updateCostEstimate()
    }

    private fun makeSpinnerAdapter(items: List<String>): ArrayAdapter<String> {
        val adapter = ArrayAdapter(this, R.layout.spinner_item, items)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item)
        return adapter
    }

    private fun updateCostEstimate() {
        val svc = selectedService
        val links = SmmApiClient.extractLinks(etLink.text.toString(), cbAutoExtractLink.isChecked)
        val linkCount = links.size.coerceAtLeast(1)

        if (svc == null) {
            tvEstimatedCost.text = formatMoney(0.0, currentCurrency)
            tvOrderSummarySub.text = "Chưa chọn gói dịch vụ"
            return
        }

        val qty = if (svc.requiresComments()) {
            etComments.text.toString().lines().count { it.trim().isNotEmpty() }
        } else {
            etQuantity.text.toString().trim().toIntOrNull() ?: 0
        }

        val total = (svc.rate * qty / 1000.0) * linkCount
        tvEstimatedCost.text = formatMoney(total, currentCurrency)
        tvOrderSummarySub.text = "$linkCount link × ${numFmt.format(qty)} (${formatMoney(svc.rate, currentCurrency)}/1k)"
    }

    // ---------- Submit order ----------

    private fun confirmAndSubmitOrder() {
        if (isSubmitting) return
        val key = getApiKey()
        if (key.isBlank()) {
            toast("Vui lòng nhập API Key trong tab Cài đặt API")
            switchTab(2)
            return
        }
        val svc = selectedService
        if (svc == null) {
            toast("Chưa chọn gói dịch vụ")
            return
        }
        val links = SmmApiClient.extractLinks(etLink.text.toString(), cbAutoExtractLink.isChecked)
        if (links.isEmpty()) {
            toast("Vui lòng dán ít nhất 1 link video / bài viết")
            return
        }

        val needComments = svc.requiresComments()
        val commentsText = etComments.text.toString().lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        val qty = if (needComments) {
            commentsText.lines().count { it.isNotBlank() }
        } else {
            etQuantity.text.toString().trim().toIntOrNull() ?: 0
        }

        if (needComments && commentsText.isBlank()) {
            toast("Gói này yêu cầu nhập nội dung bình luận")
            return
        }
        if (qty < svc.min || qty > svc.max) {
            toast("Số lượng phải từ ${numFmt.format(svc.min)} đến ${numFmt.format(svc.max)}")
            return
        }

        val estTotal = (svc.rate * qty / 1000.0) * links.size
        val previewLinks = if (links.size == 1) links[0] else "${links.size} link (đầu tiên: ${links[0]})"

        AlertDialog.Builder(this)
            .setTitle("Xác nhận đặt đơn buff")
            .setMessage(
                "Gói: [#${svc.id}] ${svc.name}\n" +
                    "Link: $previewLinks\n" +
                    "Số lượng: ${numFmt.format(qty)}${if (links.size > 1) " / link" else ""}\n" +
                    "Tạm tính: ${formatMoney(estTotal, currentCurrency)}"
            )
            .setPositiveButton("Đặt đơn ngay") { _, _ ->
                executeOrderSubmission(svc, links, qty, if (needComments) commentsText else null)
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun executeOrderSubmission(
        svc: SmmService,
        links: List<String>,
        qty: Int,
        comments: String?,
    ) {
        val url = getApiUrl()
        val key = getApiKey()
        prefs.edit().putString("last_qty", qty.toString()).apply()

        lifecycleScope.launch {
            isSubmitting = true
            btnSubmitOrder.isEnabled = false
            btnSubmitOrder.text = "ĐANG GỬI ĐƠN..."
            setLoading(true)

            val resultLines = ArrayList<String>()
            var okCount = 0
            for (link in links) {
                try {
                    val orderId = api.addOrder(url, key, svc.id, link, qty, comments)
                    okCount++
                    val estCharge = formatNumberPlain(svc.rate * qty / 1000.0, currentCurrency)
                    orderStore.saveOrder(
                        LocalOrder(
                            orderId = orderId,
                            serviceId = svc.id,
                            serviceName = svc.name,
                            link = link,
                            quantity = qty,
                            charge = estCharge,
                            currency = currentCurrency,
                            startCount = "-",
                            remains = qty.toString(),
                            status = "Pending",
                            refillable = svc.refill,
                            createdAt = System.currentTimeMillis(),
                        )
                    )
                    resultLines.add("✓ Mã đơn #$orderId — Thành công")
                } catch (e: Exception) {
                    resultLines.add("✗ Lỗi ($link): ${e.message}")
                }
            }

            tvOrderResult.visibility = View.VISIBLE
            tvOrderResult.text = resultLines.joinToString("\n")
            tvOrderResult.setTextColor(
                ContextCompat.getColor(
                    this@MainActivity,
                    if (okCount == links.size) R.color.success else R.color.warning
                )
            )

            renderOrdersList()
            refreshBalanceSilent()

            if (okCount > 0) {
                toast("Đã đặt thành công $okCount/${links.size} đơn!")
            } else {
                toast("Đặt đơn thất bại, xem chi tiết phía dưới")
            }

            isSubmitting = false
            btnSubmitOrder.isEnabled = true
            btnSubmitOrder.text = "ĐẶT ĐƠN BUFF NGAY"
            setLoading(false)
        }
    }

    // ---------- Orders tab ----------

    private fun renderOrdersList() {
        val orders = orderStore.listOrders(100)
        tvOrdersHeader.text = "Đơn đã đặt (${orders.size})"
        tvEmptyOrders.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
        layoutOrdersList.removeAllViews()

        val inflater = LayoutInflater.from(this)
        for (o in orders) {
            val card = inflater.inflate(R.layout.item_order, layoutOrdersList, false)
            val tvId = card.findViewById<TextView>(R.id.tvOrderId)
            val tvStatus = card.findViewById<TextView>(R.id.tvOrderStatus)
            val tvService = card.findViewById<TextView>(R.id.tvOrderService)
            val tvLink = card.findViewById<TextView>(R.id.tvOrderLink)
            val tvMetrics = card.findViewById<TextView>(R.id.tvOrderMetrics)
            val tvTime = card.findViewById<TextView>(R.id.tvOrderTime)
            val btnRefresh = card.findViewById<Button>(R.id.btnOrderRefresh)
            val btnRefill = card.findViewById<Button>(R.id.btnOrderRefill)
            val spaceRefill = card.findViewById<View>(R.id.spaceRefill)
            val btnReorder = card.findViewById<Button>(R.id.btnOrderReorder)

            tvId.text = "Đơn #${o.orderId}"
            val (statusVi, statusColorRes) = translateStatus(o.status)
            tvStatus.text = statusVi
            tvStatus.setTextColor(ContextCompat.getColor(this, statusColorRes))
            tvService.text = "[#${o.serviceId}] ${o.serviceName}"
            tvLink.text = o.link
            tvLink.setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("link", o.link))
                toast("Đã sao chép link")
            }
            tvMetrics.text = "SL: ${numFmt.format(o.quantity)} · BĐ: ${o.startCount} · Còn: ${o.remains} · Phí: ${formatChargeString(o.charge, o.currency)}"
            tvTime.text = dateFmt.format(Date(o.createdAt))

            btnRefresh.setOnClickListener { refreshSingleOrder(o.orderId) }

            if (o.refillable) {
                btnRefill.visibility = View.VISIBLE
                spaceRefill.visibility = View.VISIBLE
                btnRefill.setOnClickListener { requestRefill(o.orderId) }
            }

            btnReorder.setOnClickListener {
                etLink.setText(o.link)
                etQuantity.setText(o.quantity.toString())
                selectServiceById(o.serviceId)
                switchTab(0)
                toast("Đã điền lại thông tin đơn #${o.orderId}")
            }

            layoutOrdersList.addView(card)
        }
    }

    private fun selectServiceById(serviceId: Int) {
        val target = allServices.firstOrNull { it.id == serviceId } ?: return
        activeQuickFilter = "all"
        etSearch.setText("")
        updateQuickChipStyles()
        applyFilters()

        val catIdx = filteredCategories.indexOf(target.category)
        if (catIdx >= 0) {
            pendingSelectServiceId = serviceId
            spCategory.setSelection(catIdx)
            populateServicesForCategory(catIdx)
        }
    }

    private fun refreshSingleOrder(orderId: Long) {
        val url = getApiUrl()
        val key = getApiKey()
        if (key.isBlank()) {
            toast("Chưa có API Key")
            return
        }
        lifecycleScope.launch {
            setLoading(true)
            try {
                val st = api.fetchOrderStatus(url, key, orderId)
                orderStore.updateStatus(st)
                renderOrdersList()
                val (vi, _) = translateStatus(st.status)
                toast("Đơn #$orderId: $vi (Còn: ${st.remains})")
            } catch (e: Exception) {
                toast("Lỗi kiểm tra #$orderId: ${e.message}")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun refreshAllOrders() {
        val url = getApiUrl()
        val key = getApiKey()
        if (key.isBlank()) {
            toast("Chưa có API Key")
            return
        }
        val orders = orderStore.listOrders(30)
        if (orders.isEmpty()) {
            toast("Chưa có đơn hàng nào để cập nhật")
            return
        }
        lifecycleScope.launch {
            setLoading(true)
            btnRefreshAllOrders.isEnabled = false
            var updated = 0
            for (o in orders) {
                runCatching {
                    val st = api.fetchOrderStatus(url, key, o.orderId)
                    orderStore.updateStatus(st)
                    updated++
                }
            }
            renderOrdersList()
            refreshBalanceSilent()
            btnRefreshAllOrders.isEnabled = true
            setLoading(false)
            toast("Đã cập nhật $updated/${orders.size} đơn hàng")
        }
    }

    private fun requestRefill(orderId: Long) {
        val url = getApiUrl()
        val key = getApiKey()
        lifecycleScope.launch {
            setLoading(true)
            try {
                val msg = api.createRefill(url, key, orderId)
                toast(msg)
            } catch (e: Exception) {
                toast("Bảo hành lỗi: ${e.message}")
            } finally {
                setLoading(false)
            }
        }
    }

    private fun showLookupOrderDialog() {
        val input = EditText(this).apply {
            hint = "Nhập mã đơn hàng (Order ID)"
            inputType = InputType.TYPE_CLASS_NUMBER
            setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text))
            setHintTextColor(ContextCompat.getColor(this@MainActivity, R.color.textDim))
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Tra cứu mã đơn hàng")
            .setView(input)
            .setPositiveButton("Tra cứu") { _, _ ->
                val id = input.text.toString().trim().toLongOrNull()
                if (id == null || id <= 0L) {
                    toast("Mã đơn không hợp lệ")
                } else {
                    lookupExternalOrder(id)
                }
            }
            .setNegativeButton("Hủy", null)
            .show()
    }

    private fun lookupExternalOrder(orderId: Long) {
        val url = getApiUrl()
        val key = getApiKey()
        if (key.isBlank()) {
            toast("Chưa có API Key")
            return
        }
        lifecycleScope.launch {
            setLoading(true)
            try {
                val st = api.fetchOrderStatus(url, key, orderId)
                val (vi, _) = translateStatus(st.status)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Đơn hàng #$orderId")
                    .setMessage(
                        "Trạng thái: $vi (${st.status})\n" +
                            "Số lượng ban đầu: ${st.startCount}\n" +
                            "Còn lại: ${st.remains}\n" +
                            "Chi phí: ${formatChargeString(st.charge, currentCurrency)}"
                    )
                    .setPositiveButton("Đóng", null)
                    .show()
            } catch (e: Exception) {
                toast("Tra cứu lỗi: ${e.message}")
            } finally {
                setLoading(false)
            }
        }
    }

    // ---------- Helpers ----------

    private fun translateStatus(status: String): Pair<String, Int> {
        return when (status.trim().lowercase(Locale.US)) {
            "completed" -> "Hoàn thành" to R.color.success
            "in progress" -> "Đang chạy" to R.color.info
            "processing" -> "Đang xử lý" to R.color.info
            "pending" -> "Chờ xử lý" to R.color.warning
            "partial" -> "Hoàn 1 phần" to R.color.warning
            "canceled", "cancelled" -> "Đã hủy" to R.color.danger
            else -> status to R.color.textDim
        }
    }

    private fun formatMoney(amount: Double, currency: String): String {
        val cur = currency.trim().uppercase(Locale.US)
        return when (cur) {
            "VND", "VNĐ", "Đ" -> "${numFmt.format(Math.round(amount))} đ"
            "USD" -> {
                if (isConvertVnd()) {
                    val vnd = Math.round(amount * getVndRate())
                    "${numFmt.format(vnd)} đ ($${decFmt.format(amount)})"
                } else {
                    "$${decFmt.format(amount)}"
                }
            }
            else -> "${decFmt.format(amount)} $currency"
        }
    }

    private fun formatMoneyCompact(amount: Double, currency: String): String {
        val cur = currency.trim().uppercase(Locale.US)
        return when (cur) {
            "VND", "VNĐ", "Đ" -> "${numFmt.format(Math.round(amount))} đ"
            "USD" -> {
                if (isConvertVnd()) {
                    val vnd = Math.round(amount * getVndRate())
                    "${numFmt.format(vnd)} đ"
                } else {
                    "$${decFmt.format(amount)}"
                }
            }
            else -> "${decFmt.format(amount)} $currency"
        }
    }

    private fun formatChargeString(chargeRaw: String, currency: String): String {
        val num = chargeRaw.replace(",", "").trim().toDoubleOrNull()
        return if (num != null) {
            formatMoney(num, currency)
        } else {
            "$chargeRaw $currency"
        }
    }

    private fun formatNumberPlain(amount: Double, currency: String): String {
        val cur = currency.trim().uppercase(Locale.US)
        return if (cur == "VND" || cur == "VNĐ" || cur == "Đ") {
            Math.round(amount).toString()
        } else {
            decFmt.format(amount)
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        runCatching { orderStore.close() }
    }
}
