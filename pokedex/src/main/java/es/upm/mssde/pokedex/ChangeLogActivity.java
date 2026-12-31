package es.upm.mssde.pokedex;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedDispatcher;

import java.nio.charset.StandardCharsets;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ChangeLogActivity extends AppCompatActivity {
    private TextView changelogTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.changelog_activity);

        changelogTextView = findViewById(R.id.changelogTextView);
        ImageButton buttonBack = findViewById(R.id.button_back);
        Button buttonHome = findViewById(R.id.button_home);
        Button buttonCoffee = findViewById(R.id.button_buy_me_a_coffee);

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://api.github.com/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        GithubService service = retrofit.create(GithubService.class);
        Call<GithubService.GitHubContent> call = service.getChangelog("alvarodev-lc", "TeamDex", "CHANGELOG.md");

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<GithubService.GitHubContent> call, @NonNull Response<GithubService.GitHubContent> response) {
                GithubService.GitHubContent body = response.body();
                if (!response.isSuccessful() || body == null || body.content == null) {
                    changelogTextView.setText(R.string.failed_to_load_changelog);
                    return;
                }
                changelogTextView.setText(new String(
                        Base64.decode(body.content, Base64.DEFAULT), StandardCharsets.UTF_8));
            }

            @Override
            public void onFailure(@NonNull Call<GithubService.GitHubContent> call, @NonNull Throwable t) {
                changelogTextView.setText(R.string.failed_to_load_changelog);
            }
        });

        // Set up button click listeners
        buttonBack.setOnClickListener(v -> {
            OnBackPressedDispatcher dispatcher = getOnBackPressedDispatcher();
            dispatcher.onBackPressed(); // Navigate back using OnBackPressedDispatcher
        });

        buttonHome.setOnClickListener(v -> {
            Intent intent = new Intent(ChangeLogActivity.this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
        });

        buttonCoffee.setOnClickListener(v -> openBuyMeACoffee(this));
    }

    public static void openBuyMeACoffee(android.content.Context context) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://buymeacoffee.com/alvarodevlc"));
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show();
        }
    }
}
