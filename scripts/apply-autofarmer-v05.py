from pathlib import Path
p = Path("DokkanAutoFarmerAndroid/app/src/main/java/com/academiaalius/dokkanautofarmer/DokkanAccessibilityService.kt")
s = p.read_text()
s = s.replace("FarmerSettings(this).autoAdvanceAfterVictory", "FarmerSettings(this@DokkanAccessibilityService).autoAdvanceAfterVictory")
p.write_text(s)
print("Fixed service Context receiver")
