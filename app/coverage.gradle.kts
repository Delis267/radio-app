// Übersicht der Testabdeckung je Testart (ADR 006), Start über scripts/testabdeckung.sh.
// Die Messdaten je Testart legt das Skript unter build/coverage-data ab, den E2E-Lauf nimmt die Aufgabe aus build/e2e.
// Ergebnis: app/build/reports/coverage/overview/index.html und abdeckung.svg

import org.gradle.testing.jacoco.tasks.JacocoReport
import org.w3c.dom.Element
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import javax.xml.parsers.DocumentBuilderFactory

val coverageData = layout.buildDirectory.dir("coverage-data")
val e2eRuns = rootProject.layout.buildDirectory.dir("e2e")

/** Neueste Messdatei eines E2E-Laufs mit --abdeckung, `null` ohne solchen Lauf. */
fun latestE2eData(): File? =
    e2eRuns.get().asFile.listFiles().orEmpty()
        .mapNotNull { File(it, "coverage.ec").takeIf(File::isFile) }
        .maxByOrNull { it.lastModified() }

/** Testarten in der Reihenfolge der Spalten. Der Schlüssel ist auch der Dateiname unter build/coverage-data. */
val testTypes = linkedMapOf("unit" to "Unit-Tests", "usecase" to "Use-Case-Tests", "e2e" to "End-to-End-Test", "alle" to "Alle zusammen")

fun dataFiles(type: String): List<File> =
    when (type) {
        "e2e" -> listOfNotNull(latestE2eData())
        "alle" -> listOf("unit", "usecase").map { coverageData.get().file("$it.exec").asFile }.filter(File::isFile) + listOfNotNull(latestE2eData())
        else -> listOf(coverageData.get().file("$type.exec").asFile).filter(File::isFile)
    }

val reportTasks =
    testTypes.keys.map { type ->
        tasks.register<JacocoReport>("coverageReport${type.replaceFirstChar(Char::uppercase)}") {
            group = "verification"
            description = "Abdeckungsbericht für $type aus build/coverage-data"
            notCompatibleWithConfigurationCache("Sucht den neuesten E2E-Lauf erst beim Ausführen")
            executionData.setFrom(provider { dataFiles(type) })
            // Dieselben Klassen, die AGP für die Messung verwendet, sonst passen die Messdaten nicht
            classDirectories.setFrom(
                fileTree(layout.buildDirectory.dir("intermediates/classes/debug/transformDebugClassesWithAsm/dirs")) {
                    exclude(
                        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/*_Hilt*", "**/Hilt_*", "**/*_Factory*",
                        "**/*_MembersInjector*", "**/hilt_aggregated_deps/**", "dagger/**",
                    )
                },
            )
            sourceDirectories.setFrom("src/main/java", "src/debug/java")
            reports {
                xml.required = true
                html.required = false
                xml.outputLocation = layout.buildDirectory.file("reports/coverage/overview/$type.xml")
            }
        }
    }

/** Zeilen [missed, covered] je Quelldatei mit Paket, aus einem JaCoCo-Bericht. */
fun readLines(xml: File): Map<Pair<String, String>, IntArray> {
    if (!xml.isFile) return emptyMap()
    val factory = DocumentBuilderFactory.newInstance()
    // Der Bericht verweist auf eine DTD, die es lokal nicht gibt
    factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
    val doc = factory.newDocumentBuilder().parse(xml)
    val result = mutableMapOf<Pair<String, String>, IntArray>()
    val packages = doc.getElementsByTagName("package")
    for (i in 0 until packages.length) {
        val pkg = packages.item(i) as Element
        val files = pkg.getElementsByTagName("sourcefile")
        for (j in 0 until files.length) {
            val file = files.item(j) as Element
            val counters = file.childNodes
            for (k in 0 until counters.length) {
                val c = counters.item(k) as? Element ?: continue
                if (c.tagName == "counter" && c.getAttribute("type") == "LINE") {
                    result[pkg.getAttribute("name") to file.getAttribute("name")] =
                        intArrayOf(c.getAttribute("missed").toInt(), c.getAttribute("covered").toInt())
                }
            }
        }
    }
    return result
}

/** Bereich aus ADR 004 für die Zusammenfassung, Firebase getrennt vom Rest der Datenschicht. `null` = nicht gezählt. */
fun area(pkg: String, file: String): String? {
    val p = pkg.removePrefix("com/iu/radio_app/")
    return when {
        p.startsWith("ui/theme") || p.startsWith("ui/components") -> "UI-Komponenten und Theme"
        p.startsWith("ui/") -> "Ansichten und ViewModels"
        p.startsWith("data/radio") -> "Simulierter Sender"
        p.startsWith("data/") && p != "data/firebase" && p != "data/coroutines" ->
            if (file.startsWith("Firestore") || file.startsWith("Firebase") || file.startsWith("Gemini")) "Firebase-Anbindung" else "Daten ohne Firebase"
        p == "model" -> "Modell"
        else -> null
    }
}

/** Gruppe für die Paketliste, nach den Schichten und Rollen aus ADR 004. */
fun packageGroup(pkg: String): String? {
    val p = pkg.removePrefix("com/iu/radio_app/")
    return when {
        p.startsWith("ui/listener") -> "UI Hörer:innen"
        p.startsWith("ui/moderator") -> "UI Moderation"
        p.startsWith("ui/") -> "UI gemeinsam"
        p.startsWith("data/") -> "Datenschicht"
        p == "model" -> "Modell"
        else -> null
    }
}

val areaOrder = listOf("Ansichten und ViewModels", "UI-Komponenten und Theme", "Daten ohne Firebase", "Firebase-Anbindung", "Simulierter Sender", "Modell")

tasks.register("coverageOverview") {
    group = "verification"
    description = "Übersicht der Testabdeckung je Testart, Bereich und Paket (scripts/testabdeckung.sh)"
    notCompatibleWithConfigurationCache("Lokale Auswertung, nutzt Hilfsfunktionen dieses Skripts")
    dependsOn(reportTasks)
    val outDir = layout.buildDirectory.dir("reports/coverage/overview")
    val data = coverageData
    val sources = layout.projectDirectory.dir("src/main/java")
    doLast {
        val out = outDir.get().asFile
        val e2eFile = latestE2eData()
        val columns = testTypes.keys.filter { it != "e2e" || e2eFile != null }
        val lines = columns.associateWith { readLines(File(out, "$it.xml")) }
        val count = { type: String ->
            when (type) {
                "e2e" -> 1
                "alle" -> listOf("unit", "usecase", "arch").sumOf { File(data.get().asFile, "$it.count").takeIf(File::isFile)?.readText()?.trim()?.toInt() ?: 0 } + (if (e2eFile != null) 1 else 0)
                else -> File(data.get().asFile, "$type.count").takeIf(File::isFile)?.readText()?.trim()?.toInt() ?: 0
            }
        }
        val archCount = File(data.get().asFile, "arch.count").takeIf(File::isFile)?.readText()?.trim() ?: "?"

        fun sum(type: String, select: (String, String) -> Boolean): IntArray =
            lines.getValue(type).entries.filter { (k, _) -> select(k.first, k.second) }
                .fold(intArrayOf(0, 0)) { acc, e -> intArrayOf(acc[0] + e.value[0], acc[1] + e.value[1]) }
        fun pct(v: IntArray) = if (v[0] + v[1] == 0) 0 else Math.round(100.0 * v[1] / (v[0] + v[1])).toInt()
        val reference = columns.last()

        val areaRows = (areaOrder + "Gesamt").map { a ->
            val select = { p: String, f: String -> if (a == "Gesamt") area(p, f) != null else area(p, f) == a }
            Triple(a, sum(reference, select).sum(), columns.map { pct(sum(it, select)) })
        }
        val packages = lines.getValue(reference).keys.map { it.first }.filter { packageGroup(it) != null }.distinct().sorted()
        val groupOrder = listOf("UI Hörer:innen", "UI Moderation", "UI gemeinsam", "Datenschicht", "Modell")
        val packageRows = packages.groupBy { packageGroup(it)!! }.toSortedMap(compareBy(groupOrder::indexOf)).mapValues { (_, list) ->
            list.map { p ->
                val select = { pk: String, _: String -> pk == p }
                Triple(p.removePrefix("com/iu/radio_app/"), sum(reference, select).sum(), columns.map { pct(sum(it, select)) })
            }
        }

        val stale = e2eFile != null && sources.asFile.walkTopDown().any { it.isFile && it.lastModified() > e2eFile.lastModified() }
        val date = SimpleDateFormat("dd.MM.yyyy HH:mm")
        val notes = buildList {
            add("Architekturtests ($archCount) prüfen den Quellcode, ohne ihn auszuführen, und erzeugen daher keine Abdeckung.")
            if (e2eFile == null) add("Kein E2E-Lauf mit Messung gefunden: bash e2e/happy-path.sh --abdeckung") else
                add("End-to-End-Test: Lauf vom ${date.format(Date(e2eFile.lastModified()))} gegen das echte Firebase.")
            if (stale) add("Achtung: Der Code wurde seit dem E2E-Lauf geändert. Geänderte Klassen fehlen in der E2E-Spalte, bitte neu messen.")
            add("Nicht gezählt: generierter Code, Einstiegspunkt der App und Firebase-Einrichtung.")
        }

        val step = { p: Int ->
            when {
                p < 20 -> "#cce3fd" to "#191919"
                p < 40 -> "#9dc8f7" to "#191919"
                p < 60 -> "#6aabf1" to "#191919"
                p < 80 -> "#2370cd" to "#ffffff"
                else -> "#0f4a96" to "#ffffff"
            }
        }
        val heads = columns.map { testTypes.getValue(it) to (if (it == "e2e") "1 Lauf, Firebase" else "${count(it)} Tests") }

        // HTML: oben die Bereiche, darunter die Pakete, je Gruppe aufklappbar
        fun cells(values: List<Int>, label: String) =
            values.mapIndexed { i, p ->
                val (bg, fg) = step(p)
                "<td style=\"background:$bg;color:$fg\" title=\"$label, ${heads[i].first}: $p % der Zeilen ausgeführt\">$p %</td>"
            }.joinToString("")
        val head = "<tr><th></th>" + heads.joinToString("") { (h, s) -> "<th>$h<small>$s</small></th>" } + "</tr>"
        val html = buildString {
            append("<!DOCTYPE html><html lang=\"de\"><head><meta charset=\"utf-8\"><title>Testabdeckung je Testart</title><style>")
            append(":root{color-scheme:light;--text:#191919;--muted:#666;--surface:#fff;--line:#ddd}")
            append("@media(prefers-color-scheme:dark){:root{color-scheme:dark;--text:#efefef;--muted:#9c9c9c;--surface:#191919;--line:#383838}}")
            append("body{font-family:Arial,Helvetica,sans-serif;background:var(--surface);color:var(--text);margin:32px;max-width:960px}")
            append("h1{font-size:22px;margin:0 0 4px}p,li{color:var(--muted);font-size:13px}h2{font-size:16px;margin:28px 0 8px}")
            append("table{border-collapse:separate;border-spacing:4px;width:100%}th{font-size:13px;text-align:center}th small{display:block;color:var(--muted);font-weight:normal}")
            append("td{text-align:center;padding:10px 6px;border-radius:4px;font-size:14px;min-width:110px}td.name{text-align:left;background:none;color:var(--text);min-width:240px}")
            append("td.name small{display:block;color:var(--muted);font-size:11px}tr.total td{font-weight:bold}")
            append("details{margin:8px 0;border-top:1px solid var(--line);padding-top:6px}summary{cursor:pointer;font-weight:bold;font-size:14px}")
            append(".legend span{display:inline-block;margin-right:14px;font-size:12px;color:var(--muted)}.legend i{display:inline-block;width:12px;height:12px;border-radius:2px;margin-right:5px;vertical-align:-1px}")
            append("</style></head><body>")
            append("<h1>Testabdeckung je Testart</h1><p>Anteil der ausgeführten Codezeilen, gemessen mit JaCoCo, erstellt am ${date.format(Date())}</p>")
            append("<h2>Bereiche</h2><table>$head")
            areaRows.forEach { (a, n, v) ->
                append("<tr${if (a == "Gesamt") " class=\"total\"" else ""}><td class=\"name\">$a<small>$n Zeilen</small></td>${cells(v, a)}</tr>")
            }
            append("</table><p class=\"legend\">")
            listOf("0–19 %" to "#cce3fd", "20–39 %" to "#9dc8f7", "40–59 %" to "#6aabf1", "60–79 %" to "#2370cd", "80–100 %" to "#0f4a96")
                .forEach { (t, c) -> append("<span><i style=\"background:$c\"></i>$t</span>") }
            append("</p><h2>Pakete</h2>")
            packageRows.forEach { (group, rows) ->
                append("<details><summary>$group (${rows.size} ${if (rows.size == 1) "Paket" else "Pakete"})</summary><table>$head")
                rows.forEach { (p, n, v) -> append("<tr><td class=\"name\">$p<small>$n Zeilen</small></td>${cells(v, p)}</tr>") }
                append("</table></details>")
            }
            append("<ul>")
            notes.forEach { append("<li>$it</li>") }
            append("</ul></body></html>")
        }
        File(out, "index.html").writeText(html)

        // SVG für den Bericht: nur die Bereiche
        val cw = 130
        val gap = 6
        val left = 230
        val width = left + columns.size * (cw + gap) + 18
        var y = 96
        val svg = StringBuilder()
        fun text(x: Int, yy: Int, t: String, size: Int, opt: String) = svg.append("<text x=\"$x\" y=\"$yy\" font-size=\"$size\" $opt>$t</text>")
        svg.append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>")
        text(24, 34, "Zeilenabdeckung je Bereich und Testart", 18, "font-weight=\"bold\" fill=\"#191919\"")
        text(24, 56, "Anteil der ausgeführten Codezeilen, gemessen mit JaCoCo am ${SimpleDateFormat("dd.MM.yyyy").format(Date())}", 12, "fill=\"#666666\"")
        heads.forEachIndexed { i, (h, s) ->
            val x = left + i * (cw + gap) + cw / 2
            text(x, y - 22, h, 13, "font-weight=\"bold\" text-anchor=\"middle\" fill=\"#191919\"")
            text(x, y - 7, s, 11, "text-anchor=\"middle\" fill=\"#666666\"")
        }
        areaRows.forEach { (a, n, v) ->
            val bold = a == "Gesamt"
            if (bold) {
                y += 6
                svg.append("<line x1=\"24\" y1=\"${y - 5}\" x2=\"${width - 18}\" y2=\"${y - 5}\" stroke=\"#bbbbbb\" stroke-width=\"1\"/>")
                y += 4
            }
            val weight = if (bold) "font-weight=\"bold\" " else ""
            text(24, y + 17, a, 13, "${weight}fill=\"#191919\"")
            text(24, y + 32, "$n Zeilen", 11, "fill=\"#666666\"")
            v.forEachIndexed { i, p ->
                val (bg, fg) = step(p)
                val x = left + i * (cw + gap)
                svg.append("<rect x=\"$x\" y=\"$y\" width=\"$cw\" height=\"40\" rx=\"4\" fill=\"$bg\"/>")
                text(x + cw / 2, y + 25, "$p %", 14, "${weight}text-anchor=\"middle\" fill=\"$fg\"")
            }
            y += 44
        }
        y += 18
        var lx = left
        listOf("0–19 %" to "#cce3fd", "20–39 %" to "#9dc8f7", "40–59 %" to "#6aabf1", "60–79 %" to "#2370cd", "80–100 %" to "#0f4a96").forEach { (t, c) ->
            svg.append("<rect x=\"$lx\" y=\"$y\" width=\"14\" height=\"14\" rx=\"2\" fill=\"$c\"/>")
            text(lx + 19, y + 11, t, 11, "fill=\"#666666\"")
            lx += 92
        }
        y += 36
        notes.forEach { text(24, y, it, 11, "fill=\"#666666\""); y += 17 }
        File(out, "abdeckung.svg").writeText(
            "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$width\" height=\"${y + 6}\" viewBox=\"0 0 $width ${y + 6}\" " +
                "font-family=\"Arial, Helvetica, sans-serif\"><title>Zeilenabdeckung je Bereich und Testart</title>$svg</svg>",
        )
        println("Übersicht: ${File(out, "index.html")}")
    }
}
