package com.example.task_app_android;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class MainActivity extends AppCompatActivity {

    private static final String url = "https://nti.urfu.ru/ege-calc/json";
    private static final MediaType json = MediaType.get("application/json; charset=utf-8");
    private EditText editTextMath, editTextRussian, editTextSocialScience, editTextIT, editTextChemistry, editTextPhysics, editTextForeignLanguage, editTextGeography;
    private Button buttonSend, buttonShowAll;
    private TextView textViewStatus, textViewScore;
    private LinearLayout tableResult;

    private final OkHttpClient client = new OkHttpClient();

    private static class Speciality {
        String name;
        String subjects;
        Speciality(String name, String subjects) {
            this.name = name;
            this.subjects = subjects;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        TextView studentData = findViewById(R.id.textView1);
        TextView groupData = findViewById(R.id.textView2);

        editTextMath = findViewById(R.id.editTextMath);
        editTextRussian = findViewById(R.id.editTextRussian);
        editTextSocialScience = findViewById(R.id.editTextSocialScience);
        editTextIT = findViewById(R.id.editTextIT);
        editTextChemistry = findViewById(R.id.editTextChemistry);
        editTextPhysics = findViewById(R.id.editTextPhysics);
        editTextForeignLanguage = findViewById(R.id.editTextForeignLanguage);
        editTextGeography = findViewById(R.id.editTextGeography);
        buttonSend = findViewById(R.id.buttonSend);
        buttonShowAll = findViewById(R.id.buttonShowAll);
        textViewStatus = findViewById(R.id.textViewStatus);
        textViewScore = findViewById(R.id.textViewScore);
        tableResult = findViewById(R.id.tableResult);

        studentData.setText("Shabalin E.K.");
        studentData.setTextSize(20);
        studentData.setTextColor(Color.GRAY);

        groupData.setText("T-433901-IST");
        groupData.setTextSize(20);
        groupData.setTextColor(Color.RED);

        buttonSend.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onSendClick();
            }
        });

        buttonShowAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                int[] all = {100, 100, 100, 100, 100, 100, 100, 100};
                sendRequest(all, false);
            }
        });
    }

    private int readScore(EditText field, boolean required) {
        String s = field.getText().toString().trim();
        if (s.isEmpty()) {
            if (required) {
                field.setError("Required field");
                return -1;
            }
            return 0;
        }
        int value;
        try {
            value = Integer.parseInt(s);
        } catch (NumberFormatException e) {
            field.setError("Enter number");
            return -1;
        }
        if (value < 0 || value > 100) {
            field.setError("Score from 0 to 100");
            return -1;
        }
        return value;
    }

    private void onSendClick() {
        int[] scores = {
                readScore(editTextMath, true),
                readScore(editTextRussian, true),
                readScore(editTextSocialScience, false),
                readScore(editTextIT, false),
                readScore(editTextChemistry, false),
                readScore(editTextPhysics, false),
                readScore(editTextForeignLanguage, false),
                readScore(editTextGeography, false)
        };
        for (int s : scores) {
            if (s < 0) return;
        }
        sendRequest(scores, true);
    }

    private void sendRequest(int[] i, final boolean withScore) {
        String jsonRequest;
        try {
            JSONObject json = new JSONObject();
            json.put("math", i[0]);
            json.put("rus", i[1]);
            json.put("social", i[2]);
            json.put("inform", i[3]);
            json.put("chemistry", i[4]);
            json.put("physics", i[5]);
            json.put("eng", i[6]);
            json.put("geo", i[7]);
            jsonRequest = json.toString();
            Log.d("USE", "request=" + jsonRequest);
        } catch (JSONException e) {
            showStatus("Error with report");
            return;
        }

        int full_score = 0;
        for (int c : i) full_score += c;
        final int total = full_score;

        RequestBody body = RequestBody.create(jsonRequest, json);
        Request request = new Request.Builder().url(url).post(body).build();

        setButtonsEnabled(false);
        showStatus("Loading");

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> showStatus("Connection error: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (ResponseBody responseBody = response.body()) {
                    String text = responseBody != null ? responseBody.string() : "";
                    Log.d("USE", "code=" + response.code() + " body=" + text);

                    if (!response.isSuccessful()) {
                        runOnUiThread(() -> showStatus("Request error: " + response.code()));
                        return;
                    }
                    List<Speciality> list = parseSpecialities(text);
                    runOnUiThread(() -> showTable(list, withScore, total));
                }
            }
        });
    }

    private void setButtonsEnabled(boolean enabled) {
        buttonSend.setEnabled(enabled);
        buttonShowAll.setEnabled(enabled);
    }

    private void showStatus(String text) {
        textViewStatus.setText(text);
        textViewStatus.setVisibility(View.VISIBLE);
        tableResult.setVisibility(View.GONE);
        setButtonsEnabled(true);
    }

    private void showTable(List<Speciality> list, boolean withScore, int total) {
        setButtonsEnabled(true);
        buttonShowAll.setVisibility(View.VISIBLE);

        if (list.isEmpty()) {
            showStatus("No available specialities");
            return;
        }

        textViewStatus.setVisibility(View.GONE);
        tableResult.setVisibility(View.VISIBLE);

        tableResult.removeViews(1, tableResult.getChildCount() - 1);

        textViewScore.setVisibility(withScore ? View.VISIBLE : View.GONE);

        for (Speciality d : list) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(makeCell(d.name, 4));
            row.addView(makeCell(d.subjects, 4));
            if (withScore) {
                row.addView(makeCell(String.valueOf(total), 2));
            }
            tableResult.addView(row);
        }
    }

    private TextView makeCell(String text, float weight) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        int p = (int) (6 * getResources().getDisplayMetrics().density);
        tv.setPadding(p, p, p, p);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
        return tv;
    }

    private List<Speciality> parseSpecialities(String text) {
        List<Speciality> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(text);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                result.add(new Speciality(obj.getString("specialty_name"), buildSubjects(obj)));
            }
        } catch (JSONException e) {
            Log.d("USE", "Parse error: " + e);
        }
        return result;
    }

    private String buildSubjects(JSONObject obj) {
        String[] keys = {"math_point", "rus_point", "itk_point", "soc_point",
                "chem_point", "phys_point", "en_point", "geo_point"};
        String[] names = {"Math", "Russian", "IT", "Social Science",
                "Chemistry", "Physics", "Foreign Language", "Geography"};

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < keys.length; i++) {
            int point = obj.optInt(keys[i], 0);
            if (point > 0) {
                if (sb.length() > 0) sb.append("\n");
                sb.append(names[i]).append(" - ").append(point);
            }
        }
        return sb.toString();
    }
}