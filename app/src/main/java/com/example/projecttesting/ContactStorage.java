package com.example.projecttesting;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ContactStorage {

    private static final String PREF_NAME = "trusted_contacts";
    private static final String KEY_CONTACTS = "contacts";

    private SharedPreferences preferences;

    public ContactStorage(Context context) {
        preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveContact(String number) {
        Set<String> contacts = preferences.getStringSet(KEY_CONTACTS, new HashSet<>());
        Set<String> updated = new HashSet<>(contacts);
        updated.add(number);
        preferences.edit().putStringSet(KEY_CONTACTS, updated).apply();
    }

    public void removeContact(String number) {
        Set<String> contacts = preferences.getStringSet(KEY_CONTACTS, new HashSet<>());
        Set<String> updated = new HashSet<>(contacts);
        updated.remove(number);
        preferences.edit().putStringSet(KEY_CONTACTS, updated).apply();
    }

    public List<String> getAllContacts() {
        return new ArrayList<>(preferences.getStringSet(KEY_CONTACTS, new HashSet<>()));
    }
}