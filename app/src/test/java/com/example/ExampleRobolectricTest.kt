package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.entities.AssetEntity
import com.example.data.local.entities.EmployeeEntity
import com.example.data.repository.AssetRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("نت تأمین", appName)
    }

    @Test
    fun `test asset insertion and query`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repository = AssetRepository(db)

        val asset = AssetEntity(
            assetCode = "TEST-PC-101",
            category = "کامپیوتر",
            computerType = "کیس",
            brand = "Master Tech",
            model = "MP600",
            cpuType = "Core i5",
            cpuSeries = "12400",
            ramSize = "16 گیگابایت",
            status = "فعال - تحویل",
            currentLocationName = "فناوری اطلاعات"
        )

        val id = repository.insertAsset(asset)
        val retrieved = repository.getAssetById(id)

        assertNotNull(retrieved)
        assertEquals("TEST-PC-101", retrieved?.assetCode)
        assertEquals("Master Tech", retrieved?.brand)
    }

    @Test
    fun `test asset transfer workflow`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val repository = AssetRepository(db)

        val asset = AssetEntity(
            assetCode = "TEST-MN-202",
            category = "مانیتور",
            brand = "سامسونگ",
            model = "S24R350",
            screenSize = "24 اینچ",
            status = "موجود در انبار",
            currentLocationName = "انبار خدمات"
        )
        val assetId = repository.insertAsset(asset)
        val insertedAsset = repository.getAssetById(assetId)!!

        val emp = EmployeeEntity(
            fullName = "تست آزمایشی",
            personnelNumber = "998877",
            nationalCode = "0011223344",
            defaultLocation = "مالی"
        )
        val empId = repository.insertEmployee(emp)

        repository.transferAsset(
            asset = insertedAsset,
            newEmployeeId = empId,
            newEmployeeName = emp.fullName,
            newLocation = emp.defaultLocation,
            transferReason = "تخصیص تست",
            docNumber = "DOC-TEST-1"
        )

        val updatedAsset = repository.getAssetById(assetId)
        assertEquals(empId, updatedAsset?.currentEmployeeId)
        assertEquals("مالی", updatedAsset?.currentLocationName)

        val logs = repository.getLogsForAsset(assetId).first()
        assertEquals(2, logs.size) // 1 initial registration + 1 transfer
    }
}
