package com.example.projecttesting;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class ManageContactsActivity extends AppCompatActivity {

    private RecyclerView rvTrustedContacts, rvPhoneContacts;
    private EditText etSearchContacts;

    private ContactStorage contactStorage;

    private final List<PhoneContact> allPhoneContacts = new ArrayList<>();
    private final List<PhoneContact> filteredPhoneContacts = new ArrayList<>();
    private final List<PhoneContact> trustedContacts = new ArrayList<>();

    private PhoneContactAdapter phoneAdapter;
    private PhoneContactAdapter trustedAdapter;

    private final ActivityResultLauncher<String> contactsPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    loadContacts();
                } else {
                    Toast.makeText(this, "Contacts permission denied", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_contacts);

        rvTrustedContacts = findViewById(R.id.rvTrustedContacts);
        rvPhoneContacts = findViewById(R.id.rvPhoneContacts);
        etSearchContacts = findViewById(R.id.etSearchContacts);

        contactStorage = new ContactStorage(this);

        rvTrustedContacts.setLayoutManager(new LinearLayoutManager(this));
        rvPhoneContacts.setLayoutManager(new LinearLayoutManager(this));

        phoneAdapter = new PhoneContactAdapter(filteredPhoneContacts, false, contact -> {
            contactStorage.saveContact(contact.getNumber());
            refreshTrustedContacts();
        });

        trustedAdapter = new PhoneContactAdapter(trustedContacts, true, contact -> {
            contactStorage.removeContact(contact.getNumber());
            refreshTrustedContacts();
        });

        rvPhoneContacts.setAdapter(phoneAdapter);
        rvTrustedContacts.setAdapter(trustedAdapter);

        etSearchContacts.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterContacts(s.toString());
            }

            @Override public void afterTextChanged(Editable s) {}
        });

        checkContactsPermission();
    }

    private void checkContactsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED) {
            loadContacts();
        } else {
            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS);
        }
    }

    private void loadContacts() {
        allPhoneContacts.clear();

        HashSet<String> seenNumbers = new HashSet<>();

        Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                null,
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                String name = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                        )
                );

                String number = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                ContactsContract.CommonDataKinds.Phone.NUMBER
                        )
                );

                if (number == null || number.trim().isEmpty()) continue;

                String cleanNumber = normalizeNumber(number);

                if (cleanNumber.length() < 10) continue;

                if (!seenNumbers.contains(cleanNumber)) {
                    seenNumbers.add(cleanNumber);
                    allPhoneContacts.add(new PhoneContact(name, cleanNumber));
                }
            }

            cursor.close();
        }

        filterContacts(etSearchContacts.getText().toString());
        refreshTrustedContacts();
    }

    private void filterContacts(String query) {
        filteredPhoneContacts.clear();

        String search = query.toLowerCase().trim();

        for (PhoneContact contact : allPhoneContacts) {
            String name = contact.getName().toLowerCase();
            String number = contact.getNumber();

            if (name.contains(search) || number.contains(search)) {
                filteredPhoneContacts.add(contact);
            }
        }

        phoneAdapter.notifyDataSetChanged();
    }

    private void refreshTrustedContacts() {
        trustedContacts.clear();

        List<String> savedNumbers = contactStorage.getAllContacts();

        for (String savedNumber : savedNumbers) {
            String name = findNameByNumber(savedNumber);
            trustedContacts.add(new PhoneContact(name, savedNumber));
        }

        trustedAdapter.notifyDataSetChanged();

        phoneAdapter.setTrustedNumbers(new java.util.HashSet<>(savedNumbers));
    }

    private String findNameByNumber(String number) {
        for (PhoneContact contact : allPhoneContacts) {
            if (contact.getNumber().equals(number)) {
                return contact.getName();
            }
        }

        return "Trusted Contact";
    }

    private String normalizeNumber(String number) {
        return number
                .replace(" ", "")
                .replace("-", "")
                .replace("(", "")
                .replace(")", "");
    }
}