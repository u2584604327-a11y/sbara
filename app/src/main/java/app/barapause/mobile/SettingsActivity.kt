package app.barapause.mobile

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import java.util.Locale

class SettingsActivity : Activity() {
    private lateinit var page: ScrollView
    private lateinit var prefs: Prefs
    private var taps=0

    override fun onCreate(savedInstanceState:Bundle?) {
        super.onCreate(savedInstanceState)
        Appearance.applyWindow(this)
        prefs=Prefs(this)
        render()
    }
    private fun tr(s:String)=L10n.t(this,s)

    private fun render() {
        val root=Ui.column(this)
        root.addView(Ui.navHeader(this,tr("settings")))
        root.addView(Ui.section(this,tr("break")))
        root.addView(Ui.button(this,tr("break")+": "+fmtDuration(prefs.effectiveBreakSeconds())) {
            chooseDuration("break", prefs.effectiveBreakSeconds(), 60) { if(prefs.testMode) prefs.testBreakSeconds=it else prefs.breakSeconds=it;recreate() }
        })
        root.addView(Ui.button(this,tr("extension")+": "+fmtDuration(prefs.effectiveExtensionSeconds())) {
            chooseDuration("extension", prefs.effectiveExtensionSeconds(), 30) { if(prefs.testMode) prefs.testExtensionSeconds=it else prefs.extensionSeconds=it;recreate() }
        })
        root.addView(Ui.button(this,tr("extensions")+": ${prefs.maxExtensionsPerDay}") {
            val items=(0..5).map { it.toString() }.toTypedArray()
            AlertDialog.Builder(this).setTitle(tr("extensions")).setItems(items) { _,id ->
                prefs.maxExtensionsPerDay=id;recreate()
            }.show()
        })

        root.addView(Ui.section(this,tr("study")))
        root.addView(CheckBox(this).apply {
            text=tr("study_desc");textSize=16f;setTextColor(Appearance.palette(this@SettingsActivity).text)
            isChecked=prefs.studyModeEnabled
            setOnCheckedChangeListener { _,checked -> prefs.studyModeEnabled=checked }
        })
        root.addView(Ui.button(this,tr("start")+": "+clock(prefs.studyStartMinute)) {
            pickTime(prefs.studyStartMinute) { prefs.studyStartMinute=it;recreate() }
        })
        root.addView(Ui.button(this,tr("end")+": "+clock(prefs.studyEndMinute)) {
            pickTime(prefs.studyEndMinute) { prefs.studyEndMinute=it;recreate() }
        })
        root.addView(Ui.text(this,tr("window"),13f))
        root.addView(Ui.section(this,tr("appearance")))
        val themes=listOf("system","light","dark","eye")
        root.addView(Ui.button(this,tr("theme")+": "+tr(prefs.theme)) {
            val names=themes.map { tr(it) }.toTypedArray()
            AlertDialog.Builder(this).setTitle(tr("theme"))
                .setSingleChoiceItems(names,themes.indexOf(prefs.theme).coerceAtLeast(0)) { dialog,id ->
                    prefs.theme=themes[id];dialog.dismiss();recreate()
                }.show()
        })
        val langs=listOf("system","zh-Hans","zh-Hant","en","ja")
        val langKeys=listOf("language_system","language_zh","language_tw","language_en","language_ja")
        root.addView(Ui.button(this,tr("language")+": "+tr(langKeys[langs.indexOf(prefs.language).coerceAtLeast(0)])) {
            AlertDialog.Builder(this).setTitle(tr("language"))
                .setSingleChoiceItems(langKeys.map { tr(it) }.toTypedArray(),langs.indexOf(prefs.language).coerceAtLeast(0)) { dialog,id ->
                    prefs.language=langs[id];WidgetUpdater.refresh(this);dialog.dismiss();recreate()
                }.show()
        })
        root.addView(Ui.button(this,tr("popup_customize")) {
            startActivity(Intent(this,PopupSettingsActivity::class.java))
        })
        root.addView(Ui.section(this,tr("advanced")))
        root.addView(Ui.button(this,tr("focus_title")) { startActivity(Intent(this,FocusActivity::class.java)) })
        root.addView(Ui.button(this,tr("backup_title")) { startActivity(Intent(this,BackupActivity::class.java)) })
        val version=Ui.button(this,tr("version")) {
            taps++
            if(taps>=7) {
                taps=0
                prefs.testMode=!prefs.testMode
                Toast.makeText(this,if(prefs.testMode) tr("test_enabled") else tr("test_disabled"),Toast.LENGTH_SHORT).show()
                recreate()
            }
        }
        root.addView(version)
        if(prefs.testMode) root.addView(Ui.text(this,tr("test_warning"),14f))
        page=ScrollView(this).apply { isFillViewport=true;setBackgroundColor(Appearance.palette(this@SettingsActivity).bg);addView(root) }
        setContentView(page)
        page.post { page.scrollTo(0,prefs.savedScroll("settings")) }
    }

    override fun onPause() {
        if (::page.isInitialized) prefs.saveScroll("settings",page.scrollY)
        super.onPause()
    }

    private fun chooseDuration(key: String, currentSeconds: Int, maxMinutes: Int, save: (Int) -> Unit) {
        val testing = prefs.testMode
        DurationPicker.show(this, tr(key), if (testing) "test_$key" else key,
            if (testing) 1 else 60, if (testing) 15..60 else 1..maxMinutes,
            if (testing) listOf(15, 30, 45, 60) else listOf(1, 3, 5, 10, 15, 20, 30),
            currentSeconds, saved = save)
    }
    private fun fmtDuration(seconds: Int): String = DurationPicker.label(this, seconds)
    private fun pickTime(minute:Int,save:(Int)->Unit) =
        TimePickerDialog(this,{_,h,m->save(h*60+m)},minute/60,minute%60,true).show()
    private fun clock(x:Int):String=String.format(Locale.ROOT,"%02d:%02d",x/60,x%60)
}
