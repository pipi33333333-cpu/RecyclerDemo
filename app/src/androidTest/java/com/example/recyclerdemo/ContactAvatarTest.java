package com.example.recyclerdemo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.provider.MediaStore;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.intent.Intents;
import androidx.test.runner.intent.IntentCallback;
import androidx.test.runner.intent.IntentMonitorRegistry;
import org.junit.Test;
import java.io.File;
import java.io.OutputStream;
import java.util.concurrent.atomic.AtomicReference;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.intent.Intents.intending;
import static androidx.test.espresso.intent.matcher.IntentMatchers.hasAction;
import static org.junit.Assert.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static org.hamcrest.Matchers.allOf;

public class ContactAvatarTest {
    @Test public void photoSurvivesSaveRecreate_andResetDeletesOldFile_cancelDeletesDraft() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().getUiAutomation()
                .executeShellCommand("pm grant " + context.getPackageName() + " android.permission.CAMERA").close();
        AtomicReference<String> path = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        String testName = "Avatar" + java.util.UUID.randomUUID().toString().substring(0, 8);
        IntentCallback camera = intent -> {
            if (!MediaStore.ACTION_IMAGE_CAPTURE.equals(intent.getAction())) return;
            Uri output = intent.getParcelableExtra(MediaStore.EXTRA_OUTPUT);
            try (OutputStream stream = context.getContentResolver().openOutputStream(output)) {
                Bitmap image = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888);
                image.eraseColor(android.graphics.Color.BLUE);
                image.compress(Bitmap.CompressFormat.JPEG, 90, stream);
                image.recycle();
                path.set(new File(context.getFilesDir(), "avatars/" + output.getLastPathSegment()).getAbsolutePath());
            } catch (Exception e) { failure.set(e); }
        };
        Intents.init();
        IntentMonitorRegistry.getInstance().addIntentCallback(camera);
        intending(hasAction(MediaStore.ACTION_IMAGE_CAPTURE))
                .respondWith(new Instrumentation.ActivityResult(Activity.RESULT_OK, null));
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class);
        String id = null;
        try {
            onView(withId(R.id.btn_add)).perform(click());
            onView(withId(R.id.et_name)).perform(replaceText(testName), closeSoftKeyboard());
            onView(withId(R.id.btn_avatar)).perform(click());
            onView(withText("拍照")).perform(click());
            assertNull(failure.get());
            assertNotNull(path.get());
            assertTrue(new File(path.get()).length() > 0);
            scenario.recreate();
            onView(withText("保存")).inRoot(focusedDialog()).perform(click());
            // Espresso 等待主线程；Room 写入通过数据库轮询等待条件，不依赖相机或网络。
            Contact photo = awaitPhoto(context, path.get());
            id = photo.id;
            scenario.close();
            scenario = ActivityScenario.launch(MainActivity.class);
            onView(withId(R.id.et_search)).perform(replaceText(testName), closeSoftKeyboard());
            onView(withId(R.id.tv_name)).perform(click());
            onView(withId(R.id.btn_avatar)).perform(click());
            onView(withText("恢复默认头像")).perform(click());
            clickEditorButton(scenario, android.content.DialogInterface.BUTTON_POSITIVE);
            awaitReset(context, id);
            awaitFileDeleted(path.get());
            awaitEditorClosed(scenario);
            scenario.onActivity(activity -> {
                activity.findViewById(R.id.btn_add).performClick();
                activity.getSupportFragmentManager().executePendingTransactions();
            });
            onView(withId(R.id.btn_avatar)).perform(click());
            onView(withText("拍照")).perform(click());
            assertTrue(new File(path.get()).exists());
            clickEditorButton(scenario, android.content.DialogInterface.BUTTON_NEGATIVE);
            awaitFileDeleted(path.get());
        } finally {
            scenario.close();
            IntentMonitorRegistry.getInstance().removeIntentCallback(camera);
            Intents.release();
            if (id != null) ContactDatabase.getInstance(context).contacts().delete(id);
            AvatarFiles.delete(context, path.get());
        }
    }

    private Contact awaitPhoto(Context context, String path) throws Exception {
        for (int i = 0; i < 100; i++) {
            try (android.database.Cursor cursor = ContactDatabase.getInstance(context).getOpenHelper()
                    .getReadableDatabase().query("SELECT id, name, phone, avatarUrl, createdAt FROM contacts WHERE avatarUrl = ?", new Object[]{path})) {
                if (cursor.moveToFirst()) return new Contact(cursor.getString(0), cursor.getString(1),
                        cursor.getString(2), cursor.getString(3), cursor.getLong(4));
            }
            Thread.sleep(50);
        }
        throw new AssertionError("照片路径未保存到 Room");
    }
    private org.hamcrest.Matcher<androidx.test.espresso.Root> focusedDialog() {
        return allOf(isDialog(), new org.hamcrest.TypeSafeMatcher<androidx.test.espresso.Root>() {
            @Override public void describeTo(org.hamcrest.Description description) { description.appendText("focused dialog"); }
            @Override protected boolean matchesSafely(androidx.test.espresso.Root root) {
                return root.getDecorView().hasWindowFocus();
            }
        });
    }
    private void clickEditorButton(ActivityScenario<MainActivity> scenario, int button) {
        scenario.onActivity(activity -> {
            ContactEditorDialog editor = (ContactEditorDialog) activity.getSupportFragmentManager()
                    .findFragmentByTag("contact_editor");
            assertNotNull(editor);
            ((androidx.appcompat.app.AlertDialog) editor.requireDialog()).getButton(button).performClick();
        });
    }
    private void awaitEditorClosed(ActivityScenario<MainActivity> scenario) throws Exception {
        java.util.concurrent.atomic.AtomicBoolean closed = new java.util.concurrent.atomic.AtomicBoolean();
        for (int i = 0; i < 100; i++) {
            scenario.onActivity(activity -> closed.set(activity.getSupportFragmentManager()
                    .findFragmentByTag("contact_editor") == null));
            if (closed.get()) return;
            Thread.sleep(50);
        }
        throw new AssertionError("保存后编辑弹窗未关闭");
    }
    private void awaitFileDeleted(String path) throws Exception {
        for (int i = 0; i < 100 && new File(path).exists(); i++) Thread.sleep(50);
        assertFalse("替换头像后旧照片应清理", new File(path).exists());
    }
    private void awaitReset(Context context, String id) throws Exception {
        String actual = "missing";
        for (int i = 0; i < 100; i++) {
            Contact c = ContactDatabase.getInstance(context).contacts().findById(id);
            actual = c == null ? "missing" : c.avatarUrl;
            if (actual.isEmpty()) return;
            Thread.sleep(50);
        }
        throw new AssertionError("恢复默认头像未落库: " + actual);
    }
}
