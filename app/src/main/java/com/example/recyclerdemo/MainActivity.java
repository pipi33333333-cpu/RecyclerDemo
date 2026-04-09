package com.example.recyclerdemo;

import static android.widget.Toast.makeText;

import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {


    private  ActivityResultLauncher<Void> takepictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(),result->{
                if(result!=null){
                    ImageView imageView = findViewById(R.id.imageView);
                    imageView.setImageBitmap(result);

                }else{
                    Toast.makeText(this,"No picture taken...",Toast.LENGTH_SHORT).show();
                }
            });

    private ActivityResultLauncher<String> requestPermissionLauncher=
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted->{
                if(isGranted){
                    takepictureLauncher.launch(null);


                }else{
                    Toast.makeText(this,"Permission denied",Toast.LENGTH_SHORT).show();
                }
                });



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        List<String> myFriends = new ArrayList<>();
        myFriends.add("Alice");
        myFriends.add("Bob");
        myFriends.add("Charlie");

        for (int i = 5; i <= 100; i++) {
            myFriends.add("textFriend" + i);
        }

        RecyclerView recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        ContactAdapter adapter = new ContactAdapter(myFriends);
        adapter.setOnItemClickListener(new ContactAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(int position) {
                String clickedName = myFriends.get(position);
                makeText(MainActivity.this, "Clicked: " + clickedName, Toast.LENGTH_SHORT).show();


            }
        });
        recyclerView.setAdapter(adapter);
        EditText etadd = findViewById(R.id.et_add);
        Button btnadd = findViewById(R.id.btn_add);
        btnadd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String newName = etadd.getText().toString().trim();
                if (newName.isEmpty()) {
                    return;
                }
                myFriends.add(0, newName);
                adapter.notifyItemInserted(0);
                recyclerView.scrollToPosition(0);
                etadd.setText("");
            }
        });
        // ==========================================
        // 1. 制定保安的工作手册 (大括号最后必须有分号)
        // ==========================================
        androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback bouncer =
                new androidx.recyclerview.widget.ItemTouchHelper.SimpleCallback(0,
                        androidx.recyclerview.widget.ItemTouchHelper.LEFT | androidx.recyclerview.widget.ItemTouchHelper.RIGHT) {

                    @Override
                    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                        // 查出被滑出去的是第几个
                        int position = viewHolder.getAdapterPosition();
                        // 拿出名字
                        String KickedName = myFriends.get(position);
                        // 从剧本里删掉
                        myFriends.remove(position);
                        // 告诉管家刷新画面
                        adapter.notifyItemRemoved(position);
                        // 弹窗提示
                        Toast.makeText(MainActivity.this, "Kicked: " + KickedName, Toast.LENGTH_SHORT).show();
                    }
                }; // 👈 注意！分号必须在这里！代表保安手册制定完毕！

        // ==========================================
        // 2. 命令保安去接管大舞台 (极其关键的 attachToRecyclerView)
        // ==========================================
        // ⚠️ 注意：括号里的 recycler_view 必须是你上面 findViewById 找到的那个舞台变量名！
        // 如果你上面写的是 RecyclerView rvContacts = ...，那这里就要改成 rvContacts
        new androidx.recyclerview.widget.ItemTouchHelper(bouncer).attachToRecyclerView(recyclerView);

        SharedPreferences sp = getSharedPreferences("AppConfig",MODE_PRIVATE);
        SharedPreferences.Editor editor = sp.edit();
        editor.putBoolean("is_logged_in",true)
                .apply();
        boolean testResult = sp.getBoolean("is_logged_in",false);
        Toast.makeText(this,"The login status written to the hard drive is "+testResult,Toast.LENGTH_LONG).show();

        ImageView camera = findViewById(R.id.imageView);

        camera.setOnClickListener(new View.OnClickListener(){
            @Override
            public void onClick(View v) {
                if(checkSelfPermission(android.Manifest.permission.CAMERA)== PackageManager.PERMISSION_GRANTED){
                    takepictureLauncher.launch(null);
                }else{
                    requestPermissionLauncher.
                            launch(android.Manifest.permission.CAMERA);


                }
            }

        });








        }


    }









