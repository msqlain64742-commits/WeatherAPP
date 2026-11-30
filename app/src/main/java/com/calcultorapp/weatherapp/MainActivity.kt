package com.calcultorapp.weatherapp

import android.annotation.SuppressLint
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var cityNameText: TextView
    private lateinit var temperatureText: TextView
    private lateinit var humidityText: TextView
    private lateinit var windText: TextView
    private lateinit var decriptionText: TextView
    private lateinit var cityNameInput: EditText
    private lateinit var refreshButton: Button
    private lateinit var weatherIcon: ImageView
    private val apiKey = "52b0545a0626651b48d3125dcab7356f"


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        cityNameText = findViewById(R.id.cityNameText)
        temperatureText = findViewById(R.id.temperatureText)
        humidityText = findViewById(R.id.humidityText)
        windText = findViewById(R.id.windText)
        decriptionText = findViewById(R.id.decriptionText)
        cityNameInput = findViewById(R.id.cityNameInput)
        refreshButton = findViewById(R.id.fetchWeatherButton)
        weatherIcon = findViewById(R.id.weatherIcon)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets

        }
        refreshButton.setOnClickListener {
            val cityName = cityNameInput.text.toString()
            if (cityName.isNotEmpty()) {
                fetchWeatherData(cityName)
            } else {
                Toast.makeText(
                    this,
                    "Please enter a city name",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        //Default City
        fetchWeatherData("London")
    }

    @SuppressLint("SetTextI18n")
    private fun fetchWeatherData(cityName: String) {
        if (apiKey.isBlank())
         {
            Toast.makeText(this, "Please enter a valid API key", Toast.LENGTH_SHORT).show()
            return
        }

        refreshButton.isEnabled = false
        lifecycleScope.launch{
            withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val encoded = URLEncoder.encode(cityName.trim(), "UTF-8")
                val url =
                    URL("https://api.openweathermap.org/data/2.5/weather?q=$encoded&appid=$apiKey&units=metric")
                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                val responseCode = connection.responseCode
                val stream = if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val response = stream.bufferedReader().use { it.readText() }
                if (responseCode !in 200..299) {
                    val errorMessage =
                        JSONObject(response).optString("message", "Weather not found")
                    throw Exception(errorMessage)
                }

                val json = JSONObject(response)
                val city = json.getString("name")
                val main = json.getJSONObject("main")
                val temperature = main.getDouble("temp")
                val humidity = main.getInt("humidity")
                val windSpeed = json.getJSONObject("wind").getDouble("speed")
                val description = json.getJSONArray("weather").getJSONObject(0)
                    .getString("description")
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

                runOnUiThread {
                    cityNameText.text = city
                    temperatureText.text = String.format(
                        Locale.getDefault(),
                        "%.1f°C",
                        temperature
                    )
                    humidityText.text = "$humidity%"
                    windText.text = String.format(
                        Locale.getDefault(),
                        "%.1f km/h",
                        windSpeed * 3.6
                    )
                    decriptionText.text = description
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this@MainActivity,
                        e.message ?: "Something went wrong",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                connection?.disconnect()
                runOnUiThread {
                    refreshButton.isEnabled = true
                }
            }
        }   }
    }
}