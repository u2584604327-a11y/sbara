package app.barapause.mobile

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** A local, time-limited focus override that uses existing study-mode restrictions. */
class FocusActivity : Activity() {
    private lateinit var prefs:Prefs
    private lateinit var status:TextView
    private lateinit var quickStart: TextView
    private val handler=Handler(Looper.getMainLooper())
    private val refresh=object:Runnable {
        override fun run() {
            if(::status.isInitialized) updateStatus()
            handler.postDelayed(this,1000L)
        }
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        prefs=Prefs(this)
        Appearance.applyWindow(this)
        val root=Ui.column(this)
        root.addView(Ui.navHeader(this,L10n.t(this,"focus_title")))
        root.addView(Ui.text(this,L10n.t(this,"focus_explain"),14f))
        status=Ui.title(this,"")
        root.addView(status)
        val recent = DurationPicker.recent(this, "focus")?.takeIf { it in 300..10800 } ?: 1500
        val quick = Ui.button(this, quickLabel(recent)) {
            confirmStart((DurationPicker.recent(this, "focus")?.takeIf { it in 300..10800 } ?: 1500) / 60)
        }
        root.addView(quick)
        root.addView(Ui.button(this, L10n.t(this,"duration_choose")) {
            DurationPicker.show(this, L10n.t(this,"focus_title"), "focus", 60, 5..180,
                listOf(15, 25, 50, 90), DurationPicker.recent(this, "focus") ?: 1500,
                rememberOnSave = false) { confirmStart(it / 60) }
        })
        quickStart = quick
        root.addView(Ui.button(this,L10n.t(this,"focus_stop")) {
            if(prefs.isFocusActive()) {
                AlertDialog.Builder(this).setTitle(L10n.t(this,"focus_stop"))
                    .setMessage(L10n.t(this,"focus_stop_confirm"))
                    .setNegativeButton(L10n.t(this,"cancel"),null)
                    .setPositiveButton(L10n.t(this,"save")) { _,_ ->
                        prefs.stopFocus();updateStatus()
                    }.show()
            }
        })
        root.addView(Ui.section(this,L10n.t(this,"focus_priority")))
        root.addView(Ui.text(this,L10n.t(this,"focus_priority_explain"),14f))
        setContentView(ScrollView(this).apply {
            isFillViewport=true
            setBackgroundColor(Appearance.palette(this@FocusActivity).bg)
            addView(root)
        })
        updateStatus()
    }
    override fun onResume() { super.onResume(); handler.post(refresh) }
    override fun onPause() { handler.removeCallbacks(refresh);super.onPause() }
    private fun updateStatus() {
        val s=(prefs.focusRemainingMillis()+999L)/1000L
        status.text=if(s>0L) "%02d:%02d:%02d".format(java.util.Locale.ROOT,s/3600,(s/60)%60,s%60)
            else L10n.t(this,"focus_inactive")
    }
    private fun quickLabel(seconds: Int): String =
        L10n.t(this, "focus_start") + " · " + DurationPicker.label(this, seconds)

    private fun confirmStart(minutes:Int) {
        AlertDialog.Builder(this).setTitle(L10n.t(this,"focus_start"))
            .setMessage("$minutes "+L10n.t(this,"minute")+"\n"+L10n.t(this,"focus_confirm"))
            .setNegativeButton(L10n.t(this,"cancel"),null)
            .setPositiveButton(L10n.t(this,"save")) { _,_ -> prefs.startFocus(minutes)
                DurationPicker.remember(this, "focus", minutes * 60)
                quickStart.text = quickLabel(minutes * 60)
                updateStatus() }
            .show()
    }
}
