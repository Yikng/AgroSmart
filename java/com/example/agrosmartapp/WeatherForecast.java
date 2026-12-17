package com.example.agrosmartapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;

import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.squareup.picasso.BuildConfig;
import com.squareup.picasso.MemoryPolicy;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.OkHttp3Downloader;
import com.squareup.picasso.Picasso;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import com.google.android.gms.location.Priority;

public class WeatherForecast extends Fragment {

    TextView precipitationText, humidityText, windSpeedText;
    TextView dateDataText, locationNameText, currentTempText, weatherDescText;

    private RecyclerView hourlyForecastRecycler;
    private WeatherForecast.HourlyForecastAdapter hourlyAdapter;
    private List<WeatherForecast.HourlyForecast> hourlyForecastList;

    private RecyclerView weeklyForecastRecycler;
    private WeatherForecast.WeeklyForecastAdapter weeklyAdapter;
    private List<WeatherForecast.WeeklyForecast> weeklyForecastList;

    private static final String TOMORROW_API_KEY = "oSb62Ih7ETJcOm31GkXXQQSdxQCoOGcN";
    private FusedLocationProviderClient fusedLocationClient;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_weather_forecast, container, false);

        ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle("Weather Forecast");

        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).updateNavigationDrawerSelection(R.id.nav_weather);
        }

        // 设置 Picasso
        setupPicasso();

        initializeViews(view);
        setupRecyclerViews(view);
        initializeLocation();

        return view;
    }

    private void setupPicasso() {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();

        Picasso picasso = new Picasso.Builder(requireContext())
                .downloader(new OkHttp3Downloader(client))
                .indicatorsEnabled(BuildConfig.DEBUG)
                .loggingEnabled(true)
                .build();

        try {
            Picasso.setSingletonInstance(picasso);
        } catch (IllegalStateException e) {
            Log.w("Picasso", "Picasso instance already exists.");
        }
    }

    private void initializeViews(View view) {
        precipitationText = view.findViewById(R.id.precipitation);
        humidityText = view.findViewById(R.id.humidity);
        windSpeedText = view.findViewById(R.id.wind_speed);
        dateDataText = view.findViewById(R.id.date_data);
        locationNameText = view.findViewById(R.id.location_name);
        currentTempText = view.findViewById(R.id.current_temp);
        weatherDescText = view.findViewById(R.id.weather_desc);
    }

    private void setupRecyclerViews(View view) {
        // 设置每小时预报RecyclerView
        hourlyForecastRecycler = view.findViewById(R.id.hourly_forecast_recycler);
        hourlyForecastRecycler.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        hourlyForecastList = new ArrayList<>();
        hourlyAdapter = new WeatherForecast.HourlyForecastAdapter(hourlyForecastList);
        hourlyForecastRecycler.setAdapter(hourlyAdapter);

        // 设置每周预报RecyclerView
        weeklyForecastRecycler = view.findViewById(R.id.weekly_forecast_recycler);
        weeklyForecastRecycler.setLayoutManager(new LinearLayoutManager(getContext()));
        weeklyForecastList = new ArrayList<>();
        weeklyAdapter = new WeatherForecast.WeeklyForecastAdapter(weeklyForecastList);
        weeklyForecastRecycler.setAdapter(weeklyAdapter);
    }

    private void initializeLocation() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        requestLocationAndFetchWeather();
    }

    private void requestLocationAndFetchWeather() {
        if (ActivityCompat.checkSelfPermission(requireContext(), android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ActivityCompat.checkSelfPermission(requireContext(), android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        // Try to get the last known location first
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        fetchWeatherData(location.getLatitude(), location.getLongitude());
                    } else {
                        requestNewLocation(); // Request new location if last known location is unavailable
                    }
                }).addOnFailureListener(e -> {
                    Toast.makeText(requireContext(), "Error getting last known location: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    fetchWeatherData(3.1517, 101.6942); // Use default location
                });
    }

    private static final int REQUEST_LOCATION_PERMISSION = 1001;
    private void requestNewLocation() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(requireActivity(),
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    REQUEST_LOCATION_PERMISSION);
            return;
        }

        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(1000)
                .build();

        fusedLocationClient.requestLocationUpdates(locationRequest, new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult == null) return;
                for (Location location : locationResult.getLocations()) {
                    fetchWeatherData(location.getLatitude(), location.getLongitude());
                    fusedLocationClient.removeLocationUpdates(this); // Stop updates after getting the first fix
                }
            }
        }, Looper.getMainLooper());
    }

    private void fetchWeatherData(double latitude, double longitude) {
        getLocationName(latitude, longitude);
        fetchCurrentWeatherData(latitude, longitude);
        fetchHourlyForecastData(latitude, longitude);
        fetchWeeklyForecastData(latitude, longitude);
    }

    private void getLocationName(double latitude, double longitude) {
        if (!isAdded() || getContext() == null) {
            return;
        }
        Geocoder geocoder = new Geocoder(getContext(), Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address address = addresses.get(0);
                String cityName = address.getLocality();
                String stateName = address.getAdminArea();
                final String locationName = (cityName != null ? cityName : "") +
                        (stateName != null ? ", " + stateName : "");

                requireActivity().runOnUiThread(() -> locationNameText.setText(locationName.isEmpty() ? "Unknown Location" : locationName));
            }
        } catch (IOException e) {
            Log.e("WeatherMonitoring", "Geocoding error: " + e.getMessage());
            requireActivity().runOnUiThread(() -> locationNameText.setText("Location Unavailable"));
        }
    }

    private void fetchCurrentWeatherData(double latitude, double longitude) {
        OkHttpClient client = new OkHttpClient();
        String apiUrl = "https://api.tomorrow.io/v4/timelines?" +
                "location=" + latitude + "," + longitude +
                "&fields=temperature,humidity,windSpeed,precipitationIntensity,weatherCode" +
                "&timesteps=current" +
                "&units=metric" +
                "&apikey=" + TOMORROW_API_KEY;

        Request request = new Request.Builder().url(apiUrl).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e("WeatherMonitoring", "Current API Request Failed: " + e.getMessage());
                requireActivity().runOnUiThread(() -> Toast.makeText(requireContext(),
                        "Failed to fetch current weather", Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject jsonResponse = new JSONObject(response.body().string());
                        JSONObject values = jsonResponse.getJSONObject("data")
                                .getJSONArray("timelines")
                                .getJSONObject(0)
                                .getJSONArray("intervals")
                                .getJSONObject(0)
                                .getJSONObject("values");

                        double temp = values.getDouble("temperature");
                        int humidity = values.getInt("humidity");
                        double windSpeed = values.getDouble("windSpeed");
                        double precipitation = values.optDouble("precipitationIntensity", 0.0);
                        int weatherCode = values.getInt("weatherCode");

                        String currentDate = new SimpleDateFormat("dd MMMM yyyy", Locale.getDefault())
                                .format(new Date());

                        requireActivity().runOnUiThread(() -> {
                            dateDataText.setText(currentDate);
                            currentTempText.setText(String.format(Locale.getDefault(), "%.0f°C", temp));
                            weatherDescText.setText(getWeatherDescriptionFromCode(weatherCode));
                            humidityText.setText(String.format("Humidity\n%d%%", humidity));
                            windSpeedText.setText(String.format("Wind Speed\n%.1f km/h", windSpeed));
                            precipitationText.setText(String.format("Precipitation\n%.1f mm", precipitation));
                        });

                    } catch (Exception e) {
                        Log.e("WeatherMonitoring", "JSON Parsing Error: " + e.getMessage());
                        requireActivity().runOnUiThread(() -> Toast.makeText(requireContext(),
                                "Error parsing weather data", Toast.LENGTH_SHORT).show());
                    }
                }
            }
        });
    }

    /**
     * 使用 Tomorrow.io API 获取每小时预报数据（示例仅取前 24 小时）
     */
    private void fetchHourlyForecastData(double latitude, double longitude) {
        OkHttpClient client = new OkHttpClient();
        String apiUrl = "https://api.tomorrow.io/v4/timelines?location=" + latitude + "," + longitude +
                "&fields=temperature,weatherCode" +
                "&timesteps=1h&units=metric&apikey=" + TOMORROW_API_KEY;
        Request request = new Request.Builder().url(apiUrl).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e("WeatherMonitoring", "Hourly API Request Failed: " + e.getMessage());
            }
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if(response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject jsonResponse = new JSONObject(response.body().string());
                        JSONArray intervals = jsonResponse.getJSONObject("data")
                                .getJSONArray("timelines").getJSONObject(0)
                                .getJSONArray("intervals");
                        hourlyForecastList.clear();

                        // 取前 24 个小时的数据
                        int count = Math.min(intervals.length(), 24);
                        SimpleDateFormat inFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault());
                        inFormat.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
                        SimpleDateFormat outFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
                        for (int i = 0; i < count; i++) {
                            JSONObject interval = intervals.getJSONObject(i);
                            String startTime = interval.getString("startTime");
                            Date date = inFormat.parse(startTime);
                            String formattedTime = outFormat.format(date);

                            JSONObject values = interval.getJSONObject("values");
                            double temp = values.getDouble("temperature");
                            int weatherCode = values.getInt("weatherCode");
                            String temperature = String.format(Locale.getDefault(), "%.0f°C", temp);
                            String iconUrl = getIconUrlForWeatherCode(weatherCode);

                            hourlyForecastList.add(new WeatherForecast.HourlyForecast(formattedTime, temperature, iconUrl));
                        }
                        requireActivity().runOnUiThread(() -> hourlyAdapter.notifyDataSetChanged());
                    } catch (Exception e) {
                        Log.e("WeatherMonitoring", "Hourly JSON Parsing Error: " + e.getMessage());
                    }
                }
            }
        });
    }

    /**
     * 使用 Tomorrow.io API 获取每日预报数据
     */
    private void fetchWeeklyForecastData(double latitude, double longitude) {
        weeklyForecastList.clear();
        String url = String.format(
                "https://api.tomorrow.io/v4/timelines?" +
                        "location=%f,%f" +
                        "&fields=temperatureMax,temperatureMin,weatherCode" +
                        "&timesteps=1d" +
                        "&units=metric" +
                        "&calendar_days=8" +
                        "&apikey=%s",
                latitude, longitude, TOMORROW_API_KEY
        );

        Log.d("WeatherMonitoring", "Weekly forecast URL: " + url);

        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder()
                .url(url)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                Log.e("WeatherMonitoring", "API Call Failed: " + e.getMessage());
                requireActivity().runOnUiThread(() ->
                        Toast.makeText(requireContext(),
                                "Failed to fetch weekly forecast",
                                Toast.LENGTH_SHORT).show()
                );
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (!response.isSuccessful()) {
                    Log.e("WeatherMonitoring", "Unsuccessful response: " + response.code());
                    return;
                }

                try {
                    String jsonData = response.body().string();
                    Log.d("WeatherMonitoring", "API Response: " + jsonData);
                    JSONObject jsonObject = new JSONObject(jsonData);
                    JSONArray intervals = jsonObject.getJSONObject("data")
                            .getJSONArray("timelines")
                            .getJSONObject(0)
                            .getJSONArray("intervals");

                    List<WeatherForecast.WeeklyForecast> tempList = new ArrayList<>();

                    // 获取今天的日期
                    Calendar today = Calendar.getInstance();
                    today.set(Calendar.HOUR_OF_DAY, 0);
                    today.set(Calendar.MINUTE, 0);
                    today.set(Calendar.SECOND, 0);
                    today.set(Calendar.MILLISECOND, 0);

                    // 遍历所有可用的预报数据
                    for (int i = 0; i < intervals.length(); i++) {
                        JSONObject interval = intervals.getJSONObject(i);
                        String startTime = interval.getString("startTime");
                        JSONObject values = interval.getJSONObject("values");

                        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
                        inputFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
                        Date date = inputFormat.parse(startTime);

                        Calendar forecastDate = Calendar.getInstance();
                        forecastDate.setTime(date);
                        forecastDate.set(Calendar.HOUR_OF_DAY, 0);
                        forecastDate.set(Calendar.MINUTE, 0);
                        forecastDate.set(Calendar.SECOND, 0);
                        forecastDate.set(Calendar.MILLISECOND, 0);

                        // 只添加今天和将来的日期
                        if (!forecastDate.before(today)) {
                            SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.US);
                            String dayOfWeek = dayFormat.format(date);

                            double maxTemp = values.getDouble("temperatureMax");
                            double minTemp = values.getDouble("temperatureMin");
                            int weatherCode = values.getInt("weatherCode");

                            WeatherForecast.WeeklyForecast forecast = new WeatherForecast.WeeklyForecast(
                                    dayOfWeek,
                                    String.format(Locale.US, "%.0f°C", minTemp),
                                    String.format(Locale.US, "%.0f°C", maxTemp),
                                    getIconUrlForWeatherCode(weatherCode)
                            );

                            tempList.add(forecast);
                            Log.d("WeatherMonitoring", "Added forecast for: " + dayOfWeek);
                        }
                    }

                    weeklyForecastList.addAll(tempList);
                    Log.d("WeatherMonitoring", "Total forecasts added: " + weeklyForecastList.size());

                    requireActivity().runOnUiThread(() -> {
                        weeklyAdapter.notifyDataSetChanged();
                        if (weeklyForecastList.isEmpty()) {
                            Toast.makeText(requireContext(),
                                    "No weekly forecast data available",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

                } catch (Exception e) {
                    Log.e("WeatherMonitoring", "Weekly JSON Parsing Error: " + e.getMessage());
                    e.printStackTrace();
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(),
                                    "Error parsing weekly forecast data",
                                    Toast.LENGTH_SHORT).show()
                    );
                }
            }
        });
    }

    private String getWeatherDescriptionFromCode(int code) {
        switch (code) {
            case 0: return "Unknown";
            case 1000: return "Clear, Sunny";
            case 1001: return "Cloudy";
            case 1100: return "Mostly Clear";
            case 1101: return "Partly Cloudy";
            case 1102: return "Mostly Cloudy";
            case 2000: return "Fog";
            case 2100: return "Light Fog";
            case 3000: return "Light Wind";
            case 3001: return "Wind";
            case 3002: return "Strong Wind";
            case 4000: return "Drizzle";
            case 4001: return "Rain";
            case 4200: return "Light Rain";
            case 4201: return "Heavy Rain";
            case 5000: return "Snow";
            case 5001: return "Flurries";
            case 5100: return "Light Snow";
            case 5101: return "Heavy Snow";
            case 6000: return "Freezing Drizzle";
            case 6001: return "Freezing Rain";
            case 6200: return "Light Freezing Rain";
            case 6201: return "Heavy Freezing Rain";
            case 7000: return "Ice Pellets";
            case 7101: return "Heavy Ice Pellets";
            case 7102: return "Light Ice Pellets";
            case 8000: return "Thunderstorm";
            default: return "Unknown";
        }
    }

    private String getIconUrlForWeatherCode(int code) {
        // 使用 weatherapi.com 的图标，它们的 CDN 更稳定
        String baseUrl = "https://cdn.weatherapi.com/weather/64x64/day/";
        String iconCode;

        switch (code) {
            case 1000: // 晴天
                iconCode = "113.png";
                break;
            case 1001: // 多云
                iconCode = "119.png";
                break;
            case 1100: // 大部分晴朗
                iconCode = "116.png";
                break;
            case 1101: // 部分多云
                iconCode = "116.png";
                break;
            case 1102: // 大部分多云
                iconCode = "122.png";
                break;
            case 2000: // 雾
            case 2100: // 轻雾
                iconCode = "248.png";
                break;
            case 4000: // 毛毛雨
            case 4200: // 小雨
                iconCode = "296.png";
                break;
            case 4001: // 雨
            case 4201: // 大雨
                iconCode = "308.png";
                break;
            case 5000: // 雪
            case 5100: // 小雪
                iconCode = "326.png";
                break;
            case 5101: // 大雪
                iconCode = "338.png";
                break;
            case 8000: // 雷雨
                iconCode = "389.png";
                break;
            default:
                iconCode = "113.png"; // 默认晴天图标
                break;
        }

        return baseUrl + iconCode;
    }


    // ------------------------------
    // 数据模型和适配器部分
    // ------------------------------

    public static class HourlyForecast {
        private final String time;
        private final String temperature;
        private final String iconUrl;

        public HourlyForecast(String time, String temperature, String iconUrl) {
            this.time = time;
            this.temperature = temperature;
            this.iconUrl = iconUrl;
        }

        public String getTime() {
            return time;
        }

        public String getTemperature() {
            return temperature;
        }

        public String getIconUrl() {
            return iconUrl;
        }
    }

    public static class HourlyForecastAdapter extends RecyclerView.Adapter<WeatherForecast.HourlyForecastAdapter.HourlyForecastViewHolder> {
        private final List<WeatherForecast.HourlyForecast> hourlyForecastList;

        public HourlyForecastAdapter(List<WeatherForecast.HourlyForecast> hourlyForecastList) {
            this.hourlyForecastList = hourlyForecastList;
        }

        @NonNull
        @Override
        public WeatherForecast.HourlyForecastAdapter.HourlyForecastViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_hourly_forecast, parent, false);
            return new WeatherForecast.HourlyForecastAdapter.HourlyForecastViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull WeatherForecast.HourlyForecastAdapter.HourlyForecastViewHolder holder, int position) {
            WeatherForecast.HourlyForecast forecast = hourlyForecastList.get(position);
            holder.hourlyTime.setText(forecast.getTime());
            holder.hourlyTemp.setText(forecast.getTemperature());

            String iconUrl = forecast.getIconUrl();
            Log.d("WeatherIcon", "Loading icon from URL: " + iconUrl); // 添加日志

            Picasso.get()
                    .load(iconUrl)
                    .placeholder(R.drawable.default_weather_icon)
                    .error(R.drawable.error_weather_icon)
                    //.networkPolicy(NetworkPolicy.NO_CACHE)  // 禁用缓存
                    //.memoryPolicy(MemoryPolicy.NO_CACHE)
                    .into(holder.hourlyIcon, new com.squareup.picasso.Callback() {
                        @Override
                        public void onSuccess() {
                            Log.d("WeatherIcon", "Icon loaded successfully");
                        }

                        @Override
                        public void onError(Exception e) {
                            Log.e("WeatherIcon", "Error loading icon: " + e.getMessage());
                            // 加载失败时显示默认图标
                            holder.hourlyIcon.setImageResource(R.drawable.default_weather_icon);
                        }
                    });
        }

        @Override
        public int getItemCount() {
            return hourlyForecastList.size();
        }

        public static class HourlyForecastViewHolder extends RecyclerView.ViewHolder {
            TextView hourlyTime;
            TextView hourlyTemp;
            ImageView hourlyIcon;

            public HourlyForecastViewHolder(@NonNull View itemView) {
                super(itemView);
                hourlyTime = itemView.findViewById(R.id.hourly_time);
                hourlyTemp = itemView.findViewById(R.id.hourly_temp);
                hourlyIcon = itemView.findViewById(R.id.hourly_icon);
            }
        }
    }

    public static class WeeklyForecast {
        private final String day;
        private final String minTemp;
        private final String maxTemp;
        private final String iconUrl;

        public WeeklyForecast(String day, String minTemp, String maxTemp, String iconUrl) {
            this.day = day;
            this.minTemp = minTemp;
            this.maxTemp = maxTemp;
            this.iconUrl = iconUrl;
        }

        public String getDay() {
            return day;
        }

        public String getMinTemp() {
            return minTemp;
        }

        public String getMaxTemp() {
            return maxTemp;
        }

        public String getIconUrl() {
            return iconUrl;
        }
    }

    public static class WeeklyForecastAdapter extends RecyclerView.Adapter<WeatherForecast.WeeklyForecastAdapter.WeeklyForecastViewHolder> {
        private final List<WeatherForecast.WeeklyForecast> weeklyForecastList;

        public WeeklyForecastAdapter(List<WeatherForecast.WeeklyForecast> weeklyForecastList) {
            this.weeklyForecastList = weeklyForecastList;
        }

        @NonNull
        @Override
        public WeatherForecast.WeeklyForecastAdapter.WeeklyForecastViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_weekly_weather, parent, false);
            return new WeatherForecast.WeeklyForecastAdapter.WeeklyForecastViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull WeatherForecast.WeeklyForecastAdapter.WeeklyForecastViewHolder holder, int position) {
            WeatherForecast.WeeklyForecast forecast = weeklyForecastList.get(position);
            holder.weeklyDay.setText(forecast.getDay());
            holder.weeklyMinTemp.setText(forecast.getMinTemp());
            holder.weeklyMaxTemp.setText(forecast.getMaxTemp());

            String iconUrl = forecast.getIconUrl();
            Log.d("WeatherIcon", "Loading weekly icon from URL: " + iconUrl);

            Picasso.get()
                    .load(iconUrl)
                    .placeholder(R.drawable.default_weather_icon)
                    .error(R.drawable.error_weather_icon)
                    //.networkPolicy(NetworkPolicy.NO_CACHE)
                    //.memoryPolicy(MemoryPolicy.NO_CACHE)
                    .into(holder.weeklyIcon, new com.squareup.picasso.Callback() {
                        @Override
                        public void onSuccess() {
                            Log.d("WeatherIcon", "Icon loaded successfully");
                        }

                        @Override
                        public void onError(Exception e) {
                            Log.e("WeatherIcon", "Error loading icon: " + e.getMessage());
                            // 加载失败时显示默认图标
                            holder.weeklyIcon.setImageResource(R.drawable.default_weather_icon);
                        }
                    });

            // 禁用 SeekBar 的触摸事件
            holder.temperatureSeekBar.setOnTouchListener((v, event) -> true);

            try {
                int minTemp = Integer.parseInt(forecast.getMinTemp().replace("°C", "").trim());
                int maxTemp = Integer.parseInt(forecast.getMaxTemp().replace("°C", "").trim());
                holder.temperatureSeekBar.setMax(maxTemp - minTemp);
                holder.temperatureSeekBar.setProgress((maxTemp - minTemp) / 2);
            } catch (Exception e) {
                Log.e("WeatherMonitoring", "SeekBar Error: " + e.getMessage());
            }
        }

        @Override
        public int getItemCount() {
            return weeklyForecastList.size();
        }

        public static class WeeklyForecastViewHolder extends RecyclerView.ViewHolder {
            TextView weeklyDay, weeklyMinTemp, weeklyMaxTemp;
            ImageView weeklyIcon;
            SeekBar temperatureSeekBar;

            public WeeklyForecastViewHolder(@NonNull View itemView) {
                super(itemView);
                weeklyDay = itemView.findViewById(R.id.weekly_day);
                weeklyMinTemp = itemView.findViewById(R.id.weekly_min_temp);
                weeklyMaxTemp = itemView.findViewById(R.id.weekly_max_temp);
                weeklyIcon = itemView.findViewById(R.id.weekly_icon);
                temperatureSeekBar = itemView.findViewById(R.id.temperature_seekbar);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestLocationAndFetchWeather();
            } else {
                Toast.makeText(requireContext(), "Location permission denied. Using default location.",
                        Toast.LENGTH_SHORT).show();
                fetchWeatherData(3.1517, 101.6942); //使用默认位置（吉隆坡）
            }
        }
    }
}