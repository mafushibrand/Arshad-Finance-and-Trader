from pathlib import Path
import sys

root = Path(sys.argv[1])
p = root / "app/src/main/java/com/example/ui/screens/PremiumInventoryScreen.kt"
s = p.read_text(encoding="utf-8")
old = "    }\n        }\n      }\n    }\n    if (visible.isEmpty()) item {"
new = "    }\n    if (visible.isEmpty()) item {"
if old not in s:
    raise SystemExit("Unexpected Stock insight block braces; refusing unsafe rewrite")
s = s.replace(old, new, 1)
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
if old not in s:
    raise SystemExit("Unexpected Khata customer-detail scope; refusing unsafe rewrite")
p.write_text(s.replace(old, new, 1), encoding="utf-8")

print("Fixed Stock insights and Khata customer-detail composable scopes.")
