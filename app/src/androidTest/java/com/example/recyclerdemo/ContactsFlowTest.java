package com.example.recyclerdemo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static org.junit.Assert.*;
import static org.hamcrest.Matchers.allOf;

@RunWith(AndroidJUnit4.class)
public class ContactsFlowTest {
    @Test public void addEditSearchDeleteUndo_rotateAndReopen() throws Exception {
        ContactDao dao = ContactDatabase.getInstance(ApplicationProvider.getApplicationContext()).contacts();
        String name = "Flow" + UUID.randomUUID().toString().substring(0, 8);
        String edited = name + "Edit";
        AtomicReference<String> id = new AtomicReference<>();
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class);
        try {
            onView(withId(R.id.btn_add)).perform(click());
            onView(withId(R.id.et_name)).perform(replaceText(name));
            onView(withId(R.id.et_phone)).perform(replaceText("13812345678"), closeSoftKeyboard());
            onView(withText("保存")).perform(click());
            List<Contact> inserted = await(dao, rows -> rows.stream().anyMatch(c -> c.name.equals(name)));
            id.set(inserted.stream().filter(c -> c.name.equals(name)).findFirst().get().id);
            onView(withId(R.id.et_search)).perform(replaceText(name), closeSoftKeyboard());
            onView(allOf(withId(R.id.tv_name), withText(name))).perform(click());
            onView(withId(R.id.et_name)).perform(replaceText(edited), closeSoftKeyboard());
            onView(withText("保存")).perform(click());
            await(dao, rows -> rows.stream().anyMatch(c -> c.id.equals(id.get()) && c.name.equals(edited)));
            onView(withId(R.id.et_search)).perform(replaceText(edited), closeSoftKeyboard());
            onView(allOf(withId(R.id.tv_name), withText(edited))).perform(swipeLeft());
            await(dao, rows -> rows.stream().noneMatch(c -> c.id.equals(id.get())));
            onView(withText("撤销")).perform(click());
            await(dao, rows -> rows.stream().anyMatch(c -> c.id.equals(id.get())));
            scenario.recreate();
            onView(withId(R.id.et_search)).check(matches(withText(edited)));
            onView(allOf(withId(R.id.tv_name), withText(edited))).check(matches(isDisplayed()));
            scenario.close();
            scenario = ActivityScenario.launch(MainActivity.class);
            onView(withId(R.id.et_search)).perform(replaceText("13812345678"), closeSoftKeyboard());
            onView(allOf(withId(R.id.tv_name), withText(edited))).check(matches(isDisplayed()));
        } finally {
            scenario.close();
            if (id.get() != null) dao.delete(id.get());
        }
    }

    private List<Contact> await(ContactDao dao, Predicate<List<Contact>> condition) throws Exception {
        LiveData<List<Contact>> data = dao.observeAll();
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<List<Contact>> result = new AtomicReference<>();
        Observer<List<Contact>> observer = rows -> {
            if (condition.test(rows)) { result.set(rows); latch.countDown(); }
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> data.observeForever(observer));
        try {
            assertTrue("联系人操作未在预期时间落库", latch.await(10, TimeUnit.SECONDS));
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            return result.get();
        } finally {
            InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> data.removeObserver(observer));
        }
    }
}
