package com.example.bookie;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    private ListView lvLichSu;
    private Button btnQuayLaiHistory;
    private DatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        lvLichSu = findViewById(R.id.lvLichSu);
        btnQuayLaiHistory = findViewById(R.id.btnQuayLaiHistory);
        dbHelper = new DatabaseHelper(this);

        ArrayList<String> dsLichSu = dbHelper.layTatCaLichSu();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, dsLichSu);
        lvLichSu.setAdapter(adapter);

        btnQuayLaiHistory.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
// ví dụ anh thêm một dòng chú thích ở đây để xem cách nó chạy nhé ^^