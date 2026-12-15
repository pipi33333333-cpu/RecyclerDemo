package com.example.recyclerdemo;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface ContactDao {
    @Query("SELECT * FROM contacts ORDER BY createdAt DESC, id ASC")
    LiveData<List<Contact>> observeAll();

    @Insert void insert(Contact contact);
    @Query("SELECT * FROM contacts WHERE id = :id") Contact findById(String id);
    @Update int update(Contact contact);
    @Query("DELETE FROM contacts WHERE id = :id") int delete(String id);
}
