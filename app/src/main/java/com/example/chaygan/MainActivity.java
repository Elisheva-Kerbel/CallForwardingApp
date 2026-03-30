package com.example.chaygan;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telephony.TelephonyManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private EditText etPhoneNumber;
    private TextView tvStatus;
    private Button btnEnable, btnDisable;
    private ImageButton btnRefreshSmall;
    private String lastInputNumber = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        getWindow().setStatusBarColor(Color.parseColor("#1A1C1E"));

        etPhoneNumber = findViewById(R.id.etPhoneNumber);
        tvStatus = findViewById(R.id.tvStatus);
        btnEnable = findViewById(R.id.btnEnable);
        btnDisable = findViewById(R.id.btnDisable);
        btnRefreshSmall = findViewById(R.id.btnRefreshSmall);

        checkPermissions();

        SharedPreferences prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("isFirstRun", true)) {
            new Handler(Looper.getMainLooper()).postDelayed(this::showInstructionsPopup, 600);
            prefs.edit().putBoolean("isFirstRun", false).apply();
        }

        btnEnable.setOnClickListener(v -> {
            String num = etPhoneNumber.getText().toString().trim();
            if (isValidIsraeliPhone(num)) {
                hideKeyboard();
                lastInputNumber = num;
                new AlertDialog.Builder(this)
                        .setTitle("אישור פעולה")
                        .setMessage("להפעיל הפניה למספר " + num + "?")
                        .setPositiveButton("אשר", (d, w) -> executeAction("*21*" + num + "#", "שולח בקשה לרשת..."))
                        .setNegativeButton("ביטול", null)
                        .show();
            } else {
                etPhoneNumber.setError("מספר לא תקין");
            }
        });

        btnDisable.setOnClickListener(v -> {
            hideKeyboard();
            executeAction("##21#", "מבטל שירות...");
        });

        btnRefreshSmall.setOnClickListener(v -> executeAction("*#21#", "מרענן סטטוס..."));

        findViewById(R.id.btnInstructions).setOnClickListener(v -> showInstructionsPopup());

        // בדיקה אוטומטית ראשונית
        new Handler(Looper.getMainLooper()).postDelayed(() -> executeUssd("*#21#"), 1200);
    }

    private void executeAction(String mmiCode, String msg) {
        if (!msg.isEmpty()) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        executeUssd(mmiCode);
    }

    private void executeUssd(String mmiCode) {
        TelephonyManager tm = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return;

        tm.sendUssdRequest(mmiCode, new TelephonyManager.UssdResponseCallback() {
            @Override
            public void onReceiveUssdResponse(TelephonyManager telephonyManager, String request, CharSequence response) {
                String resStr = response.toString();
                tvStatus.setText(parseStatus(resStr));

                if (request.contains("*21*")) {
                    showFinalSuccessDialog("השירות הופעל בהצלחה", "הפניית השיחות פעילה כעת למספר: " + lastInputNumber);
                    // רענון אוטומטי אחרי הפעלה
                    new Handler(Looper.getMainLooper()).postDelayed(() -> executeUssd("*#21#"), 1000);
                } else if (request.equals("##21#")) {
                    showFinalSuccessDialog("השירות הופסק", "הפניית השיחות בוטלה בהצלחה.");
                    // רענון אוטומטי אחרי ביטול
                    new Handler(Looper.getMainLooper()).postDelayed(() -> executeUssd("*#21#"), 1000);
                }
            }

            @Override
            public void onReceiveUssdResponseFailed(TelephonyManager telephonyManager, String request, int failureCode) {
                tvStatus.setText("שגיאת רשת/SIM");
                tvStatus.setTextColor(Color.GRAY);
            }
        }, new Handler(Looper.getMainLooper()));
    }

    private String parseStatus(String response) {
        if (response == null || response.isEmpty()) return "סטטוס לא ידוע";

        // מחפש מספר טלפון (7 ספרות ומעלה)
        Pattern pattern = Pattern.compile("\\d{7,}");
        Matcher matcher = pattern.matcher(response);

        if (matcher.find()) {
            String foundNumber = matcher.group();

            // המרה מ-972 ל-0
            if (foundNumber.startsWith("972")) {
                foundNumber = "0" + foundNumber.substring(3);
            }

            tvStatus.setTextColor(Color.parseColor("#4CAF50")); // ירוק
            return "הפניה פעילה ל: " + foundNumber;
        }

        String res = response.toLowerCase();
        if (res.contains("not") || res.contains("disabled") || res.contains("inactive") ||
                res.contains("בוטלה") || res.contains("מבוטל") || res.contains("כבוי")) {
            tvStatus.setTextColor(Color.parseColor("#FF5252")); // אדום
            return "ההפניה כבויה";
        }

        tvStatus.setTextColor(Color.GRAY);
        return "לא הוגדרה הפניה";
    }

    private void showFinalSuccessDialog(String title, String message) {
        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("מעולה", null)
                .show();
    }

    private void showInstructionsPopup() {
        View popupView = LayoutInflater.from(this).inflate(R.layout.instructions_sheet, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(popupView)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        popupView.findViewById(R.id.btnClosePopup).setOnClickListener(v -> dialog.dismiss());
        popupView.findViewById(R.id.btnGotIt).setOnClickListener(v -> dialog.dismiss());

        dialog.show();
    }

    private boolean isValidIsraeliPhone(String phone) {
        if (phone == null || phone.isEmpty()) return false;
        String clean = phone.replaceAll("[^0-9]", "");
        if (clean.startsWith("05")) return clean.length() == 10;
        return clean.length() == 9;
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private void checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, 100);
        }
    }
}