package com.mateszedlak.ledcontroller

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.mateszedlak.ledcontroller.databinding.FragmentFirstBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

/** LED Controller Fragment */
class FirstFragment : Fragment() {

    private var _binding: FragmentFirstBinding? = null
    private var controlsEnabled = false
    private val binding get() = _binding!!

    private var nsdHelper: NsdHelper? = null
    private var discoveryJob: Job? = null
    private var discoveryTimeoutJob: Job? = null

    // Debounce jobs for sliders
    private var brightnessJob: Job? = null
    private var bpmJob: Job? = null
    private var wavelengthJob: Job? = null

    // Track last send time for immediate first request
    private var brightnessLastSent = 0L
    private var bpmLastSent = 0L
    private var wavelengthLastSent = 0L

    // Pending values (latest value in queue)
    private var brightnessPending: Int? = null
    private var bpmPending: Float? = null
    private var wavelengthPending: Float? = null

    // Discovered device URL
    private var discoveredBaseUrl: String? = null
    private var autoRefreshJob: Job? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFirstBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupPaletteSpinner()
        setupSliders()
        setupButtons()
        // Disable all controls until status is retrieved
        setControlsEnabled(false)

        // Start automatic discovery immediately
        startDiscovery()
    }

    private fun setupPaletteSpinner() {
        val paletteOptions = resources.getStringArray(R.array.palette_options)
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            paletteOptions
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.paletteSpinner.adapter = adapter
        binding.paletteSpinner.setSelection(0)

        binding.paletteSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (controlsEnabled) {
                    applyPalette(position)
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                // Do nothing
            }
        }
    }

    private fun setupSliders() {
        // Brightness slider - update UI immediately, send request after user stops
        binding.brightnessSlider.addOnChangeListener { _, value, fromUser ->
            binding.brightnessValue.text = value.toInt().toString()
            if (fromUser && controlsEnabled) {
                val intValue = value.toInt()
                val now = System.currentTimeMillis()

                // If no recent request (>300ms ago), send immediately
                if (now - brightnessLastSent > 300) {
                    brightnessLastSent = now
                    brightnessPending = null
                    brightnessJob?.cancel()
                    applyBrightness(intValue)
                } else {
                    // Queue the latest value and schedule
                    brightnessPending = intValue
                    brightnessJob?.cancel()
                    brightnessJob = lifecycleScope.launch {
                        delay(300)
                        brightnessPending?.let {
                            brightnessPending = null
                            brightnessLastSent = System.currentTimeMillis()
                            applyBrightness(it)
                        }
                    }
                }
            }
        }

        // BPM slider - update UI immediately, send request after user stops
        binding.bpmSlider.addOnChangeListener { _, value, fromUser ->
            binding.bpmValue.text = String.format(Locale.US, "%.1f", value)
            if (fromUser && controlsEnabled) {
                val now = System.currentTimeMillis()

                // If no recent request (>300ms ago), send immediately
                if (now - bpmLastSent > 300) {
                    bpmLastSent = now
                    bpmPending = null
                    bpmJob?.cancel()
                    applyBpm(value)
                } else {
                    // Queue the latest value and schedule
                    bpmPending = value
                    bpmJob?.cancel()
                    bpmJob = lifecycleScope.launch {
                        delay(300)
                        bpmPending?.let {
                            bpmPending = null
                            bpmLastSent = System.currentTimeMillis()
                            applyBpm(it)
                        }
                    }
                }
            }
        }

        // Wavelength slider - update UI immediately, send request after user stops
        binding.wavelengthSlider.addOnChangeListener { _, value, fromUser ->
            binding.wavelengthValue.text = String.format(Locale.US, "%.2f", value)
            if (fromUser && controlsEnabled) {
                val now = System.currentTimeMillis()

                // If no recent request (>300ms ago), send immediately
                if (now - wavelengthLastSent > 300) {
                    wavelengthLastSent = now
                    wavelengthPending = null
                    wavelengthJob?.cancel()
                    applyWavelength(value)
                } else {
                    // Queue the latest value and schedule
                    wavelengthPending = value
                    wavelengthJob?.cancel()
                    wavelengthJob = lifecycleScope.launch {
                        delay(300)
                        wavelengthPending?.let {
                            wavelengthPending = null
                            wavelengthLastSent = System.currentTimeMillis()
                            applyWavelength(it)
                        }
                    }
                }
            }
        }
    }

    private fun setupButtons() {
        // Removed Get Status button; only discovery and quick actions
        binding.buttonDiscover.setOnClickListener { startDiscovery(force = true) }
        binding.buttonOn.setOnClickListener { quickBrightness(255) }
        binding.buttonOff.setOnClickListener { quickBrightness(0) }
    }

    private fun startDiscovery(force: Boolean = false) {
        if (!force && discoveredBaseUrl != null) return // already discovered
        discoveryJob?.cancel(); discoveryTimeoutJob?.cancel()
        updateStatus(getString(R.string.discovering))
        showSnackbar(getString(R.string.discovering))
        nsdHelper?.stop()
        nsdHelper = NsdHelper(requireContext(), serviceType = "_http._tcp.", targetNameSubstring = "ledstrip")
        nsdHelper?.start(object : NsdHelper.Callback {
            override fun onDeviceFound(hostAddress: String, port: Int, fullUrl: String) {
                discoveryTimeoutJob?.cancel()
                discoveryJob = lifecycleScope.launch(Dispatchers.Main) {
                    discoveredBaseUrl = fullUrl
                    updateStatus(getString(R.string.device_found, hostAddress))
                    showSnackbar(getString(R.string.device_found, fullUrl))
                    getStatus()
                    startAutoRefresh()
                }
            }
            override fun onError(message: String) {
                lifecycleScope.launch(Dispatchers.Main) {
                    updateStatus(getString(R.string.discovery_failed, message))
                    showError(getString(R.string.discovery_failed, message))
                }
            }
        })
        // Timeout after 10 seconds
        discoveryTimeoutJob = lifecycleScope.launch {
            delay(10_000)
            nsdHelper?.stop()
            if (discoveredBaseUrl == null) {
                updateStatus(getString(R.string.discovery_failed, "timeout"))
                showError(getString(R.string.discovery_failed, "timeout"))
            }
        }
    }

    private fun startAutoRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = lifecycleScope.launch {
            while (true) {
                delay(5000) // refresh every 5 seconds
                discoveredBaseUrl?.let { getStatus() }
            }
        }
    }

    private fun setControlsEnabled(enabled: Boolean) {
        controlsEnabled = enabled
        binding.brightnessSlider.isEnabled = enabled
        binding.bpmSlider.isEnabled = enabled
        binding.wavelengthSlider.isEnabled = enabled
        binding.paletteSpinner.isEnabled = enabled
        binding.buttonOn.isEnabled = enabled
        binding.buttonOff.isEnabled = enabled
    }

    private fun applyBrightness(brightness: Int) {
        sendSingleParameter("brightness", brightness.toString())
    }

    private fun applyBpm(bpm: Float) {
        sendSingleParameter("bpm", bpm.toString())
    }

    private fun applyWavelength(wavelength: Float) {
        sendSingleParameter("wavelength", wavelength.toString())
    }

    private fun applyPalette(palette: Int) {
        sendSingleParameter("palette", palette.toString())
    }

    private fun sendSingleParameter(paramName: String, paramValue: String) {
        val deviceUrl = discoveredBaseUrl
        if (deviceUrl == null) {
            showError("Device not discovered yet")
            return
        }

        val params = "$paramName=$paramValue"
        Log.d(TAG, "Applying $paramName: $paramValue")

        lifecycleScope.launch {
            try {
                val response = sendPostRequest(deviceUrl, "/api/led", params)
                withContext(Dispatchers.Main) {
                    if (!response.success) {
                        showError(response.error ?: "Failed to apply $paramName")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e(TAG, "Error applying $paramName", e)
                    showError("Error: ${e.message}")
                }
            }
        }
    }

    private fun getStatus() {
        val deviceUrl = discoveredBaseUrl
        if (deviceUrl == null) {
            return // silent until discovered
        }

        Log.i(TAG, "Getting status")
        updateStatus(getString(R.string.status_sending))

        lifecycleScope.launch {
            try {
                val response = sendGetRequest(deviceUrl, "/api/status")
                withContext(Dispatchers.Main) {
                    if (response.success && response.data != null) {
                        parseAndDisplayStatus(response.data)
                    } else {
                        updateStatus(getString(R.string.status_error, response.error ?: "Unknown error"))
                        showError(response.error ?: "Failed to get status")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e(TAG, "Error getting status", e)
                    updateStatus(getString(R.string.status_error, e.message ?: "Connection error"))
                    showError("Error: ${e.message}")
                }
            }
        }
    }

    private fun quickBrightness(brightness: Int) {
        val deviceUrl = discoveredBaseUrl
        if (deviceUrl == null) {
            showError("Device not discovered yet")
            return
        }

        val params = "brightness=$brightness"
        Log.i(TAG, "Quick brightness: $params")

        lifecycleScope.launch {
            try {
                val response = sendPostRequest(deviceUrl, "/api/led", params)
                withContext(Dispatchers.Main) {
                    if (response.success) {
                        binding.brightnessSlider.value = brightness.toFloat()
                        showSnackbar("Brightness set to $brightness")
                    } else {
                        showError(response.error ?: "Failed to set brightness")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Log.e(TAG, "Error setting brightness", e)
                    showError("Error: ${e.message}")
                }
            }
        }
    }

    private suspend fun sendPostRequest(baseUrl: String, endpoint: String, params: String): ApiResponse {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL("$baseUrl$endpoint?$params")
                Log.d(TAG, "POST: $url")

                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "POST"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")

                val responseCode = connection.responseCode
                Log.d(TAG, "Response code: $responseCode")

                if (responseCode in 200..299) {
                    ApiResponse(success = true, responseCode = responseCode)
                } else {
                    ApiResponse(
                        success = false,
                        responseCode = responseCode,
                        error = "HTTP $responseCode"
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "POST request failed", e)
                ApiResponse(success = false, error = e.message ?: "Connection failed")
            }
        }
    }

    private suspend fun sendGetRequest(baseUrl: String, endpoint: String): ApiResponse {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL("$baseUrl$endpoint")
                Log.d(TAG, "GET: $url")

                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 5000
                connection.readTimeout = 5000

                val responseCode = connection.responseCode
                Log.d(TAG, "Response code: $responseCode")

                if (responseCode in 200..299) {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    Log.d(TAG, "Response: $response")
                    ApiResponse(success = true, responseCode = responseCode, data = response)
                } else {
                    ApiResponse(
                        success = false,
                        responseCode = responseCode,
                        error = "HTTP $responseCode"
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "GET request failed", e)
                ApiResponse(success = false, error = e.message ?: "Connection failed")
            }
        }
    }

    private fun parseAndDisplayStatus(jsonData: String) {
        try {
            val json = JSONObject(jsonData)
            Log.d(TAG, "Parsing status JSON: $json")
            val brightness = json.optInt("brightness", 255)
            val bpm = json.optDouble("bpm", 3.0).toFloat()
            val wavelength = json.optDouble("waveLengthScale", 0.01).toFloat()
            val palette = json.optInt("paletteIndex", 7)
            Log.d(TAG, "Parsed values - Brightness: $brightness, BPM: $bpm, Wavelength: $wavelength, Palette: $palette")

            // Update UI with received values
            try {
                binding.brightnessSlider.value = brightness.toFloat()
                binding.bpmSlider.value = bpm
                binding.wavelengthSlider.value = wavelength.coerceIn(0.01f, 10.0f)
                binding.paletteSpinner.setSelection(palette.coerceIn(0, 7))
            } catch (e: Exception) {
                Log.e(TAG, "Error updating UI with status values", e)
            }

            val statusText = getString(
                R.string.status_received,
                brightness,
                bpm,
                wavelength,
                palette
            )
            updateStatus(statusText)
            showSnackbar("Status loaded")

            // Enable controls after successfully loading status
            setControlsEnabled(true)
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing status", e)
            updateStatus("Error parsing status: ${e.message}")
        }
    }

    private fun updateStatus(message: String) {
        binding.statusText.text = message
    }

    private fun showSnackbar(message: String) {
        val root = view?.findViewById<View>(R.id.first_fragment_root) ?: binding.root
        Snackbar.make(root, message, Snackbar.LENGTH_SHORT).show()
    }

    private fun showError(message: String) {
        val root = view?.findViewById<View>(R.id.first_fragment_root) ?: binding.root
        Snackbar.make(root, message, Snackbar.LENGTH_LONG)
            .setAction("OK") { }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        autoRefreshJob?.cancel(); autoRefreshJob = null
        brightnessJob?.cancel(); bpmJob?.cancel(); wavelengthJob?.cancel(); discoveryJob?.cancel()
        discoveryTimeoutJob?.cancel(); discoveryTimeoutJob = null
        nsdHelper?.stop(); nsdHelper = null
        _binding = null
    }

    companion object {
        private const val TAG = "FirstFragment"
    }

    data class ApiResponse(
        val success: Boolean,
        val responseCode: Int = 0,
        val data: String? = null,
        val error: String? = null
    )
}
