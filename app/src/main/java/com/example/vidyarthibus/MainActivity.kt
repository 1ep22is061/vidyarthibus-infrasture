package com.example.vidyarthibus

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PorterDuff
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.animation.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.firebase.database.*
import java.util.*

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var database: DatabaseReference
    private var currentRoute = "KA51_A123"
    private var dashboardListener: ValueEventListener? = null
    
    private lateinit var statusLabel: TextView
    private lateinit var crowdMeter: ProgressBar
    private lateinit var tvEta: TextView
    private lateinit var tvNotice: TextView
    private lateinit var routeJourneyProgress: ProgressBar
    private var googleMapView: com.google.android.gms.maps.MapView? = null
    
    private val busNames = arrayOf(
        "KA-KA-01 (Bengaluru Exp)", 
        "KA-KA-02 (Hubballi Special)", 
        "KA-KA-03 (Belagavi Airavat)",
        "KA-KA-04 (Mysuru Rajahamsa)",
        "KA-KA-05 (Mangaluru Vaibhav)",
        "KA-KA-06 (Kalaburagi Sarige)"
    )
    
    private val colorGreen = "#4CAF50"
    private val colorYellow = "#FFC107"
    private val colorRed = "#F44336"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadLocale()
        setContentView(R.layout.activity_main)

        database = FirebaseDatabase.getInstance().getReference("bus_routes")
        
        crowdMeter = findViewById(R.id.crowdMeter)
        statusLabel = findViewById(R.id.statusLabel)
        tvEta = findViewById(R.id.tvEta)
        tvNotice = findViewById(R.id.tvNotice)
        routeJourneyProgress = findViewById(R.id.routeJourneyProgress)
        googleMapView = findViewById(R.id.mapView)
        
        val spinner = findViewById<Spinner>(R.id.routeSpinner)
        val btnEmpty = findViewById<Button>(R.id.btnEmpty)
        val btnAvg = findViewById<Button>(R.id.btnAverage)
        val btnFull = findViewById<Button>(R.id.btnFull)
        val btnReset = findViewById<Button>(R.id.btnReset)
        val btnEmergency = findViewById<Button>(R.id.btnEmergency)
        val btnLang = findViewById<Button>(R.id.btnLang)
        val btnCheckIn = findViewById<Button>(R.id.btnCheckIn)
        val appLogo = findViewById<ImageView>(R.id.appLogo)
        
        googleMapView?.onCreate(savedInstanceState)
        googleMapView?.getMapAsync(this)

        appLogo.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, busNames)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentRoute = busNames[position].replace(" ", "_")
                startDashboardListener(currentRoute)
                updateEtaDisplay(currentRoute)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnEmpty.setOnClickListener { updateStatus("FREE") }
        btnAvg.setOnClickListener { updateStatus("AVG") }
        btnFull.setOnClickListener { updateStatus("FULL") }
        btnReset.setOnClickListener { 
            database.child(currentRoute).child("status").setValue("FREE")
        }

        btnCheckIn.setOnClickListener {
            Toast.makeText(this, "Success: Checked-in to Bus $currentRoute", Toast.LENGTH_LONG).show()
        }

        btnEmergency.setOnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))
        }

        btnLang.setOnClickListener {
            val currentLang = getSharedPreferences("Settings", MODE_PRIVATE).getString("My_Lang", "en")
            setLocale(if (currentLang == "en") "kn" else "en")
            recreate()
        }

        tvNotice.isSelected = true 
        setupMapAnimations()
        startDashboardListener(currentRoute)
        updateEtaDisplay(currentRoute)
    }

    private fun startDashboardListener(route: String) {
        dashboardListener?.let { database.child(currentRoute).removeEventListener(it) }

        dashboardListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = snapshot.child("status").getValue(String::class.java) ?: "FREE"
                updateDashboardUI(status)
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        database.child(route).addValueEventListener(dashboardListener!!)
    }

    private fun updateStatus(status: String) {
        database.child(currentRoute).child("status").setValue(status)
        database.child(currentRoute).child("timestamp").setValue(ServerValue.TIMESTAMP)
    }

    private fun updateDashboardUI(status: String) {
        val colorStr = when (status) {
            "AVG" -> colorYellow
            "FULL" -> colorRed
            else -> colorGreen
        }
        val color = Color.parseColor(colorStr)
        
        crowdMeter.progress = when (status) {
            "AVG" -> 60
            "FULL" -> 100
            else -> 20
        }
        crowdMeter.progressTintList = ColorStateList.valueOf(color)
        
        statusLabel.text = when(status) {
            "FULL" -> getString(R.string.status_full)
            "AVG" -> getString(R.string.status_average)
            else -> getString(R.string.status_available)
        }
        statusLabel.setTextColor(color)
    }

    private fun updateEtaDisplay(route: String) {
        val etaMap = mapOf(
            "KA-KA-01_(Bengaluru_Exp)" to "15 mins",
            "KA-KA-02_(Hubballi_Special)" to "45 mins",
            "KA-KA-03_(Belagavi_Airavat)" to "10 mins",
            "KA-KA-04_(Mysuru_Rajahamsa)" to "20 mins",
            "KA-KA-05_(Mangaluru_Vaibhav)" to "55 mins",
            "KA-KA-06_(Kalaburagi_Sarige)" to "35 mins",
        )
        tvEta.text = getString(R.string.eta_format, etaMap[route] ?: "N/A")
    }

    private fun setupMapAnimations() {
        val layout1 = findViewById<View>(R.id.busLayout1)
        val layout2 = findViewById<View>(R.id.busLayout2)
        val layout3 = findViewById<View>(R.id.busLayout3)
        val layout4 = findViewById<View>(R.id.busLayout4)
        val layout5 = findViewById<View>(R.id.busLayout5)
        val layout6 = findViewById<View>(R.id.busLayout6)

        val img1 = findViewById<ImageView>(R.id.mockBus1)
        val img2 = findViewById<ImageView>(R.id.mockBus2)
        val img3 = findViewById<ImageView>(R.id.mockBus3)
        val img4 = findViewById<ImageView>(R.id.mockBus4)
        val img5 = findViewById<ImageView>(R.id.mockBus5)
        val img6 = findViewById<ImageView>(R.id.mockBus6)

        val lbl1 = findViewById<TextView>(R.id.busLabel1)
        val lbl2 = findViewById<TextView>(R.id.busLabel2)
        val lbl3 = findViewById<TextView>(R.id.busLabel3)
        val lbl4 = findViewById<TextView>(R.id.busLabel4)
        val lbl5 = findViewById<TextView>(R.id.busLabel5)
        val lbl6 = findViewById<TextView>(R.id.busLabel6)

        val density = resources.displayMetrics.density
        animateBus(view = layout1, fx = 0f, tx = 160f * density, fy = 150f * density, ty = 150f * density, duration = 10000, updateMainProgress = true)
        animateBus(view = layout2, fx = 160f * density, tx = 160f * density, fy = 150f * density, ty = 300f * density, duration = 8000, updateMainProgress = false)
        animateBus(view = layout3, fx = 160f * density, tx = 320f * density, fy = 300f * density, ty = 300f * density, duration = 7000, updateMainProgress = false)
        
        // Additional buses with different paths
        animateBus(view = layout4, fx = 320f * density, tx = 160f * density, fy = 300f * density, ty = 150f * density, duration = 9000, updateMainProgress = false)
        animateBus(view = layout5, fx = 0f, tx = 320f * density, fy = 150f * density, ty = 300f * density, duration = 12000, updateMainProgress = false)
        animateBus(view = layout6, fx = 160f * density, tx = 160f * density, fy = 0f, ty = 150f * density, duration = 11000, updateMainProgress = false)

        linkMarkerToDatabase("KA-KA-01_(Bengaluru_Exp)", img1, lbl1)
        linkMarkerToDatabase("KA-KA-02_(Hubballi_Special)", img2, lbl2)
        linkMarkerToDatabase("KA-KA-03_(Belagavi_Airavat)", img3, lbl3)
        linkMarkerToDatabase("KA-KA-04_(Mysuru_Rajahamsa)", img4, lbl4)
        linkMarkerToDatabase("KA-KA-05_(Mangaluru_Vaibhav)", img5, lbl5)
        linkMarkerToDatabase("KA-KA-06_(Kalaburagi_Sarige)", img6, lbl6)
    }

    private fun linkMarkerToDatabase(busId: String, icon: ImageView, label: TextView) {
        database.child(busId).child("status").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val status = snapshot.getValue(String::class.java) ?: "FREE"
                val colorStr = when (status) {
                    "AVG" -> colorYellow
                    "FULL" -> colorRed
                    else -> colorGreen
                }
                val color = Color.parseColor(colorStr)
                icon.setColorFilter(color, PorterDuff.Mode.SRC_IN)
                label.text = status
                label.setTextColor(color)
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun animateBus(view: View, fx: Float, tx: Float, fy: Float, ty: Float, duration: Long, updateMainProgress: Boolean) {
        val anim = TranslateAnimation(fx, tx, fy, ty)
        anim.duration = duration
        anim.repeatCount = Animation.INFINITE
        anim.repeatMode = Animation.REVERSE
        anim.interpolator = LinearInterpolator()
        
        if (updateMainProgress) {
            anim.setAnimationListener(object : Animation.AnimationListener {
                override fun onAnimationStart(animation: Animation?) {}
                override fun onAnimationEnd(animation: Animation?) {}
                override fun onAnimationRepeat(animation: Animation?) {
                    val currentProgress = routeJourneyProgress.progress
                    routeJourneyProgress.progress = (currentProgress + 10) % 100
                }
            })
        }
        
        view.startAnimation(anim)
    }

    override fun onMapReady(map: GoogleMap) {
        // Center on Karnataka State
        val karnataka = com.google.android.gms.maps.model.LatLng(15.3173, 75.7139)
        map.moveCamera(com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(karnataka, 6.5f))
        
        // Add a polyline for the main route
        map.addPolyline(com.google.android.gms.maps.model.PolylineOptions()
            .add(com.google.android.gms.maps.model.LatLng(12.9716, 77.5946)) // Bengaluru
            .add(com.google.android.gms.maps.model.LatLng(13.3409, 77.1006)) // Tumakuru
            .add(com.google.android.gms.maps.model.LatLng(15.3647, 75.1240)) // Hubballi
            .add(com.google.android.gms.maps.model.LatLng(15.8497, 74.4977)) // Belagavi
            .color(Color.BLUE)
            .width(8f))
    }

    private fun setLocale(lang: String) {
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration()
        config.setLocale(locale)
        baseContext.resources.updateConfiguration(config, baseContext.resources.displayMetrics)
        getSharedPreferences("Settings", MODE_PRIVATE).edit().putString("My_Lang", lang).apply()
    }

    private fun loadLocale() {
        val lang = getSharedPreferences("Settings", MODE_PRIVATE).getString("My_Lang", "en") ?: "en"
        setLocale(lang)
    }

    override fun onResume() { super.onResume(); googleMapView?.onResume() }
    override fun onPause() { super.onPause(); googleMapView?.onPause() }
    override fun onDestroy() { super.onDestroy(); googleMapView?.onDestroy() }
    override fun onLowMemory() { super.onLowMemory(); googleMapView?.onLowMemory() }
}