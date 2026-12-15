package com.example.recyclerdemo;

import org.junit.Test;
import static org.junit.Assert.*;

public class ContactDiffTest {
    @Test public void editedContactHasSameIdentityButDifferentContent() {
        Contact old = new Contact("id", "Alice", "123", "", 1);
        Contact edited = new Contact("id", "Alice", "999", "", 1);
        assertTrue(ContactAdapter.DIFF.areItemsTheSame(old, edited));
        assertFalse(ContactAdapter.DIFF.areContentsTheSame(old, edited));
        assertTrue(ContactAdapter.DIFF.areContentsTheSame(old,
                new Contact("id", "Alice", "123", "", 1)));
    }
    @Test public void sameNameDoesNotMeanSameContact() {
        assertFalse(ContactAdapter.DIFF.areItemsTheSame(
                new Contact("1", "Alice", "", "", 1),
                new Contact("2", "Alice", "", "", 1)));
    }
}
