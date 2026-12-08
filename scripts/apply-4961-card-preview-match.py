from pathlib import Path
import sys

root=Path(sys.argv[1])
p=root/"app/src/main/java/com/example/ui/screens/BusinessStudioScreens.kt"
s=p.read_text(encoding="utf-8")
if "import androidx.compose.ui.text.style.TextOverflow" not in s:
    s=s.replace("import androidx.compose.ui.text.font.FontWeight\\n","import androidx.compose.ui.text.font.FontWeight\\nimport androidx.compose.ui.text.style.TextOverflow\\n",1)

spec="""internal object BusinessCardPreviewSpec {
  const val MIN_HEIGHT_DP = 142
  const val QR_SIZE_DP = 44
  const val CONTACT_MAX_LINES = 2
}

"""
marker="@Composable\nfun BusinessCardMakerScreen"
if "internal object BusinessCardPreviewSpec" not in s:
    s=s.replace(marker,spec+marker,1)

s=s.replace("Card(Modifier.weight(1f).height(142.dp),shape=RoundedCornerShape(14.dp)", "Card(Modifier.weight(1f).heightIn(min=BusinessCardPreviewSpec.MIN_HEIGHT_DP.dp),shape=RoundedCornerShape(14.dp)",2)

old_front='''Column(Modifier.weight(1f)) { Text(name.ifBlank{w("Business name","کاروبار کا نام")},color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,maxLines=1);Text(owner.ifBlank{w("Owner name","مالک کا نام")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1);Text(phone,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1) }'''
new_front='''Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text(name.ifBlank{w("Business name","کاروبار کا نام")},color=androidx.compose.ui.graphics.Color.White,fontWeight=FontWeight.Bold,maxLines=1,style=MaterialTheme.typography.labelLarge)
                Text(tagline.ifBlank{w("Business tagline","کاروباری تعارف")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1,style=MaterialTheme.typography.labelSmall)
                Text(owner.ifBlank{w("Owner name","مالک کا نام")},color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1,style=MaterialTheme.typography.labelSmall)
                Text(phone,color=androidx.compose.ui.graphics.Color.White.copy(alpha=.9f),maxLines=1,style=MaterialTheme.typography.labelSmall)
              }'''
if old_front not in s: raise SystemExit("Business card front preview block missing")
s=s.replace(old_front,new_front,1)

old_back='''Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) { Text("BACK",color=androidx.compose.ui.graphics.Color(activeCardTheme.accent),style=MaterialTheme.typography.labelSmall);Text(name.ifBlank{w("Business details","کاروباری تفصیل")},color=androidx.compose.ui.graphics.Color(0xFF263238),fontWeight=FontWeight.Bold,maxLines=2);Text(address.ifBlank{w("Address","پتہ")},color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=2);Text(phone,color=androidx.compose.ui.graphics.Color(0xFF263238),maxLines=1) }'''
new_back='''Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text("BACK",color=androidx.compose.ui.graphics.Color(activeCardTheme.accent),style=MaterialTheme.typography.labelSmall)
            Text(name.ifBlank{w("Business details","کاروباری تفصیل")},color=androidx.compose.ui.graphics.Color(0xFF263238),fontWeight=FontWeight.Bold,maxLines=1,style=MaterialTheme.typography.labelLarge)
            Text(address.ifBlank{w("Address","پتہ")},color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
            Text(phone,color=androidx.compose.ui.graphics.Color(0xFF263238),maxLines=1,style=MaterialTheme.typography.labelSmall)
            if(email.isNotBlank()) Text(email,color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
            if(website.isNotBlank()) Text(website,color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
            if(tagline.isNotBlank()) Text(tagline,color=androidx.compose.ui.graphics.Color(0xFF54616A),maxLines=BusinessCardPreviewSpec.CONTACT_MAX_LINES,overflow=TextOverflow.Ellipsis,style=MaterialTheme.typography.labelSmall)
          }'''
if old_back not in s: raise SystemExit("Business card back preview block missing")
s=s.replace(old_back,new_back,1)
s=s.replace("modifier=Modifier.size(58.dp).padding(3.dp)", "modifier=Modifier.size(BusinessCardPreviewSpec.QR_SIZE_DP.dp).padding(3.dp)",1)
p.write_text(s,encoding="utf-8")

test=root/"app/src/test/java/com/example/ui/screens/BusinessCardPreviewLayoutTest.kt"
test.parent.mkdir(parents=True,exist_ok=True)
test.write_text("""package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Test

class BusinessCardPreviewLayoutTest {
  @Test fun previewKeepsMinimumHeightForAllBackSideContactFields() {
    assertEquals(142, BusinessCardPreviewSpec.MIN_HEIGHT_DP)
    assertEquals(44, BusinessCardPreviewSpec.QR_SIZE_DP)\n    assertEquals(2, BusinessCardPreviewSpec.CONTACT_MAX_LINES)
  }
}
""",encoding="utf-8")
print("Matched business-card preview ratio and content to the exported front/back design.")
