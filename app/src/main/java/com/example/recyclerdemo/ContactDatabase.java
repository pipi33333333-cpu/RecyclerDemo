package com.example.recyclerdemo;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {Contact.class}, version = 1, exportSchema = false)
public abstract class ContactDatabase extends RoomDatabase {
    private static volatile ContactDatabase instance;
    public abstract ContactDao contacts();

    public static ContactDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (ContactDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            ContactDatabase.class, "contacts.db").build();
                }
            }
        }
        return instance;
    }
}
