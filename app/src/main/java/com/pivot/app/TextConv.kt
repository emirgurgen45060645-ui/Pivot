package com.pivot.app

import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

enum class TFmt(val ext: String, val label: String) {
    TXT("txt", "TXT"), HTML("html", "HTML"), MD("md", "Markdown"), CSV("csv", "CSV"), JSON("json", "JSON");

    companion object {
        fun fromName(name: String): TFmt? = when (name.substringAfterLast('.', "").lowercase()) {
            "txt", "text", "log" -> TXT
            "html", "htm" -> HTML
            "md", "markdown" -> MD
            "csv", "tsv" -> CSV
            "json" -> JSON
            else -> null
        }
    }
}

class Table(val header: List<String>, val rows: List<List<String>>)

object TextConv {

    fun convert(input: String, from: TFmt, to: TFmt): String {
        val text = input.removePrefix("\uFEFF").replace("\r\n", "\n")
        if (from == to) return if (to == TFmt.JSON) jsonPretty(text) else text
        return when (to) {
            TFmt.CSV -> tableToCsv(toTable(text, from))
            TFmt.JSON -> tableToJson(toTable(text, from))
            TFmt.TXT -> when (from) {
                TFmt.CSV -> text
                TFmt.JSON -> jsonPretty(text)
                TFmt.HTML -> mdToText(htmlToMd(text))
                TFmt.MD -> mdToText(text)
                TFmt.TXT -> text
            }
            TFmt.MD -> when (from) {
                TFmt.TXT -> text
                TFmt.HTML -> htmlToMd(text)
                TFmt.CSV, TFmt.JSON -> tableToMd(toTable(text, from))
                TFmt.MD -> text
            }
            TFmt.HTML -> when (from) {
                TFmt.TXT -> txtToHtml(text)
                TFmt.MD -> mdToHtml(text)
                TFmt.CSV, TFmt.JSON -> htmlDoc(tableToHtml(toTable(text, from)))
                TFmt.HTML -> text
            }
        }
    }

    // ---------- Ortak tablo modeli ----------

    private fun toTable(text: String, from: TFmt): Table = when (from) {
        TFmt.CSV -> csvTable(text)
        TFmt.JSON -> jsonTable(text)
        TFmt.MD -> mdTable(text) ?: linesTable(text)
        TFmt.HTML -> htmlTable(text) ?: linesTable(mdToText(htmlToMd(text)))
        TFmt.TXT -> linesTable(text)
    }

    private fun linesTable(t: String): Table =
        Table(listOf("text"), t.split("\n").filter { it.isNotBlank() }.map { listOf(it.trim()) })

    private fun normalize(rows: List<List<String>>): Table {
        if (rows.isEmpty()) return Table(emptyList(), emptyList())
        val w = rows.maxOf { it.size }
        val norm = rows.map { r -> r + List(w - r.size) { "" } }
        val header = norm[0].mapIndexed { i, h -> if (h.isBlank()) "col${i + 1}" else h.trim() }
        return Table(header, norm.drop(1))
    }

    // ---------- CSV ----------

    private fun parseCsv(text: String): List<List<String>> {
        val first = text.lineSequence().firstOrNull() ?: ""
        val candidates = listOf(',', ';', '\t')
        var delim = candidates.maxByOrNull { d -> first.count { it == d } } ?: ','
        if (first.count { it == delim } == 0) delim = ','
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val sb = StringBuilder()
        var inQ = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQ) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        sb.append('"'); i++
                    } else inQ = false
                } else sb.append(c)
            } else if (c == '"') {
                inQ = true
            } else if (c == delim) {
                row.add(sb.toString()); sb.setLength(0)
            } else if (c == '\r') {
                // yoksay
            } else if (c == '\n') {
                row.add(sb.toString()); sb.setLength(0)
                rows.add(row); row = ArrayList()
            } else sb.append(c)
            i++
        }
        if (sb.isNotEmpty() || row.isNotEmpty()) {
            row.add(sb.toString()); rows.add(row)
        }
        return rows.filter { !(it.size == 1 && it[0].isEmpty()) }
    }

    private fun csvTable(text: String): Table = normalize(parseCsv(text))

    private fun tableToCsv(t: Table): String {
        fun q(s: String) =
            if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        val sb = StringBuilder()
        if (t.header.isNotEmpty()) sb.append(t.header.joinToString(",") { q(it) }).append("\n")
        for (r in t.rows) sb.append(r.joinToString(",") { q(it) }).append("\n")
        return sb.toString()
    }

    // ---------- JSON ----------

    private val numRe = Regex("^-?(0|[1-9]\\d*)(\\.\\d+)?$")

    private fun typed(s: String): Any {
        val v = s.trim()
        return when {
            v == "true" -> true
            v == "false" -> false
            v.length < 16 && numRe.matches(v) -> if (v.contains('.')) v.toDouble() else v.toLong()
            else -> s
        }
    }

    private fun tableToJson(t: Table): String {
        val keys = ArrayList<String>()
        for ((i, h) in t.header.withIndex()) {
            val base = if (h.isBlank()) "col${i + 1}" else h
            var k = base
            var n = 2
            while (keys.contains(k)) {
                k = base + "_" + n; n++
            }
            keys.add(k)
        }
        val arr = JSONArray()
        for (r in t.rows) {
            val o = JSONObject()
            for (i in keys.indices) o.put(keys[i], typed(r.getOrElse(i) { "" }))
            arr.put(o)
        }
        return arr.toString(2).replace("\\/", "/") + "\n"
    }

    private fun cell(x: Any?): String = if (x == null || x == JSONObject.NULL) "" else x.toString()

    private fun jsonTable(text: String): Table {
        val v = JSONTokener(text.trim()).nextValue()
        return when (v) {
            is JSONArray -> {
                val items = (0 until v.length()).map { v.get(it) }
                if (items.isNotEmpty() && items.all { it is JSONObject }) {
                    val keys = LinkedHashSet<String>()
                    for (o in items) {
                        val it2 = (o as JSONObject).keys()
                        while (it2.hasNext()) keys.add(it2.next())
                    }
                    val k = keys.toList()
                    Table(k, items.map { o -> k.map { key -> cell((o as JSONObject).opt(key)) } })
                } else {
                    Table(listOf("value"), items.map { listOf(cell(it)) })
                }
            }
            is JSONObject -> {
                val rows = ArrayList<List<String>>()
                val it2 = v.keys()
                while (it2.hasNext()) {
                    val key = it2.next()
                    rows.add(listOf(key, cell(v.opt(key))))
                }
                Table(listOf("key", "value"), rows)
            }
            else -> Table(listOf("value"), listOf(listOf(cell(v))))
        }
    }

    private fun jsonPretty(text: String): String {
        val v = JSONTokener(text.trim()).nextValue()
        val s = when (v) {
            is JSONObject -> v.toString(2)
            is JSONArray -> v.toString(2)
            else -> text
        }.replace("\\/", "/")
        return if (s.endsWith("\n")) s else s + "\n"
    }

    // ---------- Markdown tablo ----------

    private val sepRe = Regex("^\\|?\\s*:?-{2,}:?\\s*(\\|\\s*:?-{2,}:?\\s*)*\\|?$")

    private fun splitRow(l: String): List<String> {
        var s = l.trim()
        if (s.startsWith("|")) s = s.substring(1)
        if (s.endsWith("|") && !s.endsWith("\\|")) s = s.dropLast(1)
        return s.split(Regex("(?<!\\\\)\\|")).map { it.trim().replace("\\|", "|") }
    }

    private fun parsePipe(lines: List<String>): Table {
        val rows = lines.filter { !sepRe.matches(it.trim()) }.map { splitRow(it) }
        return normalize(rows)
    }

    private fun mdTable(text: String): Table? {
        val lines = text.split("\n")
        val start = lines.indexOfFirst { it.trim().startsWith("|") }
        if (start < 0) return null
        val block = lines.drop(start).takeWhile { it.trim().startsWith("|") }
        if (block.size < 2) return null
        return parsePipe(block)
    }

    private fun tableToMd(t: Table): String {
        fun c(s: String) = s.replace("|", "\\|").replace("\n", " ").trim()
        val sb = StringBuilder()
        sb.append("| ").append(t.header.joinToString(" | ") { c(it) }).append(" |\n")
        sb.append("| ").append(t.header.joinToString(" | ") { "---" }).append(" |\n")
        for (r in t.rows) sb.append("| ").append(r.joinToString(" | ") { c(it) }).append(" |\n")
        return sb.toString()
    }

    // ---------- HTML üretimi ----------

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun htmlDoc(body: String): String =
        "<!DOCTYPE html>\n<html lang=\"tr\">\n<head>\n<meta charset=\"utf-8\">\n" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n<title>Belge</title>\n" +
            "<style>body{font-family:sans-serif;max-width:800px;margin:2rem auto;padding:0 1rem;line-height:1.6}" +
            "table{border-collapse:collapse}th,td{border:1px solid #bbb;padding:6px 10px}th{background:#eee}" +
            "pre{background:#f4f4f4;padding:10px;overflow:auto}code{background:#f4f4f4}" +
            "blockquote{border-left:4px solid #ccc;margin-left:0;padding-left:1rem;color:#555}</style>\n" +
            "</head>\n<body>\n" + body + "</body>\n</html>\n"

    private fun tableToHtml(t: Table): String {
        val sb = StringBuilder("<table>\n<thead><tr>")
        t.header.forEach { sb.append("<th>").append(esc(it)).append("</th>") }
        sb.append("</tr></thead>\n<tbody>\n")
        for (r in t.rows) {
            sb.append("<tr>")
            r.forEach { sb.append("<td>").append(esc(it)).append("</td>") }
            sb.append("</tr>\n")
        }
        sb.append("</tbody>\n</table>\n")
        return sb.toString()
    }

    private fun txtToHtml(t: String): String {
        val paras = t.split(Regex("\n\\s*\n")).filter { it.isNotBlank() }
        return htmlDoc(paras.joinToString("") { "<p>" + esc(it.trim()).replace("\n", "<br>\n") + "</p>\n" })
    }

    private fun inline(s0: String): String {
        var s = esc(s0)
        s = s.replace(Regex("`([^`]+)`")) { "<code>" + it.groupValues[1] + "</code>" }
        s = s.replace(Regex("!\\[([^\\]]*)]\\(([^)\\s]+)\\)")) { "<img src=\"" + it.groupValues[2] + "\" alt=\"" + it.groupValues[1] + "\">" }
        s = s.replace(Regex("\\[([^\\]]+)]\\(([^)\\s]+)\\)")) { "<a href=\"" + it.groupValues[2] + "\">" + it.groupValues[1] + "</a>" }
        s = s.replace(Regex("\\*\\*(.+?)\\*\\*")) { "<strong>" + it.groupValues[1] + "</strong>" }
        s = s.replace(Regex("__(.+?)__")) { "<strong>" + it.groupValues[1] + "</strong>" }
        s = s.replace(Regex("(?<![*\\w])\\*(?!\\s)(.+?)(?<!\\s)\\*(?![*\\w])")) { "<em>" + it.groupValues[1] + "</em>" }
        s = s.replace(Regex("(?<![_\\w])_(?!\\s)(.+?)(?<!\\s)_(?![_\\w])")) { "<em>" + it.groupValues[1] + "</em>" }
        return s
    }

    private val reHeading = Regex("^#{1,6}\\s+.*")
    private val reHr = Regex("^([-*_]\\s*){3,}$")
    private val reUl = Regex("^[-*+]\\s+.*")
    private val reOl = Regex("^\\d+[.)]\\s+.*")

    private fun mdToHtml(md: String): String {
        val lines = md.split("\n")
        val out = StringBuilder()
        val para = ArrayList<String>()
        fun flush() {
            if (para.isNotEmpty()) {
                out.append("<p>").append(inline(para.joinToString(" "))).append("</p>\n")
                para.clear()
            }
        }
        var i = 0
        while (i < lines.size) {
            val t = lines[i].trim()
            when {
                t.startsWith("```") -> {
                    flush()
                    val code = StringBuilder()
                    i++
                    while (i < lines.size && !lines[i].trim().startsWith("```")) {
                        code.append(esc(lines[i])).append("\n"); i++
                    }
                    out.append("<pre><code>").append(code).append("</code></pre>\n")
                }
                t.isEmpty() -> flush()
                reHeading.matches(t) -> {
                    flush()
                    val n = t.takeWhile { it == '#' }.length
                    out.append("<h").append(n).append(">").append(inline(t.substring(n).trim()))
                        .append("</h").append(n).append(">\n")
                }
                reHr.matches(t) -> {
                    flush(); out.append("<hr>\n")
                }
                t.startsWith(">") -> {
                    flush()
                    val q = ArrayList<String>()
                    while (i < lines.size && lines[i].trim().startsWith(">")) {
                        q.add(lines[i].trim().removePrefix(">").trim()); i++
                    }
                    i--
                    out.append("<blockquote><p>").append(inline(q.joinToString(" "))).append("</p></blockquote>\n")
                }
                reUl.matches(t) -> {
                    flush()
                    out.append("<ul>\n")
                    while (i < lines.size && reUl.matches(lines[i].trim())) {
                        out.append("<li>").append(inline(lines[i].trim().substring(1).trim())).append("</li>\n"); i++
                    }
                    i--
                    out.append("</ul>\n")
                }
                reOl.matches(t) -> {
                    flush()
                    out.append("<ol>\n")
                    while (i < lines.size && reOl.matches(lines[i].trim())) {
                        out.append("<li>").append(inline(lines[i].trim().replaceFirst(Regex("^\\d+[.)]\\s+"), ""))).append("</li>\n"); i++
                    }
                    i--
                    out.append("</ol>\n")
                }
                t.startsWith("|") -> {
                    flush()
                    val block = ArrayList<String>()
                    while (i < lines.size && lines[i].trim().startsWith("|")) {
                        block.add(lines[i]); i++
                    }
                    i--
                    out.append(tableToHtml(parsePipe(block)))
                }
                else -> para.add(t)
            }
            i++
        }
        flush()
        return htmlDoc(out.toString())
    }

    // ---------- Markdown → düz metin ----------

    private fun mdToText(md: String): String {
        val out = ArrayList<String>()
        for (raw in md.split("\n")) {
            val t = raw.trim()
            if (t.startsWith("```")) continue
            if (t.startsWith("|")) {
                if (sepRe.matches(t)) continue
                out.add(splitRow(t).joinToString("\t"))
                continue
            }
            var l = raw
            l = l.replace(Regex("^\\s{0,3}#{1,6}\\s+"), "")
            l = l.replace(Regex("^\\s*>\\s?"), "")
            l = l.replace(Regex("!\\[([^\\]]*)]\\([^)]*\\)"), "$1")
            l = l.replace(Regex("\\[([^\\]]+)]\\(([^)\\s]+)\\)"), "$1 ($2)")
            l = l.replace(Regex("(\\*\\*|__)(.+?)\\1"), "$2")
            l = l.replace(Regex("(?<![*\\w])[*_](?!\\s)(.+?)(?<!\\s)[*_](?![*\\w])"), "$1")
            l = l.replace(Regex("`([^`]+)`"), "$1")
            out.add(l)
        }
        return out.joinToString("\n").replace(Regex("\n{3,}"), "\n\n").trim() + "\n"
    }

    // ---------- HTML → Markdown ----------

    private fun rx(p: String) = Regex(p, setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    private fun decode(s: String) = s.replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'").replace("&amp;", "&")

    private fun stripTags(s: String) = decode(s.replace(rx("<[^>]+>"), ""))

    private fun htmlTableOf(chunk: String): Table? {
        val rowsHtml = rx("<tr[^>]*>(.*?)</tr>").findAll(chunk).map { it.groupValues[1] }.toList()
        if (rowsHtml.isEmpty()) return null
        val cellRe = rx("<t[dh][^>]*>(.*?)</t[dh]>")
        val rows = rowsHtml.map { r ->
            cellRe.findAll(r).map { stripTags(it.groupValues[1]).replace("\n", " ").trim() }.toList()
        }.filter { it.isNotEmpty() }
        if (rows.isEmpty()) return null
        return normalize(rows)
    }

    private fun htmlTable(html: String): Table? {
        val m = rx("<table[^>]*>(.*?)</table>").find(html) ?: return null
        return htmlTableOf(m.groupValues[1])
    }

    private fun htmlToMd(html: String): String {
        var s = html
        s = s.replace(rx("<(script|style|head)[^>]*>.*?</\\1>"), "")
        s = s.replace(rx("<!--.*?-->"), "")
        s = s.replace(rx("<table[^>]*>(.*?)</table>")) { m ->
            val t = htmlTableOf(m.groupValues[1])
            if (t == null) "" else "\n\n" + tableToMd(t) + "\n"
        }
        s = s.replace(rx("<pre[^>]*>(.*?)</pre>")) { m ->
            "\n```\n" + stripTags(m.groupValues[1]).trim('\n') + "\n```\n"
        }
        for (n in 1..6) {
            s = s.replace(rx("<h" + n + "[^>]*>(.*?)</h" + n + ">")) { m ->
                "\n\n" + "#".repeat(n) + " " + stripTags(m.groupValues[1]).trim() + "\n\n"
            }
        }
        s = s.replace(rx("<(strong|b)(\\s[^>]*)?>(.*?)</\\1>")) { "**" + it.groupValues[3] + "**" }
        s = s.replace(rx("<(em|i)(\\s[^>]*)?>(.*?)</\\1>")) { "*" + it.groupValues[3] + "*" }
        s = s.replace(rx("<code[^>]*>(.*?)</code>")) { "`" + it.groupValues[1] + "`" }
        s = s.replace(rx("<a\\s[^>]*href=[\"']([^\"']*)[\"'][^>]*>(.*?)</a>")) {
            "[" + it.groupValues[2] + "](" + it.groupValues[1] + ")"
        }
        s = s.replace(rx("<img\\s[^>]*>")) { m ->
            val src = rx("src=[\"']([^\"']*)[\"']").find(m.value)?.groupValues?.get(1) ?: ""
            val alt = rx("alt=[\"']([^\"']*)[\"']").find(m.value)?.groupValues?.get(1) ?: ""
            "![" + alt + "](" + src + ")"
        }
        s = s.replace(rx("<li[^>]*>"), "\n- ")
        s = s.replace(rx("<br\\s*/?>"), "\n")
        s = s.replace(rx("<hr\\s*/?>"), "\n\n---\n\n")
        s = s.replace(rx("</(p|div|ul|ol|blockquote|tr|section|article)>"), "\n\n")
        s = s.replace(rx("<[^>]+>"), "")
        s = decode(s)
        return s.lines().joinToString("\n") { it.trimEnd() }.replace(Regex("\n{3,}"), "\n\n").trim() + "\n"
    }
}
