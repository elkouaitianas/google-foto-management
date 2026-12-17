package it.anas.fotopulizia

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.IntentSender
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import it.anas.fotopulizia.logic.LogEntry
import it.anas.fotopulizia.logic.LogFormat
import it.anas.fotopulizia.logic.LogState
import it.anas.fotopulizia.logic.Operation
import it.anas.fotopulizia.logic.PathLogic
import it.anas.fotopulizia.logic.PendingCodec
import it.anas.fotopulizia.logic.PendingItem
import it.anas.fotopulizia.logic.PendingOp
import it.anas.fotopulizia.logic.SelectionLogic
import it.anas.fotopulizia.logic.SizeFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private enum class Access { NONE, PARTIAL, FULL }

    companion object {
        private const val REQ_PERM = 1
        private const val REQ_OP = 2
        private const val STATE_PENDING = "pending"
        private const val STATE_SELECTED = "selected"
        private const val LIST_LIMIT = 30

        // Lavoro su disco e su MediaStore sempre fuori dal thread principale.
        private val io: ExecutorService = Executors.newSingleThreadExecutor()
        private val thumbs: ExecutorService = Executors.newFixedThreadPool(3)
        private val main = Handler(Looper.getMainLooper())

        // L'istanza corrente: i lavori in background riportano qui anche dopo una rotazione.
        @Volatile private var instance: MainActivity? = null
        @Volatile private var lastOutcome: String = ""
    }

    private lateinit var accessText: TextView
    private lateinit var grantBtn: Button
    private lateinit var counterText: TextView
    private lateinit var trashBtn: Button
    private lateinit var restoreBtn: Button
    private lateinit var albumBtn: Button
    private lateinit var backBtn: Button
    private lateinit var outcomeText: TextView
    private lateinit var listBox: LinearLayout

    private var items: List<MediaItem> = emptyList()
    private var selected: List<String> = emptyList()
    private var restorableTrash: List<LogEntry> = emptyList()
    private var restorableMoves: List<LogEntry> = emptyList()
    private var access: Access = Access.NONE
    private var busy = false
    private var dialog: AlertDialog? = null

    @Volatile private var pending: PendingOp? = null

    // ---------------------------------------------------------------- ciclo di vita

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        instance = this
        buildUi()
        if (savedInstanceState != null) {
            pending = savedInstanceState.getString(STATE_PENDING)?.let { PendingCodec.decode(it) }
            selected = savedInstanceState.getStringArrayList(STATE_SELECTED)?.toList() ?: emptyList()
            busy = pending != null
        } else {
            // Avvio a freddo con un'operazione rimasta in sospeso su disco: nessuna risposta arrivera'.
            val ctx = applicationContext
            io.execute { recoverOrphan(ctx) }
        }
        outcomeText.text = if (lastOutcome.isEmpty()) getString(R.string.outcome_none) else lastOutcome
        updateButtons()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        pending?.let { outState.putString(STATE_PENDING, PendingCodec.encode(it)) }
        outState.putStringArrayList(STATE_SELECTED, ArrayList(selected))
    }

    override fun onDestroy() {
        dialog?.dismiss()
        dialog = null
        if (instance === this) instance = null
        super.onDestroy()
    }

    // ---------------------------------------------------------------- UI

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun makeText(sizeSp: Float, bold: Boolean = false): TextView = TextView(this).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun bigButton(label: Int, onClick: () -> Unit): Button = Button(this).apply {
        setText(label)
        minimumHeight = dp(56)
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(8) }
    }

    private fun buildUi() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(32))
        }

        content.addView(makeText(22f, true).apply { setText(R.string.app_name) })
        content.addView(makeText(16f).apply {
            setText(R.string.instructions)
            setPadding(0, dp(12), 0, dp(12))
        })

        accessText = makeText(16f, true).apply { setPadding(0, dp(8), 0, dp(4)) }
        content.addView(accessText)
        grantBtn = bigButton(R.string.btn_grant) { requestAccess() }
        content.addView(grantBtn)
        content.addView(bigButton(R.string.btn_settings) { openAppSettings() })

        counterText = makeText(18f, true).apply { setPadding(0, dp(20), 0, dp(4)) }
        content.addView(counterText)

        trashBtn = bigButton(R.string.btn_trash) { onTrashClicked() }
        restoreBtn = bigButton(R.string.btn_restore) { onRestoreClicked() }
        albumBtn = bigButton(R.string.btn_album) { onAlbumClicked() }
        backBtn = bigButton(R.string.btn_back) { onBackClicked() }
        content.addView(trashBtn)
        content.addView(restoreBtn)
        content.addView(albumBtn)
        content.addView(backBtn)
        content.addView(bigButton(R.string.btn_share) { shareLog() })

        outcomeText = makeText(15f).apply {
            setPadding(0, dp(16), 0, dp(16))
            setTextIsSelectable(true)
        }
        content.addView(outcomeText)

        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(listBox)

        val scroll = ScrollView(this).apply {
            clipToPadding = false
            addView(content)
            // targetSdk 35: la finestra e' a tutto schermo, quindi applichiamo gli inset delle barre di sistema.
            setOnApplyWindowInsetsListener { v, insets ->
                val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                v.setPadding(b.left, b.top, b.right, b.bottom)
                WindowInsets.CONSUMED
            }
        }
        setContentView(scroll)
    }

    private fun updateAccessUi() {
        when (access) {
            Access.NONE -> {
                accessText.setText(R.string.access_none)
                grantBtn.visibility = View.VISIBLE
                grantBtn.setText(R.string.btn_grant)
            }
            Access.PARTIAL -> {
                accessText.setText(R.string.access_partial)
                grantBtn.visibility = View.VISIBLE
                grantBtn.setText(R.string.btn_change_selection)
            }
            Access.FULL -> {
                accessText.setText(R.string.access_full)
                grantBtn.visibility = View.GONE
            }
        }
    }

    private fun updateCounter() {
        val byKey = items.associateBy { it.key }
        val bytes = selected.sumOf { byKey[it]?.sizeBytes ?: 0L }
        counterText.text = getString(
            R.string.counter, selected.size, SelectionLogic.MAX_SELECTED, SizeFormat.format(bytes)
        )
    }

    private fun updateButtons() {
        updateCounter()
        val canSelectOp = !busy && access != Access.NONE && SelectionLogic.canOperate(selected.size)
        trashBtn.isEnabled = canSelectOp
        albumBtn.isEnabled = canSelectOp
        val trashBatch = SelectionLogic.limitBatch(restorableTrash).size
        val moveBatch = SelectionLogic.limitBatch(restorableMoves).size
        restoreBtn.text = getString(R.string.btn_restore, trashBatch)
        backBtn.text = getString(R.string.btn_back, moveBatch)
        restoreBtn.isEnabled = !busy && trashBatch > 0
        backBtn.isEnabled = !busy && moveBatch > 0
    }

    private fun rebuildList() {
        listBox.removeAllViews()
        if (items.isEmpty()) {
            listBox.addView(makeText(16f).apply { setText(R.string.list_empty) })
            return
        }
        val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.ITALY)
        val sel = TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, sel, true)
        val resolver = applicationContext.contentResolver

        for (item in items) {
            val box = CheckBox(this).apply {
                isChecked = item.key in selected
                contentDescription = item.displayName
                minimumWidth = dp(48)
                minimumHeight = dp(48)
            }
            val thumb = ImageView(this).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                setBackgroundColor(0x33808080)
                tag = item.key
                layoutParams = LinearLayout.LayoutParams(dp(72), dp(72)).apply {
                    marginStart = dp(4)
                    marginEnd = dp(12)
                }
            }
            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                addView(makeText(16f, true).apply { text = (if (item.isVideo) "\u25B6 " else "") + item.displayName })
                addView(makeText(14f).apply {
                    text = fmt.format(Date(item.dateMillis)) + " · " + SizeFormat.format(item.sizeBytes)
                })
                addView(makeText(14f).apply { text = item.relativePath.ifEmpty { "-" } })
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(80)
                setPadding(0, dp(6), 0, dp(6))
                isClickable = true
                setBackgroundResource(sel.resourceId)
                addView(box)
                addView(thumb)
                addView(texts)
            }
            val toggle = { onToggle(item, box) }
            box.setOnClickListener { toggle() }
            row.setOnClickListener { toggle() }
            listBox.addView(row)
            listBox.addView(View(this).apply {
                setBackgroundColor(0x33808080)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
            })

            thumbs.execute {
                val bmp = MediaAccess.loadThumb(resolver, item.uri)
                if (bmp != null) main.post { if (thumb.tag == item.key) thumb.setImageBitmap(bmp) }
            }
        }
    }

    private fun onToggle(item: MediaItem, box: CheckBox) {
        if (busy) {
            box.isChecked = item.key in selected
            return
        }
        val r = SelectionLogic.toggle(selected, item.key)
        selected = r.selection
        box.isChecked = item.key in selected
        if (r.rejected) {
            Toast.makeText(this, getString(R.string.limit_reached, SelectionLogic.MAX_SELECTED), Toast.LENGTH_SHORT).show()
        }
        updateButtons()
    }

    // ---------------------------------------------------------------- permessi

    private fun currentAccess(): Access {
        fun granted(p: String) = checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
        return when {
            granted(Manifest.permission.READ_MEDIA_IMAGES) && granted(Manifest.permission.READ_MEDIA_VIDEO) -> Access.FULL
            Build.VERSION.SDK_INT >= 34 && granted(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) -> Access.PARTIAL
            else -> Access.NONE
        }
    }

    private fun requestAccess() {
        val perms = if (Build.VERSION.SDK_INT >= 34) {
            arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
        } else {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
        }
        requestPermissions(perms, REQ_PERM)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_PERM) refresh()
    }

    private fun openAppSettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            )
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_share_app, Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------------------------------------------------------- aggiornamento elenco

    /** Rilegge permessi, elenco recente e registro (su thread in background). */
    private fun refresh() {
        val ctx = applicationContext
        val acc = currentAccess()
        io.execute {
            val list = if (acc != Access.NONE) MediaAccess.queryRecent(ctx.contentResolver, LIST_LIMIT) else emptyList()
            val entries = LogStore.readAll(ctx)
            val rt = LogState.restorableTrashed(entries)
            val rm = LogState.restorableMoved(entries)
            main.post { instance?.applyRefresh(acc, list, rt, rm) }
        }
    }

    private fun applyRefresh(acc: Access, list: List<MediaItem>, rt: List<LogEntry>, rm: List<LogEntry>) {
        access = acc
        items = list
        selected = SelectionLogic.sanitize(selected, list.map { it.key }.toSet())
        restorableTrash = rt
        restorableMoves = rm
        updateAccessUi()
        rebuildList()
        updateButtons()
    }

    // ---------------------------------------------------------------- azioni

    private fun selectedItems(): List<MediaItem> {
        val byKey = items.associateBy { it.key }
        return selected.mapNotNull { byKey[it] }
    }

    private fun confirm(op: Operation, messageRes: Int, names: List<String>, onYes: () -> Unit) {
        val list = names.joinToString("\n") { "\u2022 $it" }
        dialog?.dismiss()
        dialog = AlertDialog.Builder(this)
            .setTitle(Ops.label(applicationContext, op))
            .setMessage(getString(messageRes, names.size, list))
            .setPositiveButton(R.string.confirm_yes) { _, _ -> onYes() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun onTrashClicked() {
        val sel = selectedItems()
        if (!SelectionLogic.canOperate(sel.size)) return
        val pend = sel.map { PendingItem(it.key, it.displayName, it.sizeBytes, it.relativePath) }
        confirm(Operation.TRASH, R.string.confirm_trash_message, sel.map { it.displayName }) {
            startOperation(Operation.TRASH, pend)
        }
    }

    private fun onAlbumClicked() {
        val sel = selectedItems()
        if (!SelectionLogic.canOperate(sel.size)) return
        if (sel.any { !PathLogic.canMoveToAlbum(it.relativePath) }) {
            Toast.makeText(this, R.string.cannot_move, Toast.LENGTH_LONG).show()
            return
        }
        val pend = sel.map { PendingItem(it.key, it.displayName, it.sizeBytes, it.relativePath, PathLogic.ALBUM_PATH) }
        confirm(Operation.MOVE_ALBUM, R.string.confirm_album_message, sel.map { it.displayName }) {
            startOperation(Operation.MOVE_ALBUM, pend)
        }
    }

    private fun onRestoreClicked() {
        val batch = SelectionLogic.limitBatch(restorableTrash)
        if (batch.isEmpty()) return
        val pend = batch.map { PendingItem(it.uri, it.displayName, it.sizeBytes, it.relativePath) }
        confirm(Operation.RESTORE, R.string.confirm_restore_message, batch.map { it.displayName }) {
            startOperation(Operation.RESTORE, pend)
        }
    }

    private fun onBackClicked() {
        val batch = SelectionLogic.limitBatch(restorableMoves)
        if (batch.isEmpty()) return
        // relativePath nel registro = percorso originale; ora il file e' nell'album.
        val pend = batch.map { PendingItem(it.uri, it.displayName, it.sizeBytes, PathLogic.ALBUM_PATH, it.relativePath) }
        confirm(Operation.MOVE_BACK, R.string.confirm_back_message, batch.map { it.displayName }) {
            startOperation(Operation.MOVE_BACK, pend)
        }
    }

    private fun startOperation(op: Operation, pendItems: List<PendingItem>) {
        if (busy || pendItems.isEmpty() || pendItems.size > SelectionLogic.MAX_SELECTED) return
        busy = true
        outcomeText.setText(R.string.outcome_preparing)
        updateButtons()
        val ctx = applicationContext
        val initial = PendingOp(op, System.currentTimeMillis(), pendItems)
        io.execute {
            var current = initial
            try {
                val p = Ops.prefilter(ctx, initial)
                if (p == null) {
                    lastOutcome = ctx.getString(R.string.outcome_all_missing)
                    main.post { instance?.onOperationFinished() }
                    return@execute
                }
                current = p
                // Prima su disco, poi si apre la finestra di sistema.
                LogStore.writePending(ctx, p)
                val sender = Ops.buildSender(ctx, p)
                main.post { instance?.launch(p, sender) }
            } catch (e: Exception) {
                lastOutcome = try {
                    Ops.logFailure(ctx, current, e.javaClass.simpleName + ": " + (e.message ?: ""))
                } catch (e2: Exception) {
                    ctx.getString(R.string.outcome_log_failed, e2.javaClass.simpleName)
                }
                main.post { instance?.onOperationFinished() }
            }
        }
    }

    private fun launch(p: PendingOp, sender: IntentSender) {
        pending = p
        busy = true
        updateButtons()
        try {
            startIntentSenderForResult(sender, REQ_OP, null, 0, 0, 0)
        } catch (e: IntentSender.SendIntentException) {
            pending = null
            val ctx = applicationContext
            io.execute {
                lastOutcome = try {
                    Ops.logFailure(ctx, p, e.message ?: "SendIntentException")
                } catch (e2: Exception) {
                    ctx.getString(R.string.outcome_log_failed, e2.javaClass.simpleName)
                }
                main.post { instance?.onOperationFinished() }
            }
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_OP) return
        val outcome = if (resultCode == RESULT_OK) Outcome.OK else Outcome.CANCELED
        val inMemory = pending
        pending = null
        busy = true
        val ctx = applicationContext
        io.execute {
            lastOutcome = try {
                // Se la copia in memoria e' andata persa si usa quella su disco.
                val p = inMemory ?: LogStore.readPending(ctx)
                if (p == null) ctx.getString(R.string.outcome_no_pending) else Ops.process(ctx, p, outcome)
            } catch (e: Exception) {
                // Il file in sospeso resta su disco: verra' riletto al prossimo avvio.
                ctx.getString(R.string.outcome_log_failed, e.javaClass.simpleName)
            }
            main.post { instance?.onOperationFinished() }
        }
    }

    private fun onOperationFinished() {
        busy = false
        selected = emptyList()
        outcomeText.text = lastOutcome
        refresh()
    }

    private fun recoverOrphan(ctx: android.content.Context) {
        lastOutcome = try {
            val p = LogStore.readPending(ctx) ?: return
            Ops.process(ctx, p, Outcome.UNKNOWN)
        } catch (e: Exception) {
            ctx.getString(R.string.outcome_log_failed, e.javaClass.simpleName)
        }
        main.post { instance?.onOperationFinished() }
    }

    private fun shareLog() {
        val ctx = applicationContext
        io.execute {
            val entries = LogStore.readAll(ctx)
            main.post { instance?.doShare(entries) }
        }
    }

    private fun doShare(entries: List<LogEntry>) {
        if (entries.isEmpty()) {
            Toast.makeText(this, R.string.log_empty, Toast.LENGTH_SHORT).show()
            return
        }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.share_subject))
            putExtra(Intent.EXTRA_TEXT, LogFormat.report(entries))
        }
        try {
            startActivity(Intent.createChooser(send, getString(R.string.share_title)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_share_app, Toast.LENGTH_SHORT).show()
        }
    }
}
