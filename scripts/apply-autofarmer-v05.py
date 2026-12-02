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


# Official user-provided launcher logo.
import base64, shutil
icon_dir = root / "app/src/main/res/mipmap-nodpi"
icon_dir.mkdir(parents=True, exist_ok=True)
shutil.copy2(Path("assets/dokkan_autofarmer_icon.jpg"), icon_dir / "ic_launcher.jpg")
manifest = root / "app/src/main/AndroidManifest.xml"
manifest_text = manifest.read_text()
manifest_text = manifest_text.replace('android:label="Dokkan Auto Farmer"', 'android:label="Dokkan Auto Farmer"\\n        android:icon="@mipmap/ic_launcher"')
manifest.write_text(manifest_text)
print("Official Dokkan Auto Farmer icon added")
