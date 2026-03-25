package com.nurmuhammad.app6465;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.HashMap;


public class MainActivity extends AppCompatActivity {

    DatabaseHelper dbHelper;
    LinearLayout macrosContainer;
    EditText etMacroName, etCycles, etBreakTime;
    Button btnAddMacro;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        dbHelper = new DatabaseHelper(this);
        macrosContainer = findViewById(R.id.macrosContainer);
        etMacroName = findViewById(R.id.etMacroName);
        etCycles = findViewById(R.id.etCycles);
        etBreakTime = findViewById(R.id.etBreakTime);
        btnAddMacro = findViewById(R.id.btnAddMacro);

        loadMacros();

        btnAddMacro.setOnClickListener(v -> {
            String name = etMacroName.getText().toString().trim();
            String cyclesStr = etCycles.getText().toString().trim();
            String breakStr = etBreakTime.getText().toString().trim();

            if (!name.isEmpty() && !cyclesStr.isEmpty() && !breakStr.isEmpty()) {
                int cycles = Integer.parseInt(cyclesStr);
                int breakTime = Integer.parseInt(breakStr);
                
                long id = dbHelper.addMacro(name, cycles, breakTime);
                addMacroToUI((int) id, name, cycles, breakTime);
                
                etMacroName.setText("");
                etCycles.setText("");
                etBreakTime.setText("");
            } else {
                Toast.makeText(MainActivity.this, "Barcha maydonlarni to'ldiring!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMacros() {
        macrosContainer.removeAllViews();
        ArrayList<HashMap<String, String>> macros = dbHelper.getAllMacros();
        for (HashMap<String, String> macro : macros) {
            int id = Integer.parseInt(macro.get("id"));
            String name = macro.get("name");
            int cycles = Integer.parseInt(macro.get("cycles"));
            int breakTime = Integer.parseInt(macro.get("break_time"));
            addMacroToUI(id, name, cycles, breakTime);
        }
    }

    private void addMacroToUI(int id, String name, int cycles, int breakTime) {
        // Asosiy qator (Konteyner)
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, 20, 0, 20);
        row.setGravity(Gravity.CENTER_VERTICAL);
        
        // Matn (Ustiga bossa ichiga kiradi)
        TextView tvName = new TextView(this);
        tvName.setText(name + "\n(" + cycles + " sikl, " + breakTime + " min dam)");
        tvName.setTextSize(18f);
        tvName.setTextColor(Color.BLACK);
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        
        // DIQQAT: Bu yerda MicroActivity'ga o'tish kodi yozilgan!
        tvName.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MicroActivity.class);
            intent.putExtra("MACRO_ID", id);
            intent.putExtra("MACRO_NAME", name);
            intent.putExtra("CYCLES", cycles);
            intent.putExtra("BREAK_TIME", breakTime);
            startActivity(intent);
        });

        // Edit tugmasi
        Button btnEdit = new Button(this);
        btnEdit.setText("✎");
        btnEdit.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnEdit.setOnClickListener(v -> showEditDialog(id, name, cycles, breakTime));

        // Delete tugmasi
        Button btnDelete = new Button(this);
        btnDelete.setText("✖");
        btnDelete.setTextColor(Color.RED);
        btnDelete.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle("O'chirish")
                    .setMessage("'" + name + "' va uning ichidagi hamma micro-vazifalar o'chib ketadi. Rozimisiz?")
                    .setPositiveButton("Ha", (dialog, which) -> {
                        dbHelper.deleteMacro(id);
                        macrosContainer.removeView(row);
                    })
                    .setNegativeButton("Yo'q", null)
                    .show();
        });

        row.addView(tvName);
        row.addView(btnEdit);
        row.addView(btnDelete);

        // Chiziq
        View line = new View(this);
        line.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 2));
        line.setBackgroundColor(Color.LTGRAY);

        macrosContainer.addView(row);
        macrosContainer.addView(line);
    }

    private void showEditDialog(int id, String oldName, int oldCycles, int oldBreakTime) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Tahrirlash");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 20);

        EditText inputName = new EditText(this);
        inputName.setText(oldName);
        layout.addView(inputName);

        EditText inputCycles = new EditText(this);
        inputCycles.setText(String.valueOf(oldCycles));
        layout.addView(inputCycles);

        EditText inputBreak = new EditText(this);
        inputBreak.setText(String.valueOf(oldBreakTime));
        layout.addView(inputBreak);

        builder.setView(layout);

        builder.setPositiveButton("Saqlash", (dialog, which) -> {
            String newName = inputName.getText().toString();
            int newCycles = Integer.parseInt(inputCycles.getText().toString());
            int newBreak = Integer.parseInt(inputBreak.getText().toString());
            
            dbHelper.updateMacro(id, newName, newCycles, newBreak);
            loadMacros(); // Ekranni yangilash
        });
        builder.setNegativeButton("Bekor qilish", null);
        builder.show();
    }
}
