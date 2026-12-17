package com.example.agrosmartapp;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.location.Location;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HomeFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private TextView cropDateTextView, dateTextView, timeTextView, temperatureTextView;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    private static final String TOMORROW_API_KEY = "oSb62Ih7ETJcOm31GkXXQQSdxQCoOGcN";
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        db = FirebaseFirestore.getInstance();
        mAuth = FirebaseAuth.getInstance();

        ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle("Home");


        ImageView planningBackground, weatherBackground, tutorialBackground;
        cropDateTextView = view.findViewById(R.id.crop_calendar_date);
        dateTextView = view.findViewById(R.id.weather_date);
        timeTextView = view.findViewById(R.id.weather_time);
        temperatureTextView = view.findViewById(R.id.weather_temperature);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext());
        requestLocationPermission();

        // Initialize ImageView elements
        weatherBackground = view.findViewById(R.id.weather_background);
        planningBackground = view.findViewById(R.id.planning_background);
        tutorialBackground = view.findViewById(R.id.tutorials_background);

        float contrast = 0.8f;
        ColorMatrix colorMatrix = new ColorMatrix();
        colorMatrix.setSaturation(1);
        colorMatrix.setScale(contrast, contrast, contrast, 1);
        weatherBackground.setColorFilter(new ColorMatrixColorFilter(colorMatrix));

        // Set onClickListener for planningBackground
        planningBackground.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Fragment cropPlanningFragment = new PlaningCalendar();
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, cropPlanningFragment);
                transaction.addToBackStack(null);
                transaction.commit();

                if (getActivity() != null) {
                    MainActivity mainActivity = (MainActivity) getActivity();
                    NavigationView navigationView = mainActivity.findViewById(R.id.nav_view);

                    if (navigationView != null) {
                        navigationView.setCheckedItem(R.id.nav_calendar);
                    }
                }
            }
        });

        weatherBackground.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Fragment weatherForecastFragment = new WeatherForecast();
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, weatherForecastFragment);
                transaction.addToBackStack(null);
                transaction.commit();

                // Update the selected item in Navigation Drawer
                if (getActivity() != null) {
                    MainActivity mainActivity = (MainActivity) getActivity();
                    NavigationView navigationView = mainActivity.findViewById(R.id.nav_view);

                    if (navigationView != null) {
                        navigationView.setCheckedItem(R.id.nav_weather); // Use the correct menu ID
                    }
                }
            }
        });

        tutorialBackground.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Fragment guidesFragment = new GuidesFragment();

                // Begin the fragment transaction
                FragmentTransaction transaction = getParentFragmentManager().beginTransaction();
                transaction.replace(R.id.fragment_container, guidesFragment);
                transaction.addToBackStack(null);
                transaction.commit();

                // Update the selected item in Navigation Drawer
                if (getActivity() != null) {
                    MainActivity mainActivity = (MainActivity) getActivity();
                    NavigationView navigationView = mainActivity.findViewById(R.id.nav_view);

                    if (navigationView != null) {
                        navigationView.setCheckedItem(R.id.nav_guides); // Use the correct menu ID
                    }
                }
            }
        });

        fetchUserCropDate();

        return view;
    }

    private void fetchUserCropDate() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection("CropPlanningJobs")
                .whereEqualTo("usersID", user.getUid())
                .limit(1)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null || snapshots == null || snapshots.isEmpty()) return;

                    String dateStr = snapshots.getDocuments().get(0).getString("date");
                    if (dateStr == null) return;

                    try {
                        Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(dateStr);
                        cropDateTextView.setText(new SimpleDateFormat("dd MMMM yyyy (EEEE)", Locale.getDefault()).format(date));
                    } catch (Exception ignored) {
                        cropDateTextView.setText(dateStr);
                    }
                });
    }


    private void requestLocationPermission() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            getCurrentLocation();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                getCurrentLocation();
            } else {
                Toast.makeText(getContext(), "Location permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void getCurrentLocation() {
        // Check if permission is granted before requesting location
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null) {
                            fetchWeatherData(location.getLatitude(), location.getLongitude());
                        } else {
                            Toast.makeText(getContext(), "Unable to get location", Toast.LENGTH_SHORT).show();
                        }
                    });
        } else {
            // Request permission if it's not granted
            requestLocationPermission();
        }
    }

    private void fetchWeatherData(double latitude, double longitude) {
        String url = "https://api.tomorrow.io/v4/weather/realtime?location=" + latitude + "," + longitude + "&apikey=" + TOMORROW_API_KEY;
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(url).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                e.printStackTrace();
            }
            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        JSONObject jsonResponse = new JSONObject(response.body().string());
                        JSONObject data = jsonResponse.getJSONObject("data").getJSONObject("values");
                        String date = new SimpleDateFormat("dd MMMM yy", Locale.getDefault()).format(new Date());
                        //String time = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
                        String temperature = data.getString("temperature") + "°C";
                        getActivity().runOnUiThread(() -> {
                            dateTextView.setText(date);
                            //timeTextView.setText(time);
                            temperatureTextView.setText(temperature);
                        });
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                }
            }
        });
    }
}