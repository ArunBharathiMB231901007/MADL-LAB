package com.example.ebpredictor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible

class MainActivity : AppCompatActivity() {

    // Holds (qty EditText, hrs EditText) per preset
    private val presetViews = mutableMapOf<String, Pair<EditText, EditText>>()
    private val customDevices = mutableListOf<DeviceUtils.Device>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val presetsContainer = findViewById<LinearLayout>(R.id.presetsContainer)
        val customName       = findViewById<EditText>(R.id.customName)
        val customWatts      = findViewById<EditText>(R.id.customWatts)
        val customHours      = findViewById<EditText>(R.id.customHours)
        val addCustomBtn     = findViewById<Button>(R.id.addCustomBtn)
        val customListView   = findViewById<LinearLayout>(R.id.customList)
        val calculateBtn     = findViewById<Button>(R.id.calculateBtn)
        val resultsCard      = findViewById<View>(R.id.resultsCard)
        val tvUnits          = findViewById<TextView>(R.id.tvUnits)
        val tvEnergy         = findViewById<TextView>(R.id.tvEnergy)
        val tvFixed          = findViewById<TextView>(R.id.tvFixed)
        val tvTotal          = findViewById<TextView>(R.id.tvTotal)
        val tvSlabBreakdown  = findViewById<TextView>(R.id.tvSlabBreakdown)
        val tvDeviceBreakdown= findViewById<TextView>(R.id.tvDeviceBreakdown)

        // Build preset rows dynamically
        DeviceUtils.PRESETS.forEach { preset ->
            val row = LayoutInflater.from(this)
                .inflate(R.layout.item_device_row, presetsContainer, false)

            row.findViewById<TextView>(R.id.deviceName).text = preset.displayName

            val etQty = row.findViewById<EditText>(R.id.etQty)
            val etHrs = row.findViewById<EditText>(R.id.etHours)
            etQty.hint = "0"
            etHrs.setText(preset.defaultHours.toString())

            presetsContainer.addView(row)
            presetViews[preset.id] = Pair(etQty, etHrs)
        }

        // Add custom appliance
        addCustomBtn.setOnClickListener {
            val name  = customName.text.toString().trim()
            val watts = customWatts.text.toString().toIntOrNull()
            val hrs   = customHours.text.toString().toDoubleOrNull()

            if (name.isEmpty() || watts == null || hrs == null || watts <= 0 || hrs <= 0) {
                Toast.makeText(this, "Enter valid name, watts, and hours", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val device = DeviceUtils.Device(name, watts, 1, hrs)
            customDevices.add(device)
            customName.text.clear()
            customWatts.text.clear()
            customHours.text.clear()

            // Add chip to custom list
            val chip = TextView(this).apply {
                text = "✕  $name  (${watts}W · ${hrs}h/day)"
                textSize = 13f
                setPadding(20, 10, 20, 10)
                setBackgroundResource(R.drawable.chip_bg)
                tag = device
                setOnClickListener {
                    customDevices.remove(device)
                    customListView.removeView(this)
                }
            }
            customListView.addView(chip)
        }

        // Calculate
        calculateBtn.setOnClickListener {
            val allDevices = mutableListOf<DeviceUtils.Device>()

            // Collect preset entries
            DeviceUtils.PRESETS.forEach { preset ->
                val (etQty, etHrs) = presetViews[preset.id] ?: return@forEach
                val qty = etQty.text.toString().toIntOrNull() ?: 0
                val hrs = etHrs.text.toString().toDoubleOrNull() ?: preset.defaultHours
                if (qty > 0) {
                    allDevices.add(DeviceUtils.Device(preset.displayName, preset.watts, qty, hrs))
                }
            }

            // Add custom appliances
            allDevices.addAll(customDevices)

            if (allDevices.isEmpty()) {
                Toast.makeText(this, "Please add at least one appliance", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val totalUnits = DeviceUtils.calculateTotalUnits(allDevices)
            val result     = BillCalculator.calculate(totalUnits)

            // Populate results
            tvUnits.text  = "$totalUnits kWh"
            tvEnergy.text = "₹${result.energyCharge}"
            tvFixed.text  = "₹${result.fixedCharge}"
            tvTotal.text  = "₹${result.totalBill}"

            // Slab breakdown
            val slabSb = StringBuilder()
            result.slabDetails.forEach { s ->
                if (s.unitsUsed > 0) {
                    slabSb.append("${s.label} units  ×  ₹${s.rate}  =  ₹${s.amount}\n")
                }
            }
            slabSb.append("Fixed charge  =  ₹${result.fixedCharge}")
            tvSlabBreakdown.text = slabSb.toString().trim()

            // Device breakdown sorted by consumption
            val deviceSb = StringBuilder()
            allDevices
                .sortedByDescending { it.monthlyKwh }
                .forEach { d ->
                    val kwh = String.format("%.1f", d.monthlyKwh)
                    deviceSb.append("${d.quantity}× ${d.name}  →  $kwh kWh/month\n")
                }
            tvDeviceBreakdown.text = deviceSb.toString().trim()

            resultsCard.isVisible = true
            resultsCard.post {
                (resultsCard.parent as? ScrollView)?.smoothScrollTo(0, resultsCard.top)
            }
        }
    }
}
