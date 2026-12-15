package com.example.recyclerdemo;

import android.Manifest;
import android.app.Dialog;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.FileProvider;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import java.io.File;
import java.util.UUID;

/** DialogFragment + saved state 保留外部相机返回和旋转后的编辑草稿。 */
public class ContactEditorDialog extends DialogFragment {
    private Contact original;
    private String seed, avatar = "", pending = "";
    private EditText name, phone;
    private ImageView preview;
    private ContactsViewModel model;
    private boolean submitted;
    private boolean committed;
    private final ActivityResultLauncher<Uri> camera = registerForActivityResult(
            new ActivityResultContracts.TakePicture(), success -> {
                if (success && !pending.isEmpty() && new File(pending).length() > 0) {
                    discardDraftPhoto();
                    avatar = pending;
                } else {
                    AvatarFiles.delete(requireContext(), pending);
                    Toast.makeText(requireContext(), "未拍摄照片", Toast.LENGTH_SHORT).show();
                }
                pending = "";
                renderAvatar();
            });
    private final ActivityResultLauncher<String> permission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) launchCamera();
                else Toast.makeText(requireContext(), "未授予相机权限，仍可使用默认头像", Toast.LENGTH_SHORT).show();
            });

    static ContactEditorDialog create(Contact contact) {
        ContactEditorDialog dialog = new ContactEditorDialog();
        Bundle args = new Bundle();
        args.putString("seed", contact == null ? UUID.randomUUID().toString() : contact.id);
        if (contact != null) {
            args.putString("id", contact.id);
            args.putString("name", contact.name);
            args.putString("phone", contact.phone);
            args.putString("avatar", contact.avatarUrl);
            args.putLong("created", contact.createdAt);
        }
        dialog.setArguments(args);
        return dialog;
    }

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        Bundle args = requireArguments();
        seed = args.getString("seed");
        if (args.containsKey("id")) original = new Contact(args.getString("id"),
                args.getString("name"), args.getString("phone"), args.getString("avatar"), args.getLong("created"));
        avatar = saved == null ? args.getString("avatar", "") : saved.getString("draftAvatar", "");
        pending = saved == null ? "" : saved.getString("pending", "");
        submitted = saved != null && saved.getBoolean("submitted");
        model = new ViewModelProvider(requireActivity()).get(ContactsViewModel.class);
    }

    @NonNull @Override public Dialog onCreateDialog(Bundle saved) {
        View form = getLayoutInflater().inflate(R.layout.dialog_contact, null);
        name = form.findViewById(R.id.et_name);
        phone = form.findViewById(R.id.et_phone);
        preview = form.findViewById(R.id.editor_avatar);
        name.setText(saved == null ? requireArguments().getString("name", "") : saved.getString("draftName", ""));
        phone.setText(saved == null ? requireArguments().getString("phone", "") : saved.getString("draftPhone", ""));
        preview.setOnClickListener(v -> chooseAvatar());
        form.findViewById(R.id.btn_avatar).setOnClickListener(v -> chooseAvatar());
        renderAvatar();
        return new AlertDialog.Builder(requireContext()).setTitle(original == null ? "新增联系人" : "编辑联系人")
                .setView(form).setNegativeButton("取消", (d, w) -> cleanup())
                .setPositiveButton("保存", null).create();
    }

    @Override public void onStart() {
        super.onStart();
        AlertDialog dialog = (AlertDialog) requireDialog();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (name.getText().toString().trim().isEmpty()) { name.setError("请输入联系人姓名"); return; }
            if (submitted) return;
            // 先置位，确保同步错误或测试 Fake 回调也能正确处理。
            submitted = true;
            if (!model.save(original, name.getText().toString(), phone.getText().toString(), avatar, seed)) submitted = false;
        });
        model.getState().removeObservers(this);
        model.getState().observe(this, state -> {
            if (!isAdded() || getDialog() == null) return;
            boolean busy = submitted && state.saving;
            setCancelable(!busy);
            name.setEnabled(!busy);
            phone.setEnabled(!busy);
            preview.setEnabled(!busy);
            View avatarButton = dialog.findViewById(R.id.btn_avatar);
            if (avatarButton != null) avatarButton.setEnabled(!busy);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!busy);
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!busy);
            if (submitted && !state.saving) {
                submitted = false;
                if (state.error == null) {
                    committed = true;
                    dismiss();
                }
            }
        });
    }

    private void chooseAvatar() {
        new AlertDialog.Builder(requireContext()).setTitle("联系人头像")
                .setItems(new String[]{"拍照", "恢复默认头像"}, (d, which) -> {
                    if (which == 1) { discardDraftPhoto(); avatar = ""; renderAvatar(); }
                    else if (requireContext().checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                        launchCamera();
                    else permission.launch(Manifest.permission.CAMERA);
                }).show();
    }

    private void launchCamera() {
        try {
            File file = AvatarFiles.create(requireContext());
            pending = file.getAbsolutePath();
            camera.launch(FileProvider.getUriForFile(requireContext(), requireContext().getPackageName() + ".avatars", file));
        } catch (Exception e) {
            AvatarFiles.delete(requireContext(), pending);
            pending = "";
            Toast.makeText(requireContext(), "无法启动相机，请使用默认头像", Toast.LENGTH_SHORT).show();
        }
    }

    private void renderAvatar() {
        if (preview == null) return;
        Glide.with(this).load(avatar.isEmpty()
                        ? "https://api.dicebear.com/7.x/adventurer/png?seed=" + Uri.encode(seed) : avatar)
                .placeholder(R.mipmap.ic_launcher_round).error(R.mipmap.ic_launcher_round).circleCrop().into(preview);
    }
    private void discardDraftPhoto() {
        if (original == null || !avatar.equals(original.avatarUrl)) AvatarFiles.delete(requireContext(), avatar);
    }
    private void cleanup() { discardDraftPhoto(); AvatarFiles.delete(requireContext(), pending); }
    @Override public void onCancel(@NonNull DialogInterface dialog) { cleanup(); super.onCancel(dialog); }
    @Override public void onDismiss(@NonNull DialogInterface dialog) {
        if (!committed && !submitted && getActivity() != null && !getActivity().isChangingConfigurations()) cleanup();
        super.onDismiss(dialog);
    }
    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("draftName", name.getText().toString());
        out.putString("draftPhone", phone.getText().toString());
        out.putString("draftAvatar", avatar);
        out.putString("pending", pending);
        out.putBoolean("submitted", submitted);
    }
}
