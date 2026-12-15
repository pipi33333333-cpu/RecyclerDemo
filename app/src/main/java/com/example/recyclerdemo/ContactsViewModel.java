package com.example.recyclerdemo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;
import androidx.annotation.NonNull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ContactsViewModel extends ViewModel {
    private final ContactRepository repository;
    private final MediatorLiveData<ContactsUiState> state = new MediatorLiveData<>();
    private List<Contact> all = Collections.emptyList();
    private String query = "";
    private String error;
    private boolean loaded;
    private boolean saving;
    // 删除成功后才提供撤销；一次只保留最近一次删除。
    private Contact undoContact;

    public ContactsViewModel(ContactRepository repository) {
        this.repository = repository;
        render();
        state.addSource(repository.observeAll(), contacts -> {
            all = contacts == null ? Collections.emptyList() : new ArrayList<>(contacts);
            loaded = true;
            render();
        });
    }

    public LiveData<ContactsUiState> getState() { return state; }
    public void setQuery(String value) { query = value == null ? "" : value; render(); }
    public void clearError() { error = null; render(); }
    public Contact getUndoContact() { return undoContact; }

    public boolean save(Contact original, String name, String phone) {
        return save(original, name, phone, original == null ? "" : original.avatarUrl);
    }

    public boolean save(Contact original, String name, String phone, String avatarUrl) {
        return save(original, name, phone, avatarUrl, UUID.randomUUID().toString());
    }

    public boolean save(Contact original, String name, String phone, String avatarUrl, String newId) {
        if (saving) return false;
        name = name.trim();
        phone = phone.trim();
        if (name.isEmpty()) { error = "请输入联系人姓名"; render(); return false; }
        Contact contact = new Contact(original == null ? newId : original.id,
                name, phone, avatarUrl,
                original == null ? System.currentTimeMillis() : original.createdAt);
        saving = true;
        error = null;
        render();
        if (original == null) repository.insert(contact, this::finish);
        else repository.update(contact, this::finish);
        return true;
    }

    public void delete(Contact contact) {
        if (saving) { render(); return; }
        saving = true;
        error = null;
        undoContact = null;
        render();
        repository.delete(contact, failure -> {
            if (failure == null) undoContact = contact;
            finish(failure);
        });
    }

    public void undoDelete(String id) {
        if (saving || undoContact == null || !undoContact.id.equals(id)) return;
        Contact contact = undoContact;
        undoContact = null;
        saving = true;
        render();
        repository.insert(contact, failure -> {
            if (failure != null) undoContact = contact;
            finish(failure);
        });
    }

    private void finish(String failure) { saving = false; error = failure; render(); }

    private void render() {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<Contact> visible = new ArrayList<>();
        for (Contact contact : all) {
            if (contact.name.toLowerCase(Locale.ROOT).contains(needle)
                    || contact.phone.contains(needle)) visible.add(contact);
        }
        state.setValue(new ContactsUiState(error != null ? ContactsUiState.Status.ERROR
                : loaded ? ContactsUiState.Status.CONTENT : ContactsUiState.Status.LOADING,
                visible, query, saving, error));
    }

    public static ViewModelProvider.Factory factory(ContactRepository repository) {
        return new ViewModelProvider.Factory() {
            @NonNull @Override public <T extends ViewModel> T create(@NonNull Class<T> type) {
                if (!type.isAssignableFrom(ContactsViewModel.class))
                    throw new IllegalArgumentException("Unknown ViewModel");
                return type.cast(new ContactsViewModel(repository));
            }
        };
    }
}
