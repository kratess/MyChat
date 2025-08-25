package dev.kratess.mychat;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import dev.kratess.mychat.databinding.ActivityAuthBinding;
import dev.kratess.mychat.dto.AuthResponseDto;
import dev.kratess.mychat.ui.signin.SignInFragment;
import dev.kratess.mychat.ui.signup.SignUpFragment;

public class AuthActivity extends AppCompatActivity {

    private ActivityAuthBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Not first time opened activity
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(binding.authFragmentContainer.getId(), new SignUpFragment())
                    .commit();
        }

    }

    // Method to switch to SignInFragment
    public void showSignInFragment() {
        getSupportFragmentManager().beginTransaction()
                .replace(binding.authFragmentContainer.getId(), new SignInFragment())
                .addToBackStack(null) // so user can press back to return
                .commit();
    }

    // Method to switch to SignUpFragment
    public void showSignUpFragment() {
        getSupportFragmentManager().beginTransaction()
                .replace(binding.authFragmentContainer.getId(), new SignUpFragment())
                .addToBackStack(null)
                .commit();
    }

    // Save JWT
    public void saveAuthPref(AuthResponseDto responseDto) {
        SharedPreferences prefs = getSharedPreferences("app_auth", Context.MODE_PRIVATE);
        prefs.edit().putString("jwt_token", responseDto.getJwt().getToken()).apply();

        Toast.makeText(this, getString(R.string.authenticated), Toast.LENGTH_SHORT).show();
    }

}