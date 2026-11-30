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
if "import androidx.compose.ui.test.onAllNodes" not in s:
    s = s.replace("import androidx.compose.ui.test.onNodeWithText", "import androidx.compose.ui.test.onNodeWithText\nimport androidx.compose.ui.test.onAllNodes")
if 'compose.onNode(hasScrollAction()).performScrollToNode(hasText("Premium Rice"))' in s:
    s = s.replace('compose.onNode(hasScrollAction()).performScrollToNode(hasText("Premium Rice"))', 'compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Premium Rice"))')
elif 'compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Premium Rice"))' not in s:
    if 'compose.onNodeWithText("Premium Rice").performClick()' not in s:
        raise SystemExit("Stock product test anchor not found; refusing unsafe rewrite")
    s = s.replace('    compose.onNodeWithText("Premium Rice").performClick()', '    compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Premium Rice"))\n    compose.onNodeWithText("Premium Rice").performClick()', 1)
p.write_text(s, encoding="utf-8")
print("Fixed Stock insights and Khata customer-detail scopes; selected vertical list in Stock UI test.")
