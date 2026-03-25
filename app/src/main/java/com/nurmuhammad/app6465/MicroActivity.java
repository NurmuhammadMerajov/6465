package com.nurmuhammad.app6465;
import android.graphics.Color;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

public class MicroActivity extends AppCompatActivity {

    DatabaseHelper dbHelper;
    int currentMacroId;
    String currentMacroName;
    int currentBreakTimeMinutes;
    int totalCyclesRequested; // Jami nechta sikl kerak
    int completedCycles = 0;   // Nechtasi bajarildi

    TextView tvMacroTitle, tvTimer, tvProgressPercent;
    Button btnTimerControl, btnAddMicroTask, btnTimerReset;
    EditText etMicroTaskName;
    ProgressBar progressBar;
    LinearLayout microTasksContainer, llCycleIndicators;

    int totalMicroTasks = 0;
    int completedMicroTasks = 0;

    // Timer o'zgaruvchilari
    private CountDownTimer countDownTimer;
    private boolean isTimerRunning = false;
    private boolean isWorkPeriod = true; // Hozir Ishmi yoki Dammi?
    
    // Standart vaqtlar (millisekundda)
    private static final long DEFAULT_WORK_IN_MILLIS = 25 * 60 * 1000; 
    private long timeLeftInMillis = DEFAULT_WORK_IN_MILLIS; 

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_micro);

        dbHelper = new DatabaseHelper(this);

        // MainActivity'dan kelgan ma'lumotlarni qabul qilib olish
        currentMacroId = getIntent().getIntExtra("MACRO_ID", -1);
        currentMacroName = getIntent().getStringExtra("MACRO_NAME");
        currentBreakTimeMinutes = getIntent().getIntExtra("BREAK_TIME", 5);
        totalCyclesRequested = getIntent().getIntExtra("CYCLES", 1); // Agar sikl aytilmagan bo'lsa, kamida 1 ta.

        tvMacroTitle = findViewById(R.id.tvMacroTitle);
        tvTimer = findViewById(R.id.tvTimer);
        btnTimerControl = findViewById(R.id.btnTimerControl);
        btnTimerReset = findViewById(R.id.btnTimerReset);
        etMicroTaskName = findViewById(R.id.etMicroTaskName);
        btnAddMicroTask = findViewById(R.id.btnAddMicroTask);
        progressBar = findViewById(R.id.progressBar);
        tvProgressPercent = findViewById(R.id.tvProgressPercent);
        microTasksContainer = findViewById(R.id.microTasksContainer);
        llCycleIndicators = findViewById(R.id.llCycleIndicators);

        tvMacroTitle.setText("Maqsad: " + currentMacroName);

        // 1. Birinchi bo'lib sikl aylanalarini chiqaramiz
        setupCycleIndicators();
        // 2. Taymer matnini standart ish vaqtiga qo'yamiz (25:00)
        timeLeftInMillis = DEFAULT_WORK_IN_MILLIS;
        updateTimerText(false); 

        loadMicroTasks();

        btnAddMicroTask.setOnClickListener(v -> {
            String microName = etMicroTaskName.getText().toString().trim();
            if (!microName.isEmpty()) {
                long id = dbHelper.addMicro(currentMacroId, microName);
                addCheckBoxToUI((int) id, microName, false);
                etMicroTaskName.setText("");
                updateProgress();
            }
        });

        // Taymer Boshlash/Pauza tugmasi
        btnTimerControl.setOnClickListener(v -> {
            if (isTimerRunning) pauseTimer();
            else startTimer();
        });

        // Taymer RESET tugmasi
        btnTimerReset.setOnClickListener(v -> resetTimer());
    }

    private void setupCycleIndicators() {
        llCycleIndicators.removeAllViews();
        for (int i = 0; i < totalCyclesRequested; i++) {
            ImageView imageView = new ImageView(this);
            imageView.setImageResource(R.drawable.ic_cycle_pending); // Gray aylana
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(8, 0, 8, 0); // O'rtasidagi bo'shliq
            imageView.setLayoutParams(params);
            llCycleIndicators.addView(imageView);
        }
    }

    private void updateCycleIndicators() {
        // Nechta bajarilgan bo'lsa, o'shantasi yashil qilamiz
        for (int i = 0; i < totalCyclesRequested; i++) {
            ImageView imageView = (ImageView) llCycleIndicators.getChildAt(i);
            if (i < completedCycles) {
                imageView.setImageResource(R.drawable.ic_cycle_complete); // To'lgan aylana
            } else {
                imageView.setImageResource(R.drawable.ic_cycle_pending); // Gray
            }
        }
    }

    private void startTimer() {
        countDownTimer = new CountDownTimer(timeLeftInMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                timeLeftInMillis = millisUntilFinished;
                updateTimerText(true); // Taymer aylanayotganda
            }
            @Override
            public void onFinish() {
                isTimerRunning = false;
                btnTimerControl.setText("Boshlash");
                handlePeriodFinish(); // Bu funksiya juda muhim!
            }
        }.start();

        isTimerRunning = true;
        btnTimerControl.setText("Pauza");
    }

    private void pauseTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        isTimerRunning = false;
        btnTimerControl.setText("Davom etish");
    }

    private void resetTimer() {
        if (countDownTimer != null) countDownTimer.cancel();
        isTimerRunning = false;
        
        // Hamma narsani noldan boshlash:
        completedCycles = 0;
        updateCycleIndicators(); // Aylanalar gray bo'ladi
        
        isWorkPeriod = true; // Ishga qaytarish
        timeLeftInMillis = DEFAULT_WORK_IN_MILLIS; // 25 min
        updateTimerText(false); // Gray rangda
        btnTimerControl.setText("Boshlash");
        Toast.makeText(this, "Taymer qayta ishga tushirildi", Toast.LENGTH_SHORT).show();
    }

    private void handlePeriodFinish() {
        // Agar Ish davri tugagan bo'lsa:
        if (isWorkPeriod) {
            completedCycles++; // Siklni oshiramiz
            updateCycleIndicators(); // Aylanani yashil qilamiz
            
            // Xabarnoma
            Toast.makeText(MicroActivity.this, "Ish sikli yakunlandi!", Toast.LENGTH_LONG).show();

            // DIALOG: "Dam olishni boshlaymizmi yoki keyingi siklga o'tamizmi?"
            showWorkFinishDialog();
        } else {
            // Agar Dam olish davri tugagan bo'lsa:
            Toast.makeText(MicroActivity.this, "Dam olish tugadi, ishga!", Toast.LENGTH_LONG).show();
            setupNextWorkPeriod(); // To'g'ridan-to'g'ri ishga o'tadi
        }
    }

    private void showWorkFinishDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Sikl tugadi!")
                .setMessage("Ajoyib ish! Endi nima qilamiz?")
                // 1. Dam olish tugmasi
                .setPositiveButton("Dam olish (" + currentBreakTimeMinutes + " min)", (dialog, which) -> setupBreakPeriod())
                // 2. Keyingi sikl tugmasi (Birdaniga)
                .setNegativeButton("Keyingi siklni boshlash", (dialog, which) -> setupNextWorkPeriod())
                .setCancelable(false) // Ekran chetini bossa, yopilib ketmaydi
                .show();
    }

    private void setupBreakPeriod() {
        isWorkPeriod = false; // Dam olish
        timeLeftInMillis = currentBreakTimeMinutes * 60 * 1000; // Dam vaqti
        updateTimerText(false); // Rangni o'zgartirish
        startTimer(); // Avtomatik boshlaydi
    }

    private void setupNextWorkPeriod() {
        isWorkPeriod = true; // Ish
        timeLeftInMillis = DEFAULT_WORK_IN_MILLIS; // 25 min
        updateTimerText(false); // Rangni gray qiladi
        startTimer(); // Birdaniga boshlaydi
    }

    private void updateTimerText(boolean isRunning) {
        int minutes = (int) (timeLeftInMillis / 1000) / 60;
        int seconds = (int) (timeLeftInMillis / 1000) % 60;
        String timeLeftFormatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds);
        tvTimer.setText(timeLeftFormatted);

        // Rangini modern modern mantiqqa moslash:
        if (!isWorkPeriod) {
            tvTimer.setTextColor(Color.parseColor("#4CAF50")); // Dam olayotganda YASHIL
        } else if (isRunning) {
            tvTimer.setTextColor(Color.parseColor("#D81B60")); // Ishlayotganda QIZIL
        } else {
            tvTimer.setTextColor(Color.LTGRAY); // To'xtab turganda GRAY
        }
    }

    private void loadMicroTasks() {
        microTasksContainer.removeAllViews();
        totalMicroTasks = 0;
        completedMicroTasks = 0;

        ArrayList<HashMap<String, String>> tasks = dbHelper.getMicrosByMacro(currentMacroId);
        for (HashMap<String, String> task : tasks) {
            int id = Integer.parseInt(task.get("id"));
            String name = task.get("name");
            boolean isCompleted = task.get("is_completed").equals("1");
            addCheckBoxToUI(id, name, isCompleted);
        }
        updateProgress();
    }

    private void addCheckBoxToUI(int id, String name, boolean isCompleted) {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText(name);
        checkBox.setTextSize(16f);
        checkBox.setPadding(0, 15, 0, 15);
        checkBox.setChecked(isCompleted);

        totalMicroTasks++;
        if (isCompleted) completedMicroTasks++;

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            dbHelper.updateMicroStatus(id, isChecked);
            if (isChecked) completedMicroTasks++;
            else completedMicroTasks--;
            updateProgress();
        });

        checkBox.setOnLongClickListener(v -> {
            new AlertDialog.Builder(MicroActivity.this)
                    .setTitle("O'chirish")
                    .setMessage("Ushbu micro-vazifani o'chirasizmi?")
                    .setPositiveButton("Ha", (dialog, which) -> {
                        dbHelper.deleteMicro(id);
                        microTasksContainer.removeView(checkBox);
                        totalMicroTasks--;
                        if (checkBox.isChecked()) completedMicroTasks--;
                        updateProgress();
                    })
                    .setNegativeButton("Yo'q", null)
                    .show();
            return true;
        });

        microTasksContainer.addView(checkBox);
    }

    private void updateProgress() {
        if (totalMicroTasks == 0) {
            progressBar.setProgress(0);
            tvProgressPercent.setText("0%");
            return;
        }
        int percent = (int) (((float) completedMicroTasks / totalMicroTasks) * 100);
        progressBar.setProgress(percent);
        tvProgressPercent.setText(percent + "% (" + completedMicroTasks + "/" + totalMicroTasks + ")");
    }
}
