package com.example.recyclerdemo;

import androidx.lifecycle.LiveData;
import java.util.List;

public interface ContactRepository {
    interface Completion { void complete(String error); }
    LiveData<List<Contact>> observeAll();
    void insert(Contact contact, Completion completion);
    void update(Contact contact, Completion completion);
    void delete(Contact contact, Completion completion);
}
