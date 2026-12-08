package com.example.recyclerdemo;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.snackbar.Snackbar;

public class MainActivity extends AppCompatActivity {
    private ContactsViewModel viewModel;
    private ContactAdapter adapter;
    private String shownUndoId;
    private boolean saving;
    private final ActivityResultLauncher<Void> takePicture = registerForActivityResult(
            new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) ((ImageView) findViewById(R.id.imageView)).setImageBitmap(bitmap);
                else Toast.makeText(this, "未拍摄照片", Toast.LENGTH_SHORT).show();
            });
    private final ActivityResultLauncher<String> requestPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) takePicture.launch(null);
                else Toast.makeText(this, "未授予相机权限", Toast.LENGTH_SHORT).show();
            });

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        ContactRepository repository = new RoomContactRepository(ContactDatabase.getInstance(this).contacts());
        viewModel = new ViewModelProvider(this, ContactsViewModel.factory(repository)).get(ContactsViewModel.class);
        RecyclerView list = findViewById(R.id.recycler_view);
        adapter = new ContactAdapter(contact -> { if (!saving) showEditor(contact); });
        list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter);
        Button add = findViewById(R.id.btn_add);
        add.setOnClickListener(v -> showEditor(null));
        EditText search = findViewById(R.id.et_search);
        search.setText(viewModel.getState().getValue().query);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                viewModel.setQuery(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override public int getSwipeDirs(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder holder) {
                return saving ? 0 : super.getSwipeDirs(rv, holder);
            }
            @Override public boolean onMove(@NonNull RecyclerView rv,
                    @NonNull RecyclerView.ViewHolder from, @NonNull RecyclerView.ViewHolder to) { return false; }
            @Override public void onSwiped(@NonNull RecyclerView.ViewHolder holder, int direction) {
                int position = holder.getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    viewModel.delete(adapter.contactAt(position));
                    // 复原滑出动画；列表内容仍以数据库为准，写入失败不会丢失该行。
                    adapter.notifyItemChanged(position);
                }
            }
        }).attachToRecyclerView(list);
        TextView empty = findViewById(R.id.tv_empty);
        viewModel.getState().observe(this, state -> {
            saving = state.saving;
            add.setEnabled(!saving);
            findViewById(R.id.loading).setVisibility(
                    state.status == ContactsUiState.Status.LOADING || saving ? View.VISIBLE : View.GONE);
            adapter.submitList(state.contacts);
            empty.setVisibility(state.status != ContactsUiState.Status.LOADING
                    && state.contacts.isEmpty() ? View.VISIBLE : View.GONE);
            empty.setText(state.query.trim().isEmpty() ? "暂无联系人，点击新增开始" : "没有匹配的联系人");
            if (state.error != null) {
                Snackbar.make(list, state.error, Snackbar.LENGTH_LONG).show();
                viewModel.clearError();
                return;
            }
            Contact removed = viewModel.getUndoContact();
            if (removed != null && !removed.id.equals(shownUndoId)) {
                shownUndoId = removed.id;
                Snackbar.make(list, "已删除 " + removed.name, Snackbar.LENGTH_LONG)
                        .setAction("撤销", v -> viewModel.undoDelete(removed.id)).show();
            } else if (removed == null) shownUndoId = null;
        });
        findViewById(R.id.imageView).setOnClickListener(v -> {
            if (checkSelfPermission(android.Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                takePicture.launch(null);
            else requestPermission.launch(android.Manifest.permission.CAMERA);
        });
    }

    private void showEditor(Contact contact) {
        View form = getLayoutInflater().inflate(R.layout.dialog_contact, null);
        EditText name = form.findViewById(R.id.et_name);
        EditText phone = form.findViewById(R.id.et_phone);
        if (contact != null) { name.setText(contact.name); phone.setText(contact.phone); }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(contact == null ? "新增联系人" : "编辑联系人")
                .setView(form).setNegativeButton("取消", null).setPositiveButton("保存", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (name.getText().toString().trim().isEmpty()) { name.setError("请输入联系人姓名"); return; }
            if (viewModel.save(contact, name.getText().toString(), phone.getText().toString())) dialog.dismiss();
        }));
        dialog.show();
    }
}









