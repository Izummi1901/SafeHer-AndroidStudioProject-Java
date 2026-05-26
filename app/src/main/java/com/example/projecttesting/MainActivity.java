package com.example.projecttesting;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private Button btnSos, btnCall112, btnManageContacts;
    private FusedLocationProviderClient fusedLocationClient;
    private ContactStorage contactStorage;

    private int volumePressCount = 0;
    private long firstVolumePressTime = 0;

    private static final int REQUIRED_VOLUME_PRESSES = 3;
    private static final long PRESS_WINDOW_MS = 3000;

    private final ActivityResultLauncher<String> smsPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    checkAllPermissionsAndSendSOS();
                } else {
                    Toast.makeText(this, "SMS permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    checkAllPermissionsAndSendSOS();
                } else {
                    Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnSos = findViewById(R.id.btnSos);
        btnCall112 = findViewById(R.id.btnCall112);
        btnManageContacts = findViewById(R.id.btnManageContacts);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        contactStorage = new ContactStorage(this);

        btnManageContacts.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ManageContactsActivity.class);
            startActivity(intent);
        });

        btnCall112.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:112"));
            startActivity(intent);
        });

        btnSos.setOnClickListener(v ->
                Toast.makeText(this, "Long press SOS to send emergency alert", Toast.LENGTH_SHORT).show()
        );

        btnSos.setOnLongClickListener(v -> {
            checkAllPermissionsAndSendSOS();
            return true;
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {

            handleVolumeSosTrigger();
            return true;
        }

        return super.onKeyDown(keyCode, event);
    }

    private void handleVolumeSosTrigger() {
        long currentTime = System.currentTimeMillis();

        if (firstVolumePressTime == 0 ||
                currentTime - firstVolumePressTime > PRESS_WINDOW_MS) {
            firstVolumePressTime = currentTime;
            volumePressCount = 1;
        } else {
            volumePressCount++;
        }

        if (volumePressCount >= REQUIRED_VOLUME_PRESSES) {
            volumePressCount = 0;
            firstVolumePressTime = 0;

            Toast.makeText(this, "Volume SOS triggered", Toast.LENGTH_SHORT).show();
            checkAllPermissionsAndSendSOS();
        }
    }

    private void checkAllPermissionsAndSendSOS() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            smsPermissionLauncher.launch(Manifest.permission.SEND_SMS);
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
            return;
        }

        sendSOS();
    }

    private void sendSOS() {
        List<String> contacts = contactStorage.getAllContacts();

        if (contacts.isEmpty()) {
            Toast.makeText(this, "Please save at least one trusted contact", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();

            fusedLocationClient.getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            cancellationTokenSource.getToken()
                    )
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            sendSmsDirectly(location, contacts);
                        } else {
                            Toast.makeText(this, "Fresh location not available. Trying last known location...", Toast.LENGTH_SHORT).show();
                            sendLastKnownLocation(contacts);
                        }
                    })
                    .addOnFailureListener(e -> {
                        Toast.makeText(this, "Failed to get fresh location. Trying last known location...", Toast.LENGTH_SHORT).show();
                        sendLastKnownLocation(contacts);
                    });

        } catch (SecurityException e) {
            Toast.makeText(this, "Location permission missing", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendLastKnownLocation(List<String> contacts) {
        try {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(this, location -> {
                        if (location != null) {
                            sendSmsDirectly(location, contacts);
                        } else {
                            Toast.makeText(this, "No location available. Turn on GPS and try again.", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Could not get any location", Toast.LENGTH_SHORT).show()
                    );
        } catch (SecurityException e) {
            Toast.makeText(this, "Location permission missing", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendSmsDirectly(Location location, List<String> contacts) {
        double latitude = location.getLatitude();
        double longitude = location.getLongitude();

        String message = "Emergency! I may be in danger. My current location is: "
                + "https://maps.google.com/?q=" + latitude + "," + longitude;

        try {
            SmsManager smsManager = SmsManager.getDefault();

            for (String number : contacts) {
                smsManager.sendTextMessage(number, null, message, null, null);
            }

            Toast.makeText(this, "SOS sent to all contacts", Toast.LENGTH_SHORT).show();

        } catch (Exception e) {
            Toast.makeText(this, "Failed to send SMS", Toast.LENGTH_SHORT).show();
            e.printStackTrace();
        }
    }
}