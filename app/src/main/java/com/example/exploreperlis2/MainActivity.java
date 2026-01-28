package com.example.exploreperlis2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import androidx.core.content.ContextCompat;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private Marker userMarker;
    private LatLng lastKnownLocation;
    private DrawerLayout drawerLayout;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private PlacesClient placesClient;
    private List<Marker> attractionMarkers = new ArrayList<>();
    private List<Marker> mosqueMarkers = new ArrayList<>();
    private List<Marker> restaurantMarkers = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), "AIzaSyAmeQ6IH51bFTtEQvsWrAzA43mRtiEpP7U");
        }
        placesClient = Places.createClient(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        updateNavHeader(navigationView);

        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                if (mMap != null) mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(6.4449, 100.2048), 12));
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(MainActivity.this, ProfileActivity.class));
            } else if (id == R.id.nav_about) {
                startActivity(new Intent(MainActivity.this, AboutActivity.class));
            } else if (id == R.id.nav_logout) {
                logoutUser();
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });

        EditText etSearch = findViewById(R.id.etSearch);
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(etSearch.getText().toString());
                return true;
            }
            return false;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) drawerLayout.closeDrawer(GravityCompat.START);
                else finish();
            }
        });

        setupChips();
        setupFABs();

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);
    }

    private BitmapDescriptor bitmapFromVector(Context context, int vectorResId) {
        Drawable vectorDrawable = ContextCompat.getDrawable(context, vectorResId);
        if (vectorDrawable == null) {
            return BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED);
        }
        vectorDrawable.setBounds(0, 0, vectorDrawable.getIntrinsicWidth(), vectorDrawable.getIntrinsicHeight());
        Bitmap bitmap = Bitmap.createBitmap(vectorDrawable.getIntrinsicWidth(),
                vectorDrawable.getIntrinsicHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        vectorDrawable.draw(canvas);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }
    private void updateNavHeader(NavigationView navigationView) {
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvName);

        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            String nameFromAuth = user.getDisplayName();

            if (nameFromAuth != null && !nameFromAuth.isEmpty()) {
                tvUsername.setText(nameFromAuth);
            } else {
                tvUsername.setText(user.getEmail());
            }

            String uid = user.getUid();
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (doc.exists() && doc.getString("name") != null) {
                    tvUsername.setText(doc.getString("name"));
                }
            });
        }
    }

    private void setupChips() {
        Chip chipAttraction = findViewById(R.id.chipAttraction);
        Chip chipMosque = findViewById(R.id.chipMosque);
        Chip chipRestaurant = findViewById(R.id.chipRestaurant);

        if (chipAttraction != null) chipAttraction.setOnCheckedChangeListener((button, isChecked) -> {
            showMarkers(attractionMarkers, isChecked); if (isChecked) zoomToMarkers(attractionMarkers);
        });
        if (chipMosque != null) chipMosque.setOnCheckedChangeListener((button, isChecked) -> {
            showMarkers(mosqueMarkers, isChecked); if (isChecked) zoomToMarkers(mosqueMarkers);
        });
        if (chipRestaurant != null) chipRestaurant.setOnCheckedChangeListener((button, isChecked) -> {
            showMarkers(restaurantMarkers, isChecked); if (isChecked) zoomToMarkers(restaurantMarkers);
        });
    }

    private void setupFABs() {
        findViewById(R.id.fab_refresh).setOnClickListener(v -> {
            startLocationUpdates();
            Toast.makeText(this, "Refreshing Location...", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.fab_my_location).setOnClickListener(v -> {
            if (lastKnownLocation != null) mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(lastKnownLocation, 15));
            else Toast.makeText(this, "GPS signal not found yet", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.fab_directions).setOnClickListener(v -> {
            Uri gmmIntentUri = Uri.parse("google.navigation:q=6.4409,100.1978");
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
            mapIntent.setPackage("com.google.android.apps.maps");
            startActivity(mapIntent);
        });
    }

    private void performSearch(String query) {
        if (query.isEmpty() || mMap == null) return;
        List<Marker> allMarkers = new ArrayList<>();
        allMarkers.addAll(attractionMarkers);
        allMarkers.addAll(mosqueMarkers);
        allMarkers.addAll(restaurantMarkers);

        boolean found = false;
        for (Marker m : allMarkers) {
            if (m.getTitle().toLowerCase().contains(query.toLowerCase())) {
                m.setVisible(true); mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(m.getPosition(), 16)); m.showInfoWindow();
                found = true; break;
            }
        }
        if (!found) {
            Geocoder geocoder = new Geocoder(this);
            try {
                List<Address> results = geocoder.getFromLocationName(query + ", Perlis", 1);
                if (results != null && !results.isEmpty()) {
                    Address addr = results.get(0);
                    LatLng pos = new LatLng(addr.getLatitude(), addr.getLongitude());
                    mMap.addMarker(new MarkerOptions()
                            .position(pos)
                            .title(addr.getFeatureName())
                            .snippet("Found via Google Maps")
                            .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(pos, 16));
                    Toast.makeText(this, "Location found: " + addr.getFeatureName(), Toast.LENGTH_SHORT).show();
                } else Toast.makeText(this, "Place not found in Perlis: " + query, Toast.LENGTH_SHORT).show();
            } catch (IOException e) {
                Toast.makeText(this, "Search error", Toast.LENGTH_SHORT).show();
            }
        }
    }

    // ========================== MARKERS ==========================
    private void addAllMarkers() {
        if (mMap == null) return;
        attractionMarkers.clear(); mosqueMarkers.clear(); restaurantMarkers.clear();

        // ===== Hardcoded Attractions =====
        addMarkerToList(6.6841, 100.1882, "Wang Kelian View Point", "Attraction", attractionMarkers);
        addMarkerToList(6.6433, 100.2033, "Kelam Cave", "Attraction", attractionMarkers);
        addMarkerToList(6.4333, 100.1500, "Kampung Wai", "Attraction", attractionMarkers);
        addMarkerToList(6.5161, 100.2222, "Perlis Ostrich Farm", "Attraction", attractionMarkers);
        addMarkerToList(6.4439, 100.2090, "Floating Market Perlis", "Attraction", attractionMarkers);

        // ===== Hardcoded Mosques =====
        addMarkerToList(6.4014, 100.1311, "Masjid Al-Hussain (Floating)", "Mosque", mosqueMarkers);
        addMarkerToList(6.4380, 100.2220, "State Mosque", "Mosque", mosqueMarkers);

        // ===== Hardcoded Restaurants =====
        addMarkerToList(6.4391, 100.2023, "Restoran Anjung Keli", "Restaurant", restaurantMarkers);
        addMarkerToList(6.4345, 100.1852, "Nusa Rimba", "Restaurant", restaurantMarkers);
    }
    private void loadMarkersFromDatabase() {

        String url = "http://10.0.2.2/ExplorePerlis/get_locations.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        JsonObjectRequest request = new JsonObjectRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    try {
                        JSONArray locations = response.getJSONArray("locations");

                        for (int i = 0; i < locations.length(); i++) {
                            JSONObject obj = locations.getJSONObject(i);

                            double lat = obj.getDouble("latitude");
                            double lng = obj.getDouble("longitude");
                            String name = obj.getString("name");
                            String type = obj.getString("type");

                            switch (type) {
                                case "Mosque":
                                    addMarkerToList(lat, lng, name, "Mosque", mosqueMarkers);
                                    break;

                                case "Restaurant":
                                    addMarkerToList(lat, lng, name, "Restaurant", restaurantMarkers);
                                    break;

                                default:
                                    addMarkerToList(lat, lng, name, "Attraction", attractionMarkers);
                                    break;
                            }
                        }

                    } catch (Exception e) {
                        Toast.makeText(this, "JSON Error", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(this, "Failed load markers", Toast.LENGTH_SHORT).show()
        );

        queue.add(request);
    }

    private void addMarkerToList(double lat, double lng, String title, String type, List<Marker> list) {
        Marker m;

        switch (type) {
            case "Attraction":
                m = mMap.addMarker(new MarkerOptions()
                        .position(new LatLng(lat, lng))
                        .title(title)
                        .icon(bitmapFromVector(this, R.drawable.ic_attraction)));
                break;
            case "Mosque":
                m = mMap.addMarker(new MarkerOptions()
                        .position(new LatLng(lat, lng))
                        .title(title)
                        .icon(bitmapFromVector(this, R.drawable.ic_mosque)));
                break;
            case "Restaurant":
                m = mMap.addMarker(new MarkerOptions()
                        .position(new LatLng(lat, lng))
                        .title(title)
                        .icon(bitmapFromVector(this, R.drawable.ic_restaurant)));
                break;
            default:
                m = mMap.addMarker(new MarkerOptions()
                        .position(new LatLng(lat, lng))
                        .title(title)
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                break;
        }

        if (m != null) {
            m.setVisible(false);
            list.add(m);
        }
    }

    private void showMarkers(List<Marker> list, boolean visible) {
        for (Marker m : list) m.setVisible(visible);
    }

    private void zoomToMarkers(List<Marker> list) {
        if (list.isEmpty()) return;
        LatLngBounds.Builder builder = new LatLngBounds.Builder();
        for (Marker m : list) builder.include(m.getPosition());
        mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(builder.build(), 150));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
            mMap.setMyLocationEnabled(true);

        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(6.4449, 100.2048), 11));

        // ===== Hardcoded markers =====
        addAllMarkers();

        // ===== Database markers =====
        loadMarkersFromDatabase();

        startLocationUpdates();
    }

    private void startLocationUpdates() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setMinUpdateIntervalMillis(2000).build();

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                if (result.getLastLocation() != null) {
                    Location loc = result.getLastLocation();
                    lastKnownLocation = new LatLng(loc.getLatitude(), loc.getLongitude());
                    updateUserMarker(lastKnownLocation);
                }
            }
        };
        fusedLocationClient.requestLocationUpdates(request, locationCallback, getMainLooper());
    }

    private void updateUserMarker(LatLng current) {
        if (mMap == null) return;
        if (userMarker != null) userMarker.remove();
        userMarker = mMap.addMarker(new MarkerOptions()
                .position(current)
                .title("You are here")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET)));
    }

    private void logoutUser() {
        auth.signOut();
        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
