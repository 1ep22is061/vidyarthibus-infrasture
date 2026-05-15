package com.example.vidyarthibus

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class ProfileActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etCollege: EditText
    private lateinit var etAddress: EditText
    private lateinit var tvDisplayName: TextView
    private lateinit var tvPassValidity: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        // Initialize views
        val btnBack = findViewById<ImageButton>(R.id.btnBack)
        val btnSave = findViewById<Button>(R.id.btnSaveProfile)
        etName = findViewById(R.id.etStudentName)
        etCollege = findViewById(R.id.etCollegeName)
        etAddress = findViewById(R.id.etAddress)
        tvDisplayName = findViewById(R.id.tvDisplayStudentName)
        tvPassValidity = findViewById(R.id.tvPassValidity)

        // Load existing profile data
        loadProfileData()

        // Set Pass Validity (Today to next year this date)
        setPassValidityDate()

        btnBack.setOnClickListener {
            finish()
        }

        btnSave.setOnClickListener {
            saveProfileData()
        }
    }

    private fun setPassValidityDate() {
        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        val today = sdf.format(calendar.time)
        
        calendar.add(Calendar.YEAR, 1)
        val nextYear = sdf.format(calendar.time)
        
        tvPassValidity.text = getString(R.string.pass_validity_format, today, nextYear)
    }

    private fun loadProfileData() {
        val prefs = getSharedPreferences("UserProfile", MODE_PRIVATE)
        val name = prefs.getString("name", "John Doe")
        val college = prefs.getString("college", "East Point College of Engineering")
        val address = prefs.getString("address", "123, Main Road, Hosakote, Bengaluru - 562114")

        etName.setText(name)
        etCollege.setText(college)
        etAddress.setText(address)
        tvDisplayName.text = name
    }

    private fun saveProfileData() {
        val name = etName.text.toString()
        val college = etCollege.text.toString()
        val address = etAddress.text.toString()

        if (name.isEmpty() || college.isEmpty() || address.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val prefs = getSharedPreferences("UserProfile", MODE_PRIVATE)
        prefs.edit().apply {
            putString("name", name)
            putString("college", college)
            putString("address", address)
            apply()
        }

        tvDisplayName.text = name
        Toast.makeText(this, "Profile Updated Successfully", Toast.LENGTH_SHORT).show()
    }
}