package com.example.recyclerdemo;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import static org.junit.Assert.*;

public class ContactsViewModelTest {
    @Rule public InstantTaskExecutorRule rule = new InstantTaskExecutorRule();
    private final FakeRepository repository = new FakeRepository();
    private ContactsViewModel vm;
    private final Observer<ContactsUiState> observer = ignored -> {};
    private final Contact alice = new Contact("a", "Alice", "138001", "avatar-a", 1);
    private final Contact bob = new Contact("b", "Bob", "139002", "avatar-b", 2);

    @Before public void setUp() {
        vm = new ContactsViewModel(repository);
        vm.getState().observeForever(observer);
        repository.emit(alice, bob);
    }
    @After public void tearDown() { vm.getState().removeObserver(observer); }
    private ContactsUiState state() { return vm.getState().getValue(); }

    @Test public void search_matchesNameIgnoringCaseAndPhone_andClearsBackToAll() {
        vm.setQuery(" ALI ");
        assertEquals(Arrays.asList(alice), state().contacts);
        vm.setQuery("9002");
        assertEquals(Arrays.asList(bob), state().contacts);
        vm.setQuery("missing");
        assertTrue(state().contacts.isEmpty());
        vm.setQuery("");
        assertEquals(2, state().contacts.size());
    }

    @Test public void save_trimsInput_andUpdatePreservesIdentityAndAvatar() {
        assertTrue(vm.save(null, " Carol ", " 123 "));
        Contact added = repository.rows.get(2);
        assertEquals("Carol", added.name);
        assertEquals("123", added.phone);
        assertFalse(added.id.isEmpty());
        assertTrue(vm.save(alice, "Alicia", "999"));
        Contact edited = repository.rows.get(0);
        assertEquals(alice.id, edited.id);
        assertEquals(alice.avatarUrl, edited.avatarUrl);
        assertEquals(alice.createdAt, edited.createdAt);
        assertEquals("Alicia", edited.name);
    }

    @Test public void blankName_doesNotWrite() {
        assertFalse(vm.save(null, "  ", "123"));
        assertEquals(2, repository.rows.size());
        assertEquals(ContactsUiState.Status.ERROR, state().status);
    }

    @Test public void avatarCanBeSavedResetAndRestoredByUndo() {
        vm.save(null, "Photo", "123", "/private/avatars/photo.jpg", "photo-id");
        Contact photo = repository.rows.get(2);
        assertEquals("photo-id", photo.id);
        assertEquals("/private/avatars/photo.jpg", photo.avatarUrl);
        vm.delete(photo);
        vm.undoDelete(photo.id);
        assertTrue(repository.rows.contains(photo));
        vm.save(photo, photo.name, photo.phone, "");
        Contact reset = repository.rows.stream().filter(c -> c.id.equals(photo.id)).findFirst().get();
        assertEquals("", reset.avatarUrl);
        assertEquals(photo.id, reset.id);
    }

    @Test public void deleteFromSearch_undoRestoresSameIdAndOriginalData() {
        vm.setQuery("bob");
        vm.delete(state().contacts.get(0));
        assertEquals(Arrays.asList(alice), repository.rows);
        assertTrue(state().contacts.isEmpty());
        assertEquals(bob, vm.getUndoContact());
        vm.setQuery("alice");
        vm.undoDelete(bob.id);
        assertTrue(repository.rows.contains(bob));
        assertEquals(Arrays.asList(alice), state().contacts);
        vm.setQuery("bob");
        assertEquals(Arrays.asList(bob), state().contacts);
        vm.undoDelete(bob.id);
        assertEquals(2, repository.rows.size());
    }

    @Test public void latestDeletionOnly_oldSnackbarCannotRestoreWrongContact() {
        vm.delete(alice);
        vm.delete(bob);
        vm.undoDelete(alice.id);
        assertTrue(repository.rows.isEmpty());
        vm.undoDelete(bob.id);
        assertEquals(Arrays.asList(bob), repository.rows);
    }

    @Test public void failedDelete_keepsDataAndDoesNotOfferUndo() {
        repository.failNext = true;
        vm.delete(alice);
        assertEquals(2, repository.rows.size());
        assertNull(vm.getUndoContact());
        assertEquals(ContactsUiState.Status.ERROR, state().status);
        assertFalse(state().saving);
    }

    @Test public void duplicateSaveWhilePending_isRejectedAndFailureAllowsRetry() {
        repository.defer = true;
        assertTrue(vm.save(null, "Carol", "1"));
        assertFalse(vm.save(null, "Carol", "1"));
        assertTrue(state().saving);
        repository.pending.complete("保存失败");
        assertFalse(state().saving);
        repository.defer = false;
        assertTrue(vm.save(null, "Carol", "1"));
    }

    @Test public void uiStateIsSnapshot_querySurvivesDatabaseEmissions() {
        vm.setQuery("alice");
        ContactsUiState old = state();
        repository.emit(bob);
        assertEquals("alice", state().query);
        assertTrue(state().contacts.isEmpty());
        assertEquals(Arrays.asList(alice), old.contacts);
    }

    private static class FakeRepository implements ContactRepository {
        final MutableLiveData<List<Contact>> data = new MutableLiveData<>();
        final List<Contact> rows = new ArrayList<>();
        boolean failNext, defer;
        Completion pending;
        void emit(Contact... contacts) {
            rows.clear(); rows.addAll(Arrays.asList(contacts)); publish();
        }
        void publish() { data.setValue(new ArrayList<>(rows)); }
        @Override public MutableLiveData<List<Contact>> observeAll() { return data; }
        boolean blocked(Completion callback) {
            if (defer) { pending = callback; return true; }
            if (failNext) { failNext = false; callback.complete("保存失败"); return true; }
            return false;
        }
        @Override public void insert(Contact c, Completion callback) {
            if (blocked(callback)) return;
            rows.add(c); publish(); callback.complete(null);
        }
        @Override public void update(Contact c, Completion callback) {
            if (blocked(callback)) return;
            for (int i = 0; i < rows.size(); i++) if (rows.get(i).id.equals(c.id)) rows.set(i, c);
            publish(); callback.complete(null);
        }
        @Override public void delete(Contact c, Completion callback) {
            if (blocked(callback)) return;
            rows.removeIf(row -> row.id.equals(c.id)); publish(); callback.complete(null);
        }
    }
}
