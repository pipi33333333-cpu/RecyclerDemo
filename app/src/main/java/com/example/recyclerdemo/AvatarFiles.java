package com.example.recyclerdemo;

import android.content.Context;
import java.io.File;
import java.io.IOException;

final class AvatarFiles {
    private AvatarFiles() {}
    static File create(Context context) throws IOException {
        File directory = new File(context.getFilesDir(), "avatars");
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("无法创建头像目录");
        return File.createTempFile("avatar-", ".jpg", directory);
    }
    // 仅删除本应用头像目录中的单个文件，默认远程头像不涉及文件删除。
    static void delete(Context context, String path) {
        if (path == null || path.isEmpty()) return;
        try {
            File file = new File(path).getCanonicalFile();
            File directory = new File(context.getFilesDir(), "avatars").getCanonicalFile();
            if (directory.equals(file.getParentFile()) && file.isFile()) file.delete();
        } catch (IOException ignored) { }
    }
}
