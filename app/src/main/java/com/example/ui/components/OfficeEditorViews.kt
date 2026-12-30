package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.FieldCodec
import com.example.data.model.LetterProject
import com.example.data.model.TemplateField
import org.json.JSONObject

/**
 * Helper to turn `{{key}}` tags inside HTML into editable blue var-pill spans for the Office editor.
 */
fun htmlWithOfficePills(project: LetterProject): String {
    val labelMap = project.fields.associate { it.key to it.label }
    val rawHtml = if (project.htmlContent.isNotBlank()) {
        project.htmlContent
    } else {
        buildString {
            if (project.letterheadTitle.isNotBlank()) {
                append("""<p style="text-align:center;margin:0 0 2pt;"><strong><span style="font-size:15pt;">${escHtml(project.letterheadTitle.uppercase())}</span></strong></p>""")
                if (project.letterheadSubtitle.isNotBlank()) {
                    append("""<p style="text-align:center;margin:0 0 2pt;"><span style="color:#1d4ed8;font-weight:bold;">${escHtml(project.letterheadSubtitle)}</span></p>""")
                }
                if (project.letterheadAddress.isNotBlank()) {
                    append("""<p style="text-align:center;margin:0 0 10pt;border-bottom:2px solid #0f172a;padding-bottom:6pt;"><span style="font-size:9.5pt;color:#475569;">${escHtml(project.letterheadAddress)}</span></p>""")
                }
            }
            project.bodyTemplate.split("\n").forEach { line ->
                if (line.isBlank()) append("<p><br/></p>")
                else append("<p>${escHtml(line)}</p>")
            }
        }
    }

    val re = Regex("""(<span class="var-pill"[\s\S]*?</span>|<[^>]+>)|(\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\})""")
    return re.replace(rawHtml) { m ->
        if (m.groupValues[1].isNotEmpty()) return@replace m.value
        val key = FieldCodec.sanitizeKey(m.groupValues[3])
        val label = labelMap[key] ?: FieldCodec.keyToLabel(key)
        """<span class="var-pill" contenteditable="false" data-key="${escHtml(key)}">${escHtml(label)}</span>"""
    }
}

/**
 * Helper to build merged A4 preview HTML (exact logos, tables, fonts, alignment, blue highlights).
 */
fun buildMergedPreviewHtml(
    project: LetterProject,
    row: Map<String, String>,
    highlightValues: Boolean
): String {
    val labelMap = project.fields.associate { it.key to it.label }
    val rawHtml = if (project.htmlContent.isNotBlank()) {
        project.htmlContent
    } else {
        htmlWithOfficePills(project).replace(
            Regex("""<span class="var-pill"[^>]*data-key="([^"]+)"[^>]*>[\s\S]*?</span>""")
        ) { "{{${it.groupValues[1]}}}" }
    }

    val re = Regex("""(<[^>]+>)|(\{\{\s*([a-zA-Z0-9_\- ]+?)\s*\}\})""")
    val merged = re.replace(rawHtml) { m ->
        if (m.groupValues[1].isNotEmpty()) return@replace m.value
        val key = FieldCodec.sanitizeKey(m.groupValues[3])
        val value = row[key]?.trim()
        if (!value.isNullOrEmpty()) {
            if (highlightValues) {
                """<span style="background:#dbeafe;color:#1e3a8a;font-weight:600;padding:0 3px;border-radius:3px;">${escHtml(value)}</span>"""
            } else escHtml(value)
        } else {
            val lbl = labelMap[key] ?: FieldCodec.keyToLabel(key)
            """<span style="background:#fffbeb;color:#d97706;font-weight:700;padding:0 4px;border-radius:3px;">[${escHtml(lbl)}]</span>"""
        }
    }

    val pad = project.pageMarginCss ?: "18pt 16pt"
    return """<!DOCTYPE html>
<html lang="id"><head><meta charset="UTF-8"/><meta name="viewport" content="width=device-width,initial-scale=1.0"/>
<style>
  body { margin:0; padding:$pad; background:#fff; color:#0f172a; font-family:Georgia,serif; font-size:12.5px; line-height:1.55; word-wrap:break-word; }
  p { margin:0 0 4pt; }
  img { max-width:100%; height:auto; }
  table { width:100%; border-collapse:collapse; margin:6pt 0; }
  td, th { vertical-align:top; padding:4pt 5pt; }
  .doc-header { margin-bottom:10pt; }
  .doc-footer { margin-top:12pt; border-top:1px solid #e2e8f0; padding-top:6pt; }
</style></head><body>$merged</body></html>"""
}

class OfficeEditorController {
    internal var webView: WebView? = null

    fun insertChip(key: String, label: String) {
        val k = JSONObject.quote(key)
        val l = JSONObject.quote(label)
        webView?.post {
            webView?.evaluateJavascript("window.SuratOffice && window.SuratOffice.insertFieldChip($k, $l);", null)
        }
    }

    fun reloadHtml(html: String) {
        val quoted = JSONObject.quote(html)
        webView?.post {
            webView?.evaluateJavascript("window.SuratOffice && window.SuratOffice.loadHtml($quoted);", null)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficeRichEditorWebView(
    project: LetterProject,
    controller: OfficeEditorController,
    reloadToken: Int = 0,
    onContentChanged: (plain: String, html: String) -> Unit,
    onRequestMarkBlue: (selectedText: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestChanged by rememberUpdatedState(onContentChanged)
    val latestMarkBlue by rememberUpdatedState(onRequestMarkBlue)
    val latestProject by rememberUpdatedState(project)
    var loadedProjectId by remember { mutableStateOf<Long?>(null) }
    var lastReloadToken by remember { mutableStateOf(reloadToken) }
    var pageReady by remember { mutableStateOf(false) }

    LaunchedEffect(project.id, pageReady, reloadToken) {
        if (pageReady && (loadedProjectId != project.id || lastReloadToken != reloadToken)) {
            val html = htmlWithOfficePills(latestProject)
            val quoted = JSONObject.quote(html)
            controller.webView?.evaluateJavascript("window.SuratOffice && window.SuratOffice.loadHtml($quoted);", null)
            loadedProjectId = project.id
            lastReloadToken = reloadToken
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.builtInZoomControls = false
                settings.displayZoomControls = false
                addJavascriptInterface(
                    object {
                        @JavascriptInterface
                        fun onContentChanged(plain: String, html: String) {
                            post { latestChanged(plain, html) }
                        }

                        @JavascriptInterface
                        fun onRequestMarkBlue(selected: String) {
                            post { latestMarkBlue(selected) }
                        }
                    },
                    "AndroidBridge"
                )
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        pageReady = true
                        val html = htmlWithOfficePills(latestProject)
                        val quoted = JSONObject.quote(html)
                        view?.evaluateJavascript("window.SuratOffice && window.SuratOffice.loadHtml($quoted);", null)
                        loadedProjectId = latestProject.id
                    }
                }
                loadUrl("file:///android_asset/office_editor.html")
                controller.webView = this
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RichHtmlPreviewWebView(
    html: String,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
                settings.javaScriptEnabled = false
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = true
                setBackgroundColor(android.graphics.Color.WHITE)
                loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        }
    )
}

private fun escHtml(s: String): String = s
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
