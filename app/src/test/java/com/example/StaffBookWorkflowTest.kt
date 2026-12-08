package com.example
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.business.*
import com.example.data.local.FinanceDatabase
import com.example.data.model.Account
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date
import java.util.Locale
@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
class StaffBookWorkflowTest {
 private val context:Context=ApplicationProvider.getApplicationContext()
 private fun db()=Room.inMemoryDatabaseBuilder(context,FinanceDatabase::class.java).addCallback(BusinessSchema.callback).build()
 @Test fun staffAttendanceAndPayrollPersistAndPostCashAtomically()=runBlocking {
  val db=db();try {
   val dao=db.financeDao();val account=dao.insertAccount(Account(name="Cash",accountType="Cash",balance=5000.0,accountNumber="STAFF-CASH"));val core=BusinessCore(db)
   val staff=core.createStaffMember("Ali","Cashier","03001234567",30000.0)
   val date=java.util.Calendar.getInstance().apply {set(java.util.Calendar.DAY_OF_MONTH,15);set(java.util.Calendar.HOUR_OF_DAY,12);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0)}.timeInMillis
   core.markStaffAttendance(staff.id,date,"PRESENT");core.markStaffAttendance(staff.id,date+86400000,"HALF_DAY")
   assertTrue(runCatching {core.markStaffAttendance(staff.id,date,"PRESENT")}.isFailure)
   core.payStaffSalary(staff.id,1500.0,account,date,"Half-month advance")
   assertEquals(3500.0,dao.getAllAccountsList().single().balance,0.000001)
   assertEquals(1,dao.getTransactionCount());assertEquals(1,db.businessDao().allRecords().count {it.kind=="STAFF_PAYROLL"})
   assertTrue(runCatching {core.payStaffSalary(staff.id,1000.0,account,date,"Overpayment")}.isFailure)
   assertEquals(3500.0,dao.getAllAccountsList().single().balance,0.000001)
  } finally {db.close()}
 }
}
