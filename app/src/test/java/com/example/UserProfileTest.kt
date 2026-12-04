package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppDatabase
import com.example.data.ExpenseRepository
import com.example.data.UserProfileEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UserProfileTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: ExpenseRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ExpenseRepository(db.expenseDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun saveAndReadUserProfile_persistsAllFieldsLocally() = runTest {
        val profile = UserProfileEntity(
            fullName = "Aarav Sharma",
            profilePhotoPath = "/data/user/0/com.example/files/profile_media/avatar_1.jpg",
            contactNumber = "+91 98765 43210",
            email = "aarav@example.com",
            age = "26",
            gender = "Male",
            occupation = "Product Designer",
            upiId = "aarav@okaxis",
            paymentNote = "Scan & pay via UPI",
            paymentQrPath = "/data/user/0/com.example/files/profile_media/payment_qr_1.jpg"
        )

        repository.saveUserProfile(profile)
        val loaded = repository.userProfile.first()

        assertNotNull(loaded)
        assertEquals("Aarav Sharma", loaded?.fullName)
        assertEquals("+91 98765 43210", loaded?.contactNumber)
        assertEquals("26", loaded?.age)
        assertEquals("Male", loaded?.gender)
        assertEquals("aarav@okaxis", loaded?.upiId)
        assertEquals("/data/user/0/com.example/files/profile_media/payment_qr_1.jpg", loaded?.paymentQrPath)
    }
}
