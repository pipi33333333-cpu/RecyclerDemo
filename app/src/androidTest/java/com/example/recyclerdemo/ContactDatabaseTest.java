package com.example.recyclerdemo;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import android.database.Cursor;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class ContactDatabaseTest {
    @Test public void dataSurvivesReopen_andUpdateDeleteUndoPersist() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "test-contacts-" + java.util.UUID.randomUUID() + ".db";
        ContactDatabase db = androidx.room.Room.databaseBuilder(context, ContactDatabase.class, name).build();
        try {
            Contact original = new Contact("id", "Alice", "123", "avatar", 1);
            db.contacts().insert(original);
            db.close();
            db = androidx.room.Room.databaseBuilder(context, ContactDatabase.class, name).build();
            assertEquals(original, read(db).get(0));
            Contact edited = new Contact("id", "Alicia", "456", "avatar", 1);
            assertEquals(1, db.contacts().update(edited));
            assertEquals(edited, read(db).get(0));
            assertEquals(1, db.contacts().delete("id"));
            assertTrue(read(db).isEmpty());
            db.contacts().insert(edited);
            assertEquals(edited, read(db).get(0));
        } finally { db.close(); context.deleteDatabase(name); }
    }

    // 持久化测试使用同步快照，确保关闭数据库前没有 LiveData 查询仍在执行。
    // 可观察列表链路由 ContactsFlowTest 在界面上验证。
    private List<Contact> read(ContactDatabase db) {
        List<Contact> contacts = new ArrayList<>();
        try (Cursor cursor = db.getOpenHelper().getReadableDatabase().query(
                "SELECT id, name, phone, avatarUrl, createdAt FROM contacts ORDER BY createdAt DESC, id ASC")) {
            while (cursor.moveToNext()) {
                contacts.add(new Contact(cursor.getString(0), cursor.getString(1),
                        cursor.getString(2), cursor.getString(3), cursor.getLong(4)));
            }
        }
        return contacts;
    }
}
