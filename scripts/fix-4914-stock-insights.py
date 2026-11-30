from pathlib import Path
import sys

root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt"
s = p.read_text(encoding="utf-8")
old = "    }\n        }\n      }\n    }\n    if (visible.isEmpty()) item {"
new = "    }\n    if (visible.isEmpty()) item {"
if old in s:
    s = s.replace(old, new, 1)
elif "    if (visible.isEmpty()) item {" not in s:
    raise SystemExit("Unexpected Stock insight block braces; refusing unsafe rewrite")
old_group = "            val group = products.filter { it.category.equals(category, true) }"
new_group = """            val group = products.filter { product ->
              val d = runCatching { JSONObject(product.detailsJson) }.getOrDefault(JSONObject())
              (if (isUrdu) d.optString("categoryUrdu", product.category) else d.optString("categoryEnglish", product.category)).equals(category, true)
            }"""
if old_group in s:
    s = s.replace(old_group, new_group, 1)
p.write_text(s, encoding="utf-8")

p = root / "app/src/main/java/com/example/ui/screens/PremiumBillingScreen.kt"
s = p.read_text(encoding="utf-8")
old = """      } }
    } else {"""
new = """      }
    } else {"""
if old in s:
    s = s.replace(old, new, 1)
elif "Bills overdue 30+ days" not in s:
    raise SystemExit("Unexpected Khata customer-detail scope; refusing unsafe rewrite")
p.write_text(s, encoding="utf-8")

p = root / "app/src/test/java/com/example/StockKhataPremiumDesignTest.kt"
s = p.read_text(encoding="utf-8")
s = s.replace("import androidx.compose.ui.test.onAllNodes\n", "")
s = s.replace("import androidx.compose.ui.test.hasScrollToIndexAction\n", "")
if "import androidx.compose.ui.test.performScrollTo" not in s:
    anchor = "import androidx.compose.ui.test.onNodeWithText"
    if anchor not in s:
        raise SystemExit("Stock test import anchor missing; refusing unsafe rewrite")
    s = s.replace(anchor, anchor + "\nimport androidx.compose.ui.test.performScrollTo", 1)
# Scroll the target product node into view through Compose's supported child-scroll API.
s = s.replace('compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Premium Rice"))', 'compose.onNodeWithText("Premium Rice").performScrollTo()')
s = s.replace('compose.onNode(hasScrollAction()).performScrollToNode(hasText("Premium Rice"))', 'compose.onNodeWithText("Premium Rice").performScrollTo()')
s = s.replace('compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Premium Rice"))', 'compose.onNodeWithText("Premium Rice").performScrollTo()')
if 'compose.onNodeWithText("Premium Rice").performScrollTo()' not in s:
    if 'compose.onNodeWithText("Premium Rice").performClick()' not in s:
        raise SystemExit("Stock product test anchor not found; refusing unsafe rewrite")
    s = s.replace('    compose.onNodeWithText("Premium Rice").performClick()', '    compose.onNodeWithText("Premium Rice").performScrollTo()\n    compose.onNodeWithText("Premium Rice").performClick()', 1)
p.write_text(s, encoding="utf-8")
# Give the premium page's vertical LazyColumn a stable test target so tests can
# scroll to lazy product rows that are not composed until they enter the viewport.
p = root / "app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt"
s = p.read_text(encoding="utf-8")
old = 'LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues'
new = 'LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("premium-page-list"), contentPadding = PaddingValues'
if old in s:
    s = s.replace(old, new, 1)
elif 'testTag("premium-page-list")' not in s:
    raise SystemExit("PremiumPage LazyColumn anchor missing; refusing unsafe rewrite")
if "import androidx.compose.ui.platform.testTag" not in s:
    anchor = "import androidx.compose.ui.unit.dp"
    if anchor not in s:
        raise SystemExit("PremiumInventoryScreen import anchor missing; refusing unsafe rewrite")
    s = s.replace(anchor, anchor + "\\nimport androidx.compose.ui.platform.testTag", 1)
p.write_text(s, encoding="utf-8")

p = root / "app/src/test/java/com/example/StockKhataPremiumDesignTest.kt"
s = p.read_text(encoding="utf-8")
if "import androidx.compose.ui.test.onNodeWithTag" not in s:
    anchor = "import androidx.compose.ui.test.onNodeWithText"
    if anchor not in s:
        raise SystemExit("Stock test tag import anchor missing; refusing unsafe rewrite")
    s = s.replace(anchor, anchor + "\\nimport androidx.compose.ui.test.onNodeWithTag", 1)
if "import androidx.compose.ui.test.performScrollToIndex" not in s:
    anchor = "import androidx.compose.ui.test.performScrollTo"
    s = s.replace(anchor, "import androidx.compose.ui.test.performScrollToIndex", 1)
s = s.replace('compose.onNodeWithText("Premium Rice").performScrollTo()', 'compose.onNodeWithTag("premium-page-list").performScrollToIndex(7)')
p.write_text(s, encoding="utf-8")
print("Fixed Stock insights and Khata customer-detail scopes; scroll the premium LazyColumn to its product row.")
