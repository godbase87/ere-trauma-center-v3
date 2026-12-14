
package com.ere.traumacenter;

import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;

import com.google.firebase.messaging.FirebaseMessaging;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    private android.content.SharedPreferences prefs;
    private LinearLayout root;
    private String nickname = "";
    private boolean isAdmin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("ere_app", MODE_PRIVATE);
        nickname = prefs.getString("nickname", "");
        isAdmin = prefs.getBoolean("admin", false);

        setupPushNotifications();
        showHome();
    }

    private boolean configured() {
        return !BuildConfig.SUPABASE_URL.contains("YOUR_PROJECT")
                && !BuildConfig.SUPABASE_ANON_KEY.contains("YOUR_SUPABASE");
    }

    private void api(String path, String method,
                     JSONObject payload, ApiCallback callback) {

        if (!configured()) {
            callback.done(null, "Supabase 설정이 필요합니다.");
            return;
        }

        executor.execute(() -> {
            HttpURLConnection connection = null;

            try {
                URL url = new URL(
                        BuildConfig.SUPABASE_URL.replaceAll("/+$", "") + path);

                connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod(method);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(15000);

                connection.setRequestProperty(
                        "apikey", BuildConfig.SUPABASE_ANON_KEY);

                connection.setRequestProperty(
                        "Authorization",
                        "Bearer " + BuildConfig.SUPABASE_ANON_KEY);

                connection.setRequestProperty(
                        "Content-Type", "application/json");

                connection.setRequestProperty(
                        "Prefer",
                        "resolution=merge-duplicates,return=minimal");

                if (payload != null) {
                    connection.setDoOutput(true);

                    byte[] bytes = payload.toString()
                            .getBytes(StandardCharsets.UTF_8);

                    try (OutputStream out = connection.getOutputStream()) {
                        out.write(bytes);
                    }
                }

                int status = connection.getResponseCode();

                InputStream stream = status >= 200 && status < 300
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                StringBuilder response = new StringBuilder();

                if (stream != null) {
                    try (BufferedReader reader =
                                 new BufferedReader(new InputStreamReader(
                                         stream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            response.append(line);
                        }
                    }
                }

                String result = response.toString();

                runOnUiThread(() -> {
                    if (status >= 200 && status < 300) {
                        callback.done(result, null);
                    } else {
                        callback.done(null,
                                result.isEmpty()
                                        ? "서버 요청 실패 (" + status + ")"
                                        : result);
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() ->
                        callback.done(null,
                                e.getMessage() == null
                                        ? "네트워크 오류"
                                        : e.getMessage()));
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private interface ApiCallback {
        void done(String result, String error);
    }

    private void page(String title) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setBackgroundColor(0xFFF4F6F9);

        TextView heading = new TextView(this);
        heading.setText(title);
        heading.setTextSize(24);
        heading.setTextColor(0xFF173454);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(16, 24, 16, 24);

        outer.addView(heading);

        ScrollView scroll = new ScrollView(this);

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 8, 24, 24);

        scroll.addView(root);
        outer.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(outer);
    }

    private void label(String value) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(16);
        view.setTextColor(0xFF263445);
        view.setPadding(0, 8, 0, 8);
        root.addView(view);
    }

    private EditText input(String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setSingleLine(true);

        root.addView(edit,
                new LinearLayout.LayoutParams(-1, -2));

        return edit;
    }

    private void action(String title, Runnable runnable) {
        Button button = new Button(this);
        button.setText(title);
        button.setOnClickListener(v -> runnable.run());

        root.addView(button,
                new LinearLayout.LayoutParams(-1, -2));
    }

    private void message(String value) {
        Toast.makeText(this, value, Toast.LENGTH_LONG).show();
    }

    private void showHome() {
        if (nickname.trim().isEmpty()) {
            showJoin();
            return;
        }

        page("에레 중층외상센터");

        saveDeviceToken(prefs.getString("fcm_token", ""));

        label("환영합니다, " + nickname + " 님");

        action("요일별 레이드 일정",
                () -> loadSchedules("raid"));

        action("시간별 어비스 보스 일정",
                () -> loadSchedules("abyss"));

        if (isAdmin) {
            action("관리자 일정 등록",
                    this::showAdminSchedule);
        }

        action("로그아웃", () -> {
            prefs.edit().clear().apply();
            nickname = "";
            isAdmin = false;
            showJoin();
        });
    }

    private void showJoin() {
        page("에레 중층외상센터");

        label("회원가입");
        label("처음 가입하는 회원만 이용하세요.");

        EditText nick = input("캐릭터 닉네임");
        EditText code = input("가입 코드");

        action("회원가입", () -> {
            String n = nick.getText().toString().trim();
            String c = code.getText().toString().trim();

            if (n.isEmpty() || c.isEmpty()) {
                message("닉네임과 가입 코드를 입력해 주세요.");
                return;
            }

            try {
                JSONObject body = new JSONObject()
                        .put("p_nickname", n)
                        .put("p_invite_code", c);

                api("/rest/v1/rpc/legion_app_register",
                        "POST", body, (result, error) -> {

                    if (error != null) {
                        message(error);
                    } else {
                        nickname = n;
                        isAdmin = false;

                        prefs.edit()
                                .putString("nickname", n)
                                .putBoolean("admin", false)
                                .apply();

                        message("회원가입 완료");
                        showHome();
                    }
                });

            } catch (Exception e) {
                message(e.getMessage());
            }
        });

        label("────────────────");
        label("기존 회원 로그인");
        label("가입한 닉네임과 공용 코드를 입력하세요.");

        EditText memberNick = input("가입한 캐릭터 닉네임");
        EditText memberCode = input("공용 로그인 코드");

        action("회원 로그인", () -> {
            String n = memberNick.getText().toString().trim();
            String c = memberCode.getText().toString().trim();

            if (n.isEmpty() || c.isEmpty()) {
                message("닉네임과 로그인 코드를 입력해 주세요.");
                return;
            }

            try {
                JSONObject body = new JSONObject()
                        .put("p_nickname", n)
                        .put("p_login_code", c);

                api("/rest/v1/rpc/legion_app_member_login",
                        "POST", body, (result, error) -> {

                    if (error != null) {
                        message(error);
                    } else if ("true".equalsIgnoreCase(result.trim())) {
                        nickname = n;
                        isAdmin = false;

                        prefs.edit()
                                .putString("nickname", n)
                                .putBoolean("admin", false)
                                .apply();

                        message("로그인 성공");
                        showHome();

                    } else {
                        message("닉네임 또는 로그인 코드가 올바르지 않습니다.");
                    }
                });

            } catch (Exception e) {
                message(e.getMessage());
            }
        });

        label("────────────────");
        label("관리자 로그인");

        EditText adminNick = input("관리자 닉네임");
        EditText adminCode = input("관리자 인증 코드");

        action("관리자 로그인", () -> {
            String n = adminNick.getText().toString().trim();
            String c = adminCode.getText().toString().trim();

            if (n.isEmpty() || c.isEmpty()) {
                message("관리자 닉네임과 인증 코드를 입력하세요.");
                return;
            }

            try {
                JSONObject body = new JSONObject()
                        .put("p_nickname", n)
                        .put("p_admin_code", c);

                api("/rest/v1/rpc/legion_app_admin_login",
                        "POST", body, (result, error) -> {

                    if (error != null) {
                        message(error);
                    } else if ("true".equalsIgnoreCase(result.trim())) {
                        nickname = n;
                        isAdmin = true;

                        prefs.edit()
                                .putString("nickname", n)
                                .putBoolean("admin", true)
                                .apply();

                        message("관리자 로그인 성공");
                        showHome();

                    } else {
                        message("관리자 인증에 실패했습니다.");
                    }
                });

            } catch (Exception e) {
                message(e.getMessage());
            }
        });
    }

    private void loadSchedules(String kind) {
        String title = kind.equals("raid")
                ? "요일별 레이드 일정"
                : "시간별 어비스 보스 일정";

        api("/rest/v1/legion_app_schedules?select=*&kind=eq."
                        + kind + "&order=event_time.asc",
                "GET", null, (result, error) -> {

                    if (error != null) {
                        message(error);
                        return;
                    }

                    page(title);
                    action("홈으로", this::showHome);

                    try {
                        JSONArray items = new JSONArray(result);

                        if (items.length() == 0) {
                            label("등록된 일정이 없습니다.");
                        }

                        String[] days = {
                                "월", "화", "수", "목", "금", "토", "일"
                        };

                        for (int i = 0; i < items.length(); i++) {
                            JSONObject item = items.getJSONObject(i);

                            String time =
                                    item.optString("event_time", "");

                            if (time.length() >= 5) {
                                time = time.substring(0, 5);
                            }

                            String day = "";

                            if (!item.isNull("day_of_week")) {
                                day = " · "
                                        + days[item.getInt("day_of_week") - 1]
                                        + "요일";
                            }

                            label(time + day + "\n"
                                    + item.optString("title"));
                        }

                    } catch (Exception e) {
                        message("일정 데이터를 읽지 못했습니다: "
                                + e.getMessage());
                    }
                });
    }

    private void showAdminSchedule() {
        page("관리자 일정 등록");

        action("홈으로", this::showHome);

        Spinner kind = new Spinner(this);

        kind.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{"요일별 레이드", "매일 어비스 보스"}));

        root.addView(kind);

        EditText title = input("레이드 또는 보스 이름");

        Spinner day = new Spinner(this);

        day.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                new String[]{
                        "월요일", "화요일", "수요일",
                        "목요일", "금요일", "토요일", "일요일"
                }));

        root.addView(day);

        EditText time = input("시간 (예: 21:30)");
        EditText adminCode = input("관리자 인증 코드");

        action("일정 저장", () -> {
            boolean abyss = kind.getSelectedItemPosition() == 1;
            String t = time.getText().toString().trim();

            if (title.getText().toString().trim().isEmpty()
                    || !t.matches("\\d{2}:\\d{2}")) {
                message("이름과 HH:mm 형식의 시간을 입력해 주세요.");
                return;
            }

            try {
                JSONObject body = new JSONObject()
                        .put("p_admin_code",
                                adminCode.getText().toString().trim())
                        .put("p_id", JSONObject.NULL)
                        .put("p_kind", abyss ? "abyss" : "raid")
                        .put("p_title",
                                title.getText().toString().trim())
                        .put("p_day_of_week",
                                abyss ? JSONObject.NULL
                                        : day.getSelectedItemPosition() + 1)
                        .put("p_event_time", t + ":00")
                        .put("p_repeat_daily", abyss);

                api("/rest/v1/rpc/legion_app_save_schedule",
                        "POST", body, (result, error) -> {

                    if (error != null) {
                        message(error);
                    } else {
                        message("일정을 저장했습니다.");
                        showHome();
                    }
                });

            } catch (Exception e) {
                message(e.getMessage());
            }
        });
    }


private void setupPushNotifications() {
    if (Build.VERSION.SDK_INT >= 33
            && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) {
        requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                1001
        );
    }

    FirebaseMessaging.getInstance().getToken()
            .addOnCompleteListener(task -> {
                if (!task.isSuccessful()) {
                    message("FCM 토큰 발급 실패: "
                            + task.getException());
                    return;
                }

                String token = task.getResult();

                if (token == null || token.trim().isEmpty()) {
                    message("FCM 토큰이 비어 있습니다.");
                    return;
                }

                prefs.edit()
                        .putString("fcm_token", token)
                        .apply();

                message("푸시 토큰 발급 성공");

                saveDeviceToken(token);
            });
}

private void saveDeviceToken(String token) {
    if (nickname == null || nickname.trim().isEmpty()
            || token == null || token.trim().isEmpty()) {
        message("닉네임 또는 토큰이 없습니다.");
        return;
    }

    try {
        JSONObject body = new JSONObject()
                .put("nickname", nickname)
                .put("fcm_token", token)
                .put("notifications_enabled", true);

        api("/rest/v1/legion_app_device_tokens?on_conflict=fcm_token",
                "POST", body, (result, error) -> {
                    if (error != null) {
                        message("Supabase 저장 실패: " + error);
                    } else {
                        message("푸시 기기 등록 성공!");
                    }
                });

    } catch (Exception e) {
        message("토큰 저장 오류: " + e.getMessage());
    }
}


    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
