package dev.kratess.mychat.ui.signup;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import dev.kratess.mychat.AuthActivity;
import dev.kratess.mychat.MainActivity;
import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.databinding.FragmentSignUpBinding;
import dev.kratess.mychat.dto.AuthResponseDto;

public class SignUpFragment extends Fragment {

    private static final String TAG = SignUpFragment.class.getSimpleName();
    private FragmentSignUpBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSignUpBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
    }

    @Override
    public void onStart() {
        super.onStart();

        // Block space, tab, newline
        binding.signUpInputUsername.setFilters(new InputFilter[]{
                (source, start, end, dest, dstart, dend) -> {
                    for (int i = start; i < end; i++) {
                        char c = source.charAt(i);
                        if (Character.isWhitespace(c)) { // blocks space, tab, newline
                            return "";
                        }
                    }
                    return null;
                }
        });
        binding.signUpInputPassword.setFilters(new InputFilter[]{
                (source, start, end, dest, dstart, dend) -> {
                    for (int i = start; i < end; i++) {
                        char c = source.charAt(i);
                        if (Character.isWhitespace(c)) { // blocks space, tab, newline
                            return "";
                        }
                    }
                    return null;
                }
        });

        // Sign in submit
        binding.signUpSubmit.setOnClickListener(v -> {
            String username = binding.signUpInputUsername.getText().toString();
            String password = binding.signUpInputPassword.getText().toString();

            // Username check
            if (username.isBlank()) {
                Toast.makeText(getContext(), "username " + getString(R.string.not_blank), Toast.LENGTH_SHORT).show();
                return;
            }

            if (username.length() < 4 || username.length() > 32) {
                Toast.makeText(getContext(), "username " + getString(R.string.between_4_32), Toast.LENGTH_SHORT).show();
                return;
            }

            // Password check
            if (password.isBlank()) {
                Toast.makeText(getContext(), "password " + getString(R.string.not_blank), Toast.LENGTH_SHORT).show();
                return;
            }

            if (password.length() < 8 || password.length() > 32) {
                Toast.makeText(getContext(), "password " + getString(R.string.between_8_32), Toast.LENGTH_SHORT).show();
                return;
            }

            // Call NetworkManager
            NetworkManager.getInstance().signUp(username, password, new NetworkManager.Callback<AuthResponseDto>() {
                @Override
                public void onSuccess(ApiSuccess<AuthResponseDto> result) {
                    AuthResponseDto responseDto = result.getData();

                    // Save JWT and user
                    ((AuthActivity) requireActivity()).saveAuthPref(responseDto);

                    // Navigate to MainActivity and finish auth activity
                    Intent intent = new Intent(getActivity(), MainActivity.class);
                    startActivity(intent);
                    requireActivity().finish();
                }

                @Override
                public void onFail(ApiFail result) {
                    Toast.makeText(getContext(), result.getFirstErrorMessage(), Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(ApiError result) {
                    Toast.makeText(getContext(), result.getMessage(), Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onException(Exception ex) {
                    Toast.makeText(getContext(), getString(R.string.unexpected_error), Toast.LENGTH_SHORT).show();
                    Log.e(TAG, ex.getMessage(), ex);
                }
            });
        });

        // Sign up instead
        binding.signInTextView.setOnClickListener(v -> {
            ((AuthActivity) requireActivity()).showSignInFragment();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}