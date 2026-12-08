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

marker="internal object BusinessCardExportSpec {"
if "internal object BusinessCardCopySpec" not in source:
    spec="""internal object BusinessCardCopySpec {
  fun contactLines(phone:String,address:String,email:String,website:String,tagline:String):List<String> =
    listOf(phone,address,email,website,tagline).filter { it.isNotBlank() }
}

"""
    if marker not in source: raise SystemExit("BusinessCardExportSpec insertion point missing")
    source=source.replace(marker,spec+marker,1)
source=source.replace(
  "listOf(phone,address,email,website,tagline).filter{it.isNotBlank()}.forEach { value ->",
  "BusinessCardCopySpec.contactLines(phone,address,email,website,tagline).forEach { value ->",
  1
)
source_path.write_text(source,encoding="utf-8")

test_path=root/"app/src/test/java/com/example/ui/screens/BusinessCardCopySpecTest.kt"
test_path.parent.mkdir(parents=True,exist_ok=True)
test_path.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessCardCopySpecTest {
  @Test fun cardContactLinesContainOnlySuppliedBusinessInformation() {
    assertEquals(listOf("03001234567", "Shop 12", "hello@example.com", "example.pk", "Mobile Repair"),
      BusinessCardCopySpec.contactLines("03001234567", "Shop 12", "hello@example.com", "example.pk", "Mobile Repair"))
  }

  @Test fun emptyOptionalDetailsAreOmitted() {
    assertEquals(listOf("03001234567"),
      BusinessCardCopySpec.contactLines("03001234567", "", "", "", ""))
    assertTrue(BusinessCardCopySpec.contactLines("", "", "", "", "").isEmpty())
  }
}
""",encoding="utf-8")
print("Removed the generic thank-you closing from the business-card front; retained business identity and contact details.")
