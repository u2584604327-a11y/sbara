package app.barapause.mobile

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView

internal object DurationPicker {
    fun label(context: Context, seconds: Int): String {
        val minutes = seconds / 60
        val residual = seconds % 60
        val m = "$minutes " + L10n.t(context, "minute")
        val s = "$residual " + L10n.t(context, "seconds")
        return when { minutes == 0 -> s; residual == 0 -> m; else -> "$m $s" }
    }

    fun recent(context: Context, scope: String): Int? =
        context.getSharedPreferences("duration_ui", Context.MODE_PRIVATE)
            .getInt(scope, 0).takeIf { it > 0 }

    fun remember(context: Context, scope: String, seconds: Int) {
        context.getSharedPreferences("duration_ui", Context.MODE_PRIVATE)
            .edit().putInt(scope, seconds).apply()
    }

    fun show(
        activity: Activity,
        title: String,
        scope: String,
        unitSeconds: Int,
        allowed: IntRange,
        presets: List<Int>,
        currentSeconds: Int,
        rememberOnSave: Boolean = true,
        saved: (Int) -> Unit
    ) {
        fun tr(key: String) = L10n.t(activity, key)
        val bounds = (allowed.first * unitSeconds)..(allowed.last * unitSeconds)
        val recent = recent(activity, scope)?.takeIf { it in bounds }
        val choices = (listOf(currentSeconds) + listOfNotNull(recent) + presets.map { it * unitSeconds })
            .filter { it in bounds }.distinct()
        val units = if (unitSeconds == 60) tr("minute") else tr("seconds")
        val hint = "${allowed.first}–${allowed.last} $units"
        val container = Ui.column(activity)
        val group = RadioGroup(activity)
        container.addView(group)
        for (seconds in choices) {
            group.addView(RadioButton(activity).apply {
                id = View.generateViewId()
                tag = seconds
                val suffix = when (seconds) {
                    currentSeconds -> " · " + tr("duration_current")
                    recent -> " · " + tr("duration_recent")
                    else -> ""
                }
                text = label(activity, seconds) + suffix
            })
        }
        val customId = View.generateViewId()
        group.addView(RadioButton(activity).apply {
            id = customId
            text = tr("duration_custom") + " · " + units
        })
        val input = EditText(activity).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            this.hint = hint
            contentDescription = tr("duration_custom") + " · " + hint
            setText((currentSeconds / unitSeconds).coerceIn(allowed).toString())
            setSelectAllOnFocus(true)
        }
        container.addView(input, LinearLayout.LayoutParams(-1,-2))
        val scroll = ScrollView(activity).apply { addView(container) }
        val dialog = AlertDialog.Builder(activity).setTitle(title).setView(scroll)
            .setNegativeButton(tr("cancel"), null).setPositiveButton(tr("save"), null).create()
        group.setOnCheckedChangeListener { _, id ->
            input.visibility = if (id == customId) View.VISIBLE else View.GONE
            input.error = null
        }
        group.check(if (choices.isEmpty()) customId else group.getChildAt(0).id)
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val selected = if (group.checkedRadioButtonId == customId) {
                    val value = input.text.toString().trim().toIntOrNull()
                    if (value == null || value !in allowed) {
                        input.error = hint
                        input.requestFocus()
                        return@setOnClickListener
                    }
                    value * unitSeconds
                } else {
                    group.findViewById<RadioButton>(group.checkedRadioButtonId)?.tag as? Int
                        ?: return@setOnClickListener
                }
                dialog.dismiss()
                if (rememberOnSave) remember(activity, scope, selected)
                saved(selected)
            }
        }
        dialog.show()
    }
}
