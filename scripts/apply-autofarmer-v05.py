from pathlib import Path
root = Path("DokkanAutoFarmerAndroid")
pkg = root / "app/src/main/java/com/academiaalius/dokkanautofarmer"
engine, service, activity = pkg/"DokkanAutomationEngine.kt", pkg/"DokkanAccessibilityService.kt", pkg/"MainActivity.kt"
build = root/"app/build.gradle"
layout = root/"app/src/main/res/layout/activity_main.xml"
readme = root/"README.md"

s = engine.read_text()
if "fun rememberObservedStage" not in s:
    anchor = '''    fun progressSummary(): String =
        "Victorias registradas: ${prefs.getInt("victories", 0)} · Última marca: ${prefs.getString("last_stage_marker", "sin datos")}"'''
    replacement = r'''    fun rememberObservedStage(rawText: String) {
        val normalized = rawText.lowercase(Locale.ROOT)
        val chapter = Regex("(?:cap[ií]tulo|chapter)\\s*#?\\s*(\\d+)", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)
        val area = Regex("(?:[aá]rea|area)\\s*#?\\s*(\\d+)", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)
        val stage = Regex("(?:fase|stage|misi[oó]n|mission)\\s*#?\\s*(\\d+)", RegexOption.IGNORE_CASE).find(normalized)?.groupValues?.get(1)
        if (chapter != null || area != null || stage != null) {
            val marker = listOfNotNull(chapter?.let { "Cap. $it" }, area?.let { "Área $it" }, stage?.let { "Fase $it" }).joinToString(" · ")
            prefs.edit().putString("last_observed_stage", marker).putLong("last_observed_at", System.currentTimeMillis()).apply()
        }
    }

    fun progressSummary(): String {
        val marker = prefs.getString("last_observed_stage", null) ?: prefs.getString("last_stage_marker", "sin datos")
        return "Victorias registradas: ${prefs.getInt("victories", 0)} · Progreso detectado: $marker"
    }'''
    if anchor not in s: raise SystemExit("Engine anchor missing")
    engine.write_text(s.replace(anchor, replacement))

s = service.read_text()
if "victoryHandledOnCurrentScreen" not in s:
    s = s.replace("    private var screenshotInFlight = false\n", "    private var screenshotInFlight = false\n    private var victoryHandledOnCurrentScreen = false\n    private var lastRecognizedState: ScreenState? = null\n")
    s = s.replace('''        running = true
        saveStatus("Monitorizando pantalla. Solo avanzará tras detectar VICTORIA + SIGUIENTE.")''', '''        running = true
        victoryHandledOnCurrentScreen = false
        lastRecognizedState = null
        saveStatus("Monitorizando pantalla. Avance limitado a botones inequívocos tras victoria.")''')
    s = s.replace('''                        val analysis = ScreenClassifier.analyze(fullText)
                        val plan = engine.plan(analysis, result.textBlocks)''', '''                        val analysis = ScreenClassifier.analyze(fullText)
                        engine.rememberObservedStage(fullText)
                        if (analysis.state != lastRecognizedState) {
                            lastRecognizedState = analysis.state
                            if (analysis.state != ScreenState.VICTORY) victoryHandledOnCurrentScreen = false
                        }
                        getSharedPreferences("runtime", MODE_PRIVATE).edit()
                            .putString("screen_state", analysis.state.name)
                            .putInt("screen_confidence", analysis.confidence)
                            .putLong("screen_seen_at", System.currentTimeMillis()).apply()
                        val plan = engine.plan(analysis, result.textBlocks)''')
    old = '''                                if (box != null && System.currentTimeMillis() - lastActionAt > 4500L) {
                                    tap(box.exactCenterX(), box.exactCenterY())
                                    lastActionAt = System.currentTimeMillis()
                                    engine.recordVictory()
                                    saveStatus(plan.message + " · " + engine.progressSummary())
                                } else {
                                    saveStatus("Victoria detectada; esperando botón inequívoco.")
                                }'''
    new = '''                                if (!FarmerSettings(this@DokkanAccessibilityService).autoAdvanceAfterVictory) {
                                    saveStatus("Victoria detectada. Avance automático desactivado; revisa el resultado.")
                                } else if (box != null && !victoryHandledOnCurrentScreen && System.currentTimeMillis() - lastActionAt > 4500L) {
                                    victoryHandledOnCurrentScreen = true
                                    lastActionAt = System.currentTimeMillis()
                                    engine.recordVictory()
                                    tap(box.exactCenterX(), box.exactCenterY())
                                    saveStatus(plan.message + " · " + engine.progressSummary())
                                } else {
                                    saveStatus("Victoria detectada; ya procesada o esperando un botón inequívoco.")
                                }'''
    if old not in s: raise SystemExit("Victory block missing")
    service.write_text(s.replace(old, new))

s = activity.read_text()
if 'val screen = prefs.getString("screen_state"' not in s:
    old = '''        status.text = "Estado: ${prefs.getString("status", "detenido")}"'''
    new = '''        val screen = prefs.getString("screen_state", "sin lectura")
        val confidence = prefs.getInt("screen_confidence", 0)
        status.text = "Pantalla: $screen ($confidence%)\\nEstado: ${prefs.getString("status", "detenido")}"'''
    if old in s: activity.write_text(s.replace(old, new))
s = build.read_text().replace("versionCode 4", "versionCode 5").replace("versionName '0.4.0'", "versionName '0.5.0'")
build.write_text(s)
layout.write_text(layout.read_text().replace("V0.4 · OCR local y motor de decisiones", "V0.5 · OCR local, progreso y control de sesión"))
readme.write_text(readme.read_text().replace("v0.4.0", "v0.5.0"))
print("Dokkan Auto Farmer v0.5 patch applied")


# Robust launcher icon and clean-install compatibility.
import re, shutil
icon_dir = root / "app/src/main/res/drawable-nodpi"
icon_dir.mkdir(parents=True, exist_ok=True)
shutil.copy2(Path("assets/dokkan_autofarmer_icon.jpg"), icon_dir / "dokkan_autofarmer_icon.jpg")
manifest = root / "app/src/main/AndroidManifest.xml"
manifest_text = manifest.read_text()
manifest_text = re.sub(r'android:icon="[^"]+"\s*', '', manifest_text)
manifest_text = re.sub(r'(<application\b)', r'\1\n        android:icon="@drawable/dokkan_autofarmer_icon"', manifest_text, count=1)
manifest.write_text(manifest_text)
gradle = root / "app/build.gradle"
gradle_text = gradle.read_text()
gradle_text = gradle_text.replace("applicationId 'com.academiaalius.dokkanautofarmer'", "applicationId 'com.academiaalius.dokkanautofarmer.v07'")
gradle_text = gradle_text.replace("minSdk 30", "minSdk 26")
gradle_text = gradle_text.replace("targetSdk 35", "targetSdk 34")
gradle_text = gradle_text.replace("versionCode 5", "versionCode 7").replace("versionName '0.5.0'", "versionName '0.7.0'")
gradle.write_text(gradle_text)
print("Launcher icon fixed; clean-install package and wider Android compatibility configured")


# Fix Dokkan Global package discovery on Android 11+ and use the actual Play package.
manifest = root / "app/src/main/AndroidManifest.xml"
manifest_text = manifest.read_text()
queries = """<queries>
        <package android:name="com.bandainamcogames.dbzdokkanww" />
    </queries>
"""
if "<queries>" not in manifest_text:
    manifest_text = manifest_text.replace("<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">",
        "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\">\n    " + queries.rstrip())
manifest.write_text(manifest_text)

activity_text = activity.read_text()
activity_text = activity_text.replace(
    'const val DOKKAN_PACKAGE = "com.bandainamcoent.dokkanww"',
    'const val DOKKAN_PACKAGE = "com.bandainamcogames.dbzdokkanww"'
)
activity_text = activity_text.replace(
    'const val DOKKAN_PACKAGE = "com.bandainamcogames.dokkanww"',
    'const val DOKKAN_PACKAGE = "com.bandainamcogames.dbzdokkanww"'
)
if 'const val DOKKAN_PACKAGE = "com.bandainamcogames.dbzdokkanww"' not in activity_text:
    activity_text = activity_text.replace(
        'companion object {',
        'companion object { const val DOKKAN_PACKAGE = "com.bandainamcogames.dbzdokkanww"; '
    )
activity.write_text(activity_text)

# Ensure launcher failure is reported with the exact package instead of a misleading Play Store hint.
activity_text = activity.read_text()
activity_text = activity_text.replace(
    '"No encuentro Dokkan Battle Global. Comprueba Google Play."',
    '"No puedo abrir Dokkan Battle Global (com.bandainamcogames.dbzdokkanww). Comprueba que esté instalado."'
)
activity.write_text(activity_text)
print("Global package visibility and launcher detection corrected")

# Safer asynchronous gesture acknowledgement: count a victory only after Android
# confirms that the labelled Next/Siguiente gesture actually completed.
s = service.read_text()
for old_decl, new_decl in (
    ("    private var running = false", "    @Volatile private var running = false"),
    ("    private var currentPackage: String? = null", "    @Volatile private var currentPackage: String? = null"),
    ("    private var lastActionAt = 0L", "    @Volatile private var lastActionAt = 0L"),
    ("    private var screenshotInFlight = false", "    @Volatile private var screenshotInFlight = false"),
    ("    private var victoryHandledOnCurrentScreen = false", "    @Volatile private var victoryHandledOnCurrentScreen = false"),
    ("    private var lastRecognizedState: ScreenState? = null", "    @Volatile private var lastRecognizedState: ScreenState? = null"),
):
    s = s.replace(old_decl, new_decl)
old_state = """                        if (analysis.state != lastRecognizedState) {
                            lastRecognizedState = analysis.state
                            if (analysis.state != ScreenState.VICTORY) victoryHandledOnCurrentScreen = false
                        }"""
new_state = """                        if (analysis.state != lastRecognizedState) {
                            lastRecognizedState = analysis.state
                            // OCR may briefly fluctuate to UNKNOWN/LOADING on the same
                            // reward screen. Re-arm only after a known forward-flow screen.
                            if (analysis.state in setOf(
                                ScreenState.QUEST_MAP, ScreenState.STAGE_SELECT,
                                ScreenState.TEAM_SELECT, ScreenState.SUPPORT_SELECT,
                                ScreenState.BATTLE, ScreenState.DEFEAT
                            )) victoryHandledOnCurrentScreen = false
                        }"""
if old_state not in s:
    raise SystemExit("State transition anchor missing")
s = s.replace(old_state, new_state)
old_tap = """                                    engine.recordVictory()
                                    tap(box.exactCenterX(), box.exactCenterY())
                                    saveStatus(plan.message + " · " + engine.progressSummary())"""
new_tap = """                                    tap(box.exactCenterX(), box.exactCenterY()) {
                                        engine.recordVictory()
                                        saveStatus(plan.message + " · " + engine.progressSummary())
                                    }"""
if old_tap not in s:
    raise SystemExit("Victory gesture anchor missing")
s = s.replace(old_tap, new_tap)
old_fn = """    private fun tap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        if (!dispatchGesture(gesture, null, null)) {
            stopAutomation("Android rechazó el toque")
        }
    }"""
new_fn = """    private fun tap(x: Float, y: Float, onCompleted: () -> Unit) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        val callback = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onCompleted()
            }

            override fun onCancelled(gestureDescription: GestureDescription?) {
                stopAutomation("Android canceló el toque; la victoria no se ha contabilizado")
            }
        }
        if (!dispatchGesture(gesture, callback, handler)) {
            stopAutomation("Android rechazó el toque; la victoria no se ha contabilizado")
        }
    }"""
if old_fn not in s:
    raise SystemExit("Tap function anchor missing")
s = s.replace(old_fn, new_fn)
service.write_text(s)

# Exact button-label matching avoids tapping unrelated text containing "next".
s = engine.read_text()
old_match = """            val label = line.text.lowercase(Locale.ROOT).trim()
            if (labels.any { label == it || label.contains(it) }) box else null"""
new_match = """            val label = line.text.lowercase(Locale.ROOT).trim()
                .trim { !it.isLetterOrDigit() }
                .replace(Regex("\\\\s+"), " ")
            if (labels.any { label == it }) box else null"""
if old_match not in s:
    raise SystemExit("Button matching anchor missing")
s = s.replace(old_match, new_match)
engine.write_text(s)
print("Safe gesture acknowledgement and exact next-button matching applied")
