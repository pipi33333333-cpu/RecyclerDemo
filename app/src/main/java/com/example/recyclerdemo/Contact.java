package com.example.recyclerdemo;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import java.util.Objects;

@Entity(tableName = "contacts")
public class Contact {
    @PrimaryKey @NonNull public final String id;
    @NonNull public final String name;
    @NonNull public final String phone;
    @NonNull public final String avatarUrl;
    public final long createdAt;

    public Contact(@NonNull String id, @NonNull String name, @NonNull String phone,
                   @NonNull String avatarUrl, long createdAt) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.avatarUrl = avatarUrl;
        this.createdAt = createdAt;
    }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Contact)) return false;
        Contact c = (Contact) other;
        return createdAt == c.createdAt && id.equals(c.id) && name.equals(c.name)
                && phone.equals(c.phone) && avatarUrl.equals(c.avatarUrl);
    }

    @Override public int hashCode() {
        return Objects.hash(id, name, phone, avatarUrl, createdAt);
    }
}
