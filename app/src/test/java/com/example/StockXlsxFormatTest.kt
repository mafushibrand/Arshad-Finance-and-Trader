package com.example

import com.example.util.StockXlsxFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class StockXlsxFormatTest {
  @Test fun excelColumnsUseBaseTwentySixNames(){
    assertEquals("A",StockXlsxFormat.columnName(0))
    assertEquals("Z",StockXlsxFormat.columnName(25))
    assertEquals("AA",StockXlsxFormat.columnName(26))
    assertEquals("AZ",StockXlsxFormat.columnName(51))
  }
  @Test fun xmlTextIsEscapedForValidWorkbook(){
    assertEquals("A &amp; B &lt;shop&gt; &quot;one&quot;",StockXlsxFormat.escapeXml("A & B <shop> \"one\""))
  }
}
