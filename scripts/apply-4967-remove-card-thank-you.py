from pathlib import Path
import sys

root=Path(sys.argv[1])
source_path=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
source=source_path.read_text(encoding="utf-8")

old='''    layout(c,if(urdu)"آپ کے اعتماد کا شکریہ" else "Thank you for your trust",mid,860f,760f,650,urdu)
'''
if old not in source:
    if 'Thank you for your trust' not in source and 'آپ کے اعتماد کا شکریہ' not in source:
        print("Business card closing line already absent")
    else:
        raise SystemExit("Business card closing-line anchor changed; refusing a broad replacement")
else:
    source=source.replace(old,"",1)
source_path.write_text(source,encoding="utf-8")

test_path=root/"app/src/test/java/com/example/ui/screens/BusinessCardCopySpecTest.kt"
test_path.parent.mkdir(parents=True,exist_ok=True)
test_path.write_text("""package com.example.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BusinessCardCopySpecTest {
  @Test fun businessCardRendererHasNoGenericThankYouClosing() {
    val source = File("src/main/java/com/example/ui/screens/BusinessStudioScreens.kt")
      .readText()
    assertFalse(source.contains("Thank you for your trust"))
    assertFalse(source.contains("آپ کے اعتماد کا شکریہ"))
  }

  @Test fun cardExportStillContainsUsefulContactDetails() {
    val source = File("src/main/java/com/example/ui/screens/BusinessStudioScreens.kt")
      .readText()
    assertTrue(source.contains("listOf(phone,address,email,website,tagline)"))
    assertTrue(source.contains("CONTACT & BUSINESS DETAILS"))
    assertTrue(source.contains("Export front and back PNG"))
  }
}
""",encoding="utf-8")
print("Removed the generic thank-you closing from the business-card front; retained business identity and contact details.")
