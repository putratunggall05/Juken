package com.simpletuner.juken

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.google.android.material.card.MaterialCardView
import java.util.Locale

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {

    private val viewModel: EcuViewModel by activityViewModels()
    private val statViews = mutableMapOf<String, TextView>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rpmGauge = view.findViewById<ArcRpmView>(R.id.rpmGauge)
        val identityText = view.findViewById<TextView>(R.id.identityText)
        val statGrid = view.findViewById<LinearLayout>(R.id.statGrid)

        buildStatGrid(statGrid)

        view.findViewById<View>(R.id.startLiveButton).setOnClickListener {
            if (viewModel.connected.value != true) {
                Toast.makeText(requireContext(), "Hubungkan ECU terlebih dahulu melalui tab Connect", Toast.LENGTH_SHORT).show()
            } else {
                viewModel.startLive()
                requireActivity().window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }

        view.findViewById<View>(R.id.pollLiveButton).setOnClickListener {
            viewModel.stopLive()
            requireActivity().window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        viewModel.connected.observe(viewLifecycleOwner) { connected ->
            identityText.text = if (connected == true) "ECU ONLINE" else "ECU OFFLINE"
            identityText.setTextColor(if (connected == true) Color.rgb(80, 220, 160) else Color.rgb(255, 184, 77))
        }

        viewModel.ecuIdentity.observe(viewLifecycleOwner) { id ->
            if (viewModel.connected.value == true) {
                identityText.text = if (id.isNotBlank()) "ECU ONLINE · $id" else "ECU ONLINE"
            }
        }

        viewModel.liveFrame.observe(viewLifecycleOwner) { frame ->
            rpmGauge.setRpm(frame.rpm)
            statViews["TPS"]?.text = "${frame.tpsPercent}%"
            statViews["AFR"]?.text = String.format(Locale.US, "%.1f", frame.afr)
            statViews["IGNITION"]?.text = String.format(Locale.US, "%.1f°", frame.ignitionTiming)
            statViews["BATTERY"]?.text = String.format(Locale.US, "%.1f V", frame.batteryVolt)
            statViews["IAT"]?.text = String.format(Locale.US, "%.1f °C", frame.intakeTemp)
            // Protokol proyek menamai field ini EOT; sumber suhu/sensor fisiknya
            // perlu dikonfirmasi pada ECU sebelum dianggap sebagai oil temperature.
            statViews["ENGINE OIL TEMP"]?.text = String.format(Locale.US, "%.1f °C", frame.exhaustTemp)
        }
    }

    private fun buildStatGrid(container: LinearLayout) {
        container.removeAllViews()
        val labels = listOf("TPS", "AFR", "IGNITION", "BATTERY", "IAT", "ENGINE OIL TEMP")
        labels.forEach { label ->
            val card = MaterialCardView(requireContext()).apply {
                radius = dp(12).toFloat()
                cardElevation = 0f
                setCardBackgroundColor(Color.rgb(25, 34, 51))
                strokeWidth = dp(1)
                setStrokeColor(Color.rgb(45, 58, 78))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                }
            }
            val content = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
                setPadding(dp(3), dp(4), dp(3), dp(4))
            }
            val title = TextView(requireContext()).apply {
                text = label
                textSize = 9f
                setTextColor(Color.rgb(151, 168, 190))
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                gravity = android.view.Gravity.CENTER
                maxLines = 2
            }
            val value = TextView(requireContext()).apply {
                text = "--"
                textSize = 15f
                setTextColor(Color.WHITE)
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                gravity = android.view.Gravity.CENTER
                maxLines = 1
            }
            content.addView(title)
            content.addView(value)
            card.addView(content)
            container.addView(card)
            statViews[label] = value
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}
