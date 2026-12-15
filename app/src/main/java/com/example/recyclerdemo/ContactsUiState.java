package com.example.recyclerdemo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ContactsUiState {
    public enum Status { LOADING, CONTENT, ERROR }
    public final Status status;
    public final List<Contact> contacts;
    public final String query;
    public final boolean saving;
    public final String error;

    ContactsUiState(Status status, List<Contact> contacts, String query,
                    boolean saving, String error) {
        this.status = status;
        this.contacts = Collections.unmodifiableList(new ArrayList<>(contacts));
        this.query = query;
        this.saving = saving;
        this.error = error;
    }
}
