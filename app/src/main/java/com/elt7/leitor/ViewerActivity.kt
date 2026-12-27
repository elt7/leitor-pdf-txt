package com.elt7.leitor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.text.Editable
import android.text.Spannable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.BackgroundColorSpan
import android.view.Menu
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.elt7.leitor.pdf.PdfCorruptException
import com.elt7.leitor.pdf.PdfPageAdapter
import com.elt7.leitor.pdf.PdfPasswordException
import com.elt7.leitor.pdf.PdfPrintAdapter
import com.elt7.leitor.pdf.PdfRenderEngine
import com.elt7.leitor.pdf.ZoomLayout
import com.elt7.leitor.util.FileKind
import com.elt7.leitor.util.FileTypeDetector
import com.elt7.leitor.util.PageJump
import com.elt7.leitor.util.Prefs
import com.elt7.leitor.util.TextDecoder
import com.elt7.leitor.util.TextLimits
import com.elt7.leitor.util.TextSearch
import com.elt7.leitor.util.UriIo
import com.google.android.material.appbar.MaterialToolbar
import java.util.concurrent.Executors

class ViewerActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var progress: ProgressBar
    private lateinit var statusMessage: TextView
    private lateinit var pdfContainer: View
    private lateinit var txtContainer: View
    private lateinit var searchBar: View
    private lateinit var pdfRecycler: RecyclerView
    private lateinit var pdfZoom: ZoomLayout
    private lateinit var pageIndicator: TextView
    private lateinit var txtContent: TextView
    private lateinit var txtVerticalScroll: ScrollView
    private lateinit var txtHorizontalScroll: HorizontalScrollView
    private lateinit var searchInput: EditText
    private lateinit var searchCount: TextView

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val search = TextSearch()

    private var fileUri: Uri? = null
    private var displayName: String = ""
    private var mimeType: String? = null
    private var fileKind: FileKind = FileKind.UNSUPPORTED

    private var pdfEngine: PdfRenderEngine? = null
    private var pdfAdapter: PdfPageAdapter? = null
    private var pdfInvert = false
    private var currentPage = 1

    private var txtRaw: String = ""
    private var txtFontSp = Prefs.DEFAULT_FONT_SP
    private var txtWrap = true
    private var txtMonospace = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_viewer)
        bindViews()
        applyInsets()
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(false)

        pdfInvert = Prefs.pdfInvert(this)
        txtFontSp = Prefs.fontSizeSp(this)
        txtWrap = Prefs.wrapEnabled(this)

        if (savedInstanceState != null) {
            currentPage = savedInstanceState.getInt(STATE_PAGE, 1)
            txtRaw = savedInstanceState.getString(STATE_TXT).orEmpty()
        }

        openFromIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        closePdf()
        openFromIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_PAGE, currentPage)
        if (fileKind == FileKind.TXT && txtRaw.length < 500_000) {
            outState.putString(STATE_TXT, txtRaw)
        }
    }

    override fun onDestroy() {
        closePdf()
        ioExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        when (fileKind) {
            FileKind.PDF -> menuInflater.inflate(R.menu.menu_pdf, menu)
            FileKind.TXT -> {
                menuInflater.inflate(R.menu.menu_txt, menu)
                menu.findItem(R.id.action_wrap)?.isChecked = txtWrap
                menu.findItem(R.id.action_monospace)?.isChecked = txtMonospace
            }
            FileKind.UNSUPPORTED -> Unit
        }
        return true
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_night -> {
                togglePdfInvert()
                true
            }
            R.id.action_print -> {
                printPdf()
                true
            }
            R.id.action_share -> {
                shareFile()
                true
            }
            R.id.action_search -> {
                toggleSearchBar(true)
                true
            }
            R.id.action_font_smaller -> {
                changeFont(-Prefs.FONT_STEP)
                true
            }
            R.id.action_font_larger -> {
                changeFont(Prefs.FONT_STEP)
                true
            }
            R.id.action_wrap -> {
                txtWrap = !txtWrap
                item.isChecked = txtWrap
                Prefs.setWrapEnabled(this, txtWrap)
                applyWrap()
                true
            }
            R.id.action_monospace -> {
                txtMonospace = !txtMonospace
                item.isChecked = txtMonospace
                applyTypeface()
                true
            }
            R.id.action_theme -> {
                Prefs.toggleNightMode(this)
                true
            }
            R.id.action_copy_all -> {
                copyAll()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun bindViews() {
        toolbar = findViewById(R.id.toolbar)
        progress = findViewById(R.id.progress)
        statusMessage = findViewById(R.id.statusMessage)
        pdfContainer = findViewById(R.id.pdfContainer)
        txtContainer = findViewById(R.id.txtContainer)
        searchBar = findViewById(R.id.searchBar)
        pdfRecycler = findViewById(R.id.pdfRecycler)
        pdfZoom = findViewById(R.id.pdfZoom)
        pageIndicator = findViewById(R.id.pageIndicator)
        txtContent = findViewById(R.id.txtContent)
        txtVerticalScroll = findViewById(R.id.txtVerticalScroll)
        txtHorizontalScroll = findViewById(R.id.txtHorizontalScroll)
        searchInput = findViewById(R.id.searchInput)
        searchCount = findViewById(R.id.searchCount)

        findViewById<ImageButton>(R.id.searchPrev).setOnClickListener { moveSearch(-1) }
        findViewById<ImageButton>(R.id.searchNext).setOnClickListener { moveSearch(1) }
        findViewById<ImageButton>(R.id.searchClose).setOnClickListener { toggleSearchBar(false) }
        pageIndicator.setOnClickListener { showJumpDialog() }

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                runSearch(s?.toString().orEmpty())
            }
        })
        searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                moveSearch(1)
                true
            } else {
                false
            }
        }
    }

    private fun applyInsets() {
        val root = findViewById<View>(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(top = bars.top, bottom = bars.bottom)
            insets
        }
    }

    private fun openFromIntent(intent: Intent?) {
        val uri = intent?.data
        if (uri == null) {
            showError(getString(R.string.error_no_file))
            return
        }
        fileUri = uri
        displayName = UriIo.displayName(contentResolver, uri, getString(R.string.untitled_file))
        mimeType = UriIo.mimeType(contentResolver, uri, intent.type)
        val uriPath = uri.path ?: uri.toString()
        fileKind = FileTypeDetector.detect(mimeType, displayName, uriPath)
        txtMonospace = fileKind == FileKind.TXT &&
            FileTypeDetector.prefersMonospace(mimeType, displayName, uriPath)
        toolbar.title = displayName
        title = displayName
        invalidateOptionsMenu()

        when (fileKind) {
            FileKind.PDF -> openPdf(uri)
            FileKind.TXT -> openTxt(uri)
            FileKind.UNSUPPORTED -> showError(getString(R.string.error_unsupported))
        }
    }

    private fun openPdf(uri: Uri) {
        showLoading()
        ioExecutor.execute {
            try {
                val descriptor = UriIo.openDescriptor(this, uri)
                val engine = PdfRenderEngine.open(descriptor)
                runOnUiThread {
                    if (isDestroyed) {
                        engine.close()
                        return@runOnUiThread
                    }
                    bindPdf(engine)
                }
            } catch (_: PdfPasswordException) {
                runOnUiThread { showError(getString(R.string.error_pdf_password)) }
            } catch (_: PdfCorruptException) {
                runOnUiThread { showError(getString(R.string.error_pdf_corrupt)) }
            } catch (_: SecurityException) {
                runOnUiThread { showError(getString(R.string.error_pdf_password)) }
            } catch (_: Exception) {
                runOnUiThread { showError(getString(R.string.error_cannot_open)) }
            }
        }
    }

    private fun bindPdf(engine: PdfRenderEngine) {
        pdfEngine = engine
        val adapter = PdfPageAdapter(
            engine = engine,
            pageWidthPx = { (pdfRecycler.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels) - dp(16) },
            invertProvider = { pdfInvert },
        )
        pdfAdapter = adapter
        pdfRecycler.layoutManager = LinearLayoutManager(this)
        pdfRecycler.adapter = adapter
        pdfRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                updatePageIndicator()
            }
        })
        pdfZoom.onScaleSettled = { scale ->
            val newScale = if (scale >= 1.6f) 2f else 1f
            if (adapter.renderScale != newScale) {
                adapter.renderScale = newScale
                adapter.notifyDataSetChanged()
            }
        }
        pdfContainer.visibility = View.VISIBLE
        txtContainer.visibility = View.GONE
        progress.visibility = View.GONE
        statusMessage.visibility = View.GONE
        currentPage = PageJump.clampPageNumber(currentPage, engine.pageCount)
        pdfRecycler.scrollToPosition(currentPage - 1)
        updatePageIndicator()
        applyPdfInvertToVisible()
    }

    private fun openTxt(uri: Uri) {
        showLoading()
        ioExecutor.execute {
            try {
                val declared = UriIo.sizeBytes(contentResolver, uri)
                if (declared != null && declared > TextLimits.MAX_BYTES) {
                    runOnUiThread {
                        showError(
                            getString(
                                R.string.error_txt_too_large,
                                TextLimits.formatSize(declared),
                                TextLimits.formatSize(TextLimits.MAX_BYTES.toLong()),
                            ),
                        )
                    }
                    return@execute
                }
                val (bytes, truncated) = UriIo.openStream(this, uri).use { stream ->
                    UriIo.readCapped(stream, TextLimits.MAX_BYTES)
                }
                if (truncated && (declared == null || declared > TextLimits.MAX_BYTES)) {
                    // If we could not know the size up front and still overflowed the hard cap, refuse.
                    if (bytes.size >= TextLimits.MAX_BYTES) {
                        runOnUiThread {
                            showError(
                                getString(
                                    R.string.error_txt_too_large,
                                    TextLimits.formatSize(TextLimits.MAX_BYTES.toLong()) + "+",
                                    TextLimits.formatSize(TextLimits.MAX_BYTES.toLong()),
                                ),
                            )
                        }
                        return@execute
                    }
                }
                val decoded = TextDecoder.decode(bytes)
                val warn = bytes.size >= TextLimits.WARN_BYTES
                runOnUiThread {
                    if (isDestroyed) return@runOnUiThread
                    bindTxt(decoded.text, warn, bytes.size)
                }
            } catch (_: Exception) {
                runOnUiThread { showError(getString(R.string.error_cannot_open)) }
            }
        }
    }

    private fun bindTxt(text: String, warnLarge: Boolean, byteCount: Int) {
        txtRaw = text
        txtContent.textSize = txtFontSp
        txtContent.setTextIsSelectable(true)
        applyTypeface()
        applyWrap()
        txtContent.text = text
        txtContainer.visibility = View.VISIBLE
        pdfContainer.visibility = View.GONE
        progress.visibility = View.GONE
        statusMessage.visibility = View.GONE
        if (warnLarge) {
            Toast.makeText(
                this,
                getString(R.string.warn_txt_truncated, TextLimits.formatSize(byteCount.toLong())),
                Toast.LENGTH_LONG,
            ).show()
        }
        txtContent.textSize = txtFontSp
    }

    private fun applyTypeface() {
        txtContent.typeface = if (txtMonospace) Typeface.MONOSPACE else Typeface.SANS_SERIF
    }

    private fun applyWrap() {
        if (txtWrap) {
            txtHorizontalScroll.isHorizontalScrollBarEnabled = false
            txtContent.setHorizontallyScrolling(false)
            txtContent.layoutParams = txtContent.layoutParams.apply {
                width = FrameLayout.LayoutParams.MATCH_PARENT
            }
        } else {
            txtHorizontalScroll.isHorizontalScrollBarEnabled = true
            txtContent.setHorizontallyScrolling(true)
            txtContent.layoutParams = txtContent.layoutParams.apply {
                width = FrameLayout.LayoutParams.WRAP_CONTENT
            }
        }
        txtContent.requestLayout()
    }

    private fun changeFont(delta: Float) {
        txtFontSp = (txtFontSp + delta).coerceIn(Prefs.MIN_FONT_SP, Prefs.MAX_FONT_SP)
        Prefs.setFontSizeSp(this, txtFontSp)
        txtContent.textSize = txtFontSp
    }

    private fun toggleSearchBar(show: Boolean) {
        searchBar.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            searchInput.requestFocus()
        } else {
            search.clear()
            searchInput.setText("")
            txtContent.text = txtRaw
            searchCount.text = getString(R.string.search_none)
        }
    }

    private fun runSearch(query: String) {
        search.search(txtRaw, query)
        highlightMatches()
        updateSearchCount()
        scrollToCurrentMatch()
    }

    private fun moveSearch(direction: Int) {
        if (search.matchCount == 0) return
        if (direction >= 0) search.next() else search.previous()
        highlightMatches()
        updateSearchCount()
        scrollToCurrentMatch()
    }

    private fun highlightMatches() {
        if (search.query.isEmpty() || search.matchCount == 0) {
            txtContent.text = txtRaw
            return
        }
        val spannable = SpannableString(txtRaw)
        val normal = getColor(R.color.search_match)
        val active = getColor(R.color.search_match_active)
        search.matches.forEachIndexed { index, match ->
            val color = if (index == search.currentIndex) active else normal
            spannable.setSpan(
                BackgroundColorSpan(color),
                match.start,
                match.end,
                Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
            )
        }
        txtContent.text = spannable
    }

    private fun updateSearchCount() {
        searchCount.text = if (search.matchCount == 0) {
            getString(R.string.search_none)
        } else {
            getString(R.string.search_count, search.displayIndex, search.matchCount)
        }
    }

    private fun scrollToCurrentMatch() {
        val match = search.currentMatch ?: return
        txtContent.post {
            val layout = txtContent.layout ?: return@post
            val line = layout.getLineForOffset(match.start)
            val y = layout.getLineTop(line)
            txtVerticalScroll.smoothScrollTo(0, y)
            val x = layout.getPrimaryHorizontal(match.start).toInt()
            txtHorizontalScroll.smoothScrollTo(x, 0)
        }
    }

    private fun copyAll() {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(displayName, txtRaw))
        Toast.makeText(this, R.string.copied_all, Toast.LENGTH_SHORT).show()
    }

    private fun shareFile() {
        val uri = fileUri ?: return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeType ?: if (fileKind == FileKind.PDF) "application/pdf" else "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri(displayName, uri)
        }
        startActivity(Intent.createChooser(send, getString(R.string.share_chooser)))
    }

    private fun printPdf() {
        val uri = fileUri ?: return
        val manager = getSystemService(PrintManager::class.java)
        val job = displayName.ifBlank { getString(R.string.print_job_name) }
        manager.print(job, PdfPrintAdapter(this, uri, job), PrintAttributes.Builder().build())
    }

    private fun togglePdfInvert() {
        pdfInvert = !pdfInvert
        Prefs.setPdfInvert(this, pdfInvert)
        applyPdfInvertToVisible()
        pdfAdapter?.notifyDataSetChanged()
    }

    private fun applyPdfInvertToVisible() {
        val filter = if (pdfInvert) {
            ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        -1f, 0f, 0f, 0f, 255f,
                        0f, -1f, 0f, 0f, 255f,
                        0f, 0f, -1f, 0f, 255f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                ),
            )
        } else {
            null
        }
        for (i in 0 until pdfRecycler.childCount) {
            val image = pdfRecycler.getChildAt(i).findViewById<android.widget.ImageView>(R.id.pageImage)
            image?.colorFilter = filter
        }
    }

    private fun updatePageIndicator() {
        val engine = pdfEngine ?: return
        val lm = pdfRecycler.layoutManager as? LinearLayoutManager ?: return
        val first = lm.findFirstVisibleItemPosition()
        if (first >= 0) {
            currentPage = first + 1
        }
        pageIndicator.text = getString(R.string.page_indicator, currentPage, engine.pageCount)
    }

    private fun showJumpDialog() {
        val engine = pdfEngine ?: return
        val input = layoutInflater.inflate(R.layout.dialog_jump_page, null)
        val edit = input.findViewById<EditText>(R.id.jumpPageInput)
        edit.setText(currentPage.toString())
        edit.setSelection(edit.text.length)
        AlertDialog.Builder(this)
            .setTitle(R.string.jump_to_page_title)
            .setView(input)
            .setPositiveButton(R.string.action_ok) { _, _ ->
                val page = PageJump.parseAndClamp(edit.text?.toString(), engine.pageCount)
                if (page == null) {
                    Toast.makeText(
                        this,
                        getString(R.string.jump_to_page_invalid, engine.pageCount),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    currentPage = page
                    pdfRecycler.scrollToPosition(page - 1)
                    updatePageIndicator()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun showLoading() {
        progress.visibility = View.VISIBLE
        statusMessage.visibility = View.GONE
        pdfContainer.visibility = View.GONE
        txtContainer.visibility = View.GONE
        searchBar.visibility = View.GONE
    }

    private fun showError(message: String) {
        progress.visibility = View.GONE
        pdfContainer.visibility = View.GONE
        txtContainer.visibility = View.GONE
        statusMessage.visibility = View.VISIBLE
        statusMessage.text = message
        toolbar.title = displayName.ifBlank { getString(R.string.app_name) }
    }

    private fun closePdf() {
        pdfRecycler.adapter = null
        pdfAdapter = null
        pdfEngine?.close()
        pdfEngine = null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val STATE_PAGE = "page"
        private const val STATE_TXT = "txt"
    }
}
