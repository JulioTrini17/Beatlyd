package com.beatlyd.widgets

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.lifecycle.lifecycleScope
import com.beatlyd.R
import kotlinx.coroutines.launch

class WidgetConfigurationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId)?.provider
        val widget = widgetFor(provider)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID || widget == null) {
            finish()
            return
        }
        val id = GlanceAppWidgetManager(this).getGlanceIdBy(widgetId)
        lifecycleScope.launch {
            val prefs = androidx.glance.appwidget.state.getAppWidgetState(
                this@WidgetConfigurationActivity, androidx.glance.state.PreferencesGlanceStateDefinition, id
            )
            val defaultTheme = when (widget) {
                is BeatlydTextWidget, is BeatlydTextImageWidget -> "transparent"
                is BeatlydMd5Widget -> "cover"
                is BeatlydCardWidget -> "light"
                is BeatlydMd3Widget, is BeatlydMd4Widget -> "classic"
                else -> "dynamic"
            }
            setContent {
                val dark = isSystemInDarkTheme()
                val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
                    if (dark) dynamicDarkColorScheme(this@WidgetConfigurationActivity) else dynamicLightColorScheme(this@WidgetConfigurationActivity)
                } else if (dark) darkColorScheme() else lightColorScheme()
                MaterialTheme(colorScheme = scheme) {
                    var theme by remember { mutableStateOf(prefs[WidgetTheme] ?: defaultTheme) }
                    var accent by remember { mutableIntStateOf(prefs[WidgetAccent] ?: 0xFF4268BD.toInt()) }
                    var art by remember { mutableStateOf(prefs[WidgetShowArt] ?: true) }
                    var controls by remember { mutableStateOf(prefs[WidgetShowControls] ?: (widget !is BeatlydTextWidget)) }
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.widget_editor_title), style = MaterialTheme.typography.headlineMedium)
                            Text(stringResource(R.string.widget_editor_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(stringResource(R.string.widget_editor_style), style = MaterialTheme.typography.titleMedium)
                            val options = listOf(
                                "dynamic" to R.string.widget_theme_dynamic, "classic" to R.string.widget_theme_classic,
                                "light" to R.string.widget_theme_light, "custom" to R.string.widget_theme_custom,
                                "transparent" to R.string.widget_theme_transparent, "cover" to R.string.widget_theme_cover
                            )
                            options.forEach { (key, label) ->
                                Surface(modifier = Modifier.fillMaxWidth().clickable { theme = key },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (theme == key) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
                                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        RadioButton(selected = theme == key, onClick = { theme = key })
                                        Spacer(Modifier.width(12.dp))
                                        Text(stringResource(label))
                                    }
                                }
                            }
                            if (theme == "custom") {
                                Text(stringResource(R.string.widget_accent), style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(0xFF4268BD, 0xFF008577, 0xFFB44778, 0xFFCB6033, 0xFF7956B5).forEach { value ->
                                        val color = Color(value)
                                        Box(Modifier.size(38.dp).background(color, CircleShape).clickable { accent = color.toArgb() },
                                            contentAlignment = Alignment.Center) {
                                            if (accent == color.toArgb()) Text("\u2713", color = Color.White)
                                        }
                                    }
                                }
                                val color = Color(accent)
                                listOf(R.string.widget_red to color.red, R.string.widget_green to color.green, R.string.widget_blue to color.blue)
                                    .forEachIndexed { index, (label, value) ->
                                        Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
                                        Slider(value = value, onValueChange = {
                                            accent = Color(if (index == 0) it else color.red, if (index == 1) it else color.green,
                                                if (index == 2) it else color.blue).toArgb()
                                        })
                                    }
                            }
                            HorizontalDivider()
                            WidgetSwitch(stringResource(R.string.widget_show_art), art) { art = it }
                            WidgetSwitch(stringResource(R.string.widget_show_controls), controls) { controls = it }
                            Button(onClick = {
                                lifecycleScope.launch {
                                    updateAppWidgetState(this@WidgetConfigurationActivity, id) { state ->
                                        state[WidgetTheme] = theme
                                        state[WidgetAccent] = accent
                                        state[WidgetShowArt] = art
                                        state[WidgetShowControls] = controls
                                        state.remove(androidx.datastore.preferences.core.booleanPreferencesKey("widget_show_progress"))
                                    }
                                    widget.update(this@WidgetConfigurationActivity, id)
                                    setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                                    finish()
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.widget_save)) }
                        }
                    }
                }
            }
        }
    }

    private fun widgetFor(provider: ComponentName?): BeatlydWidget? = when (provider?.className) {
        BeatlydWidgetReceiver::class.java.name -> BeatlydWidget()
        BeatlydCardWidgetReceiver::class.java.name -> BeatlydCardWidget()
        BeatlydMd5WidgetReceiver::class.java.name -> BeatlydMd5Widget()
        BeatlydTextImageWidgetReceiver::class.java.name -> BeatlydTextImageWidget()
        BeatlydTextWidgetReceiver::class.java.name -> BeatlydTextWidget()
        BeatlydPixelSmallReceiver::class.java.name -> BeatlydPixelSmallWidget()
        BeatlydPixelBarReceiver::class.java.name -> BeatlydPixelBarWidget()
        BeatlydPixelWideReceiver::class.java.name -> BeatlydPixelWideWidget()
        BeatlydMd4WidgetReceiver::class.java.name -> BeatlydMd4Widget()
        BeatlydMd3WidgetReceiver::class.java.name -> BeatlydMd3Widget()
        else -> null
    }
}

@Composable
private fun WidgetSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
