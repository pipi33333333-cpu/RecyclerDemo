package com.example.recyclerdemo;

import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.LiveData;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RoomContactRepository implements ContactRepository {
    private final android.content.Context context;
    // 串行执行删除和撤销，避免恢复早于删除落库。
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor();
    private final ContactDao dao;
    private final Handler main = new Handler(Looper.getMainLooper());

    public RoomContactRepository(android.content.Context context, ContactDao dao) {
        this.context = context.getApplicationContext();
        this.dao = dao;
    }
    @Override public LiveData<List<Contact>> observeAll() { return dao.observeAll(); }
    @Override public void insert(Contact c, Completion callback) {
        write(() -> dao.insert(c), callback);
    }
    @Override public void update(Contact c, Completion callback) {
        write(() -> {
            Contact previous = dao.findById(c.id);
            if (dao.update(c) != 1) throw new IllegalStateException("联系人已不存在");
            if (previous != null && !previous.avatarUrl.equals(c.avatarUrl))
                AvatarFiles.delete(context, previous.avatarUrl);
        }, callback);
    }
    @Override public void delete(Contact c, Completion callback) {
        write(() -> {
            if (dao.delete(c.id) != 1) throw new IllegalStateException("联系人已不存在");
        }, callback);
    }
    private void write(Runnable action, Completion callback) {
        WRITER.execute(() -> {
            String error = null;
            try { action.run(); }
            catch (Exception e) { error = "保存失败，请重试"; }
            String result = error;
            main.post(() -> callback.complete(result));
        });
    }
}
