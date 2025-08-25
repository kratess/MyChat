package dev.kratess.mychat.ui.createchat;

import android.os.Bundle;
import android.text.InputFilter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;

import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.databinding.FragmentCreateChatBinding;
import dev.kratess.mychat.dto.ChatResponseDto;

public class CreateChatFragment extends Fragment {

    private static final String TAG = CreateChatFragment.class.getSimpleName();
    private FragmentCreateChatBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentCreateChatBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Title component
        binding.title
                .showBack()
                .setTitle(getString(R.string.title_create_chat))
                .setBackClickListener(v -> {
                    requireActivity().getSupportFragmentManager().popBackStack();
                });
    }

    @Override
    public void onStart() {
        super.onStart();

        // Block space, tab, newline
        binding.inputName.setFilters(new InputFilter[]{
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

        // Submit
        binding.submit.setOnClickListener(v -> {
            String name = binding.inputName.getText().toString();
            String description = binding.inputDescription.getText().toString();

            // Name check
            if (name.isBlank()) {
                Toast.makeText(getContext(), "name " + getString(R.string.not_blank), Toast.LENGTH_SHORT).show();
                return;
            }

            if (name.length() > 32) {
                Toast.makeText(getContext(), "username " + getString(R.string.between_1_32), Toast.LENGTH_SHORT).show();
                return;
            }

            // Description check
            if (!description.isEmpty() && description.length() > 32) {
                Toast.makeText(getContext(), "description " + getString(R.string.between_1_32), Toast.LENGTH_SHORT).show();
                return;
            }

            // Chat Type check
            RadioGroup privacyGroup = binding.inputType;
            int selectedId = privacyGroup.getCheckedRadioButtonId();

            boolean isPublic = selectedId == R.id.radio_public;

            // Call NetworkManager
            NetworkManager.getInstance().createChat(name, description.isEmpty() ? null : description, isPublic, new NetworkManager.Callback<ChatResponseDto>() {
                @Override
                public void onSuccess(ApiSuccess<ChatResponseDto> result) {
                    ChatResponseDto responseDto = result.getData();

                    Bundle bundle = new Bundle();
                    bundle.putString("chatId", responseDto.getId().toString());

                    NavController navController = NavHostFragment.findNavController(CreateChatFragment.this);
                    navController.navigate(R.id.action_global_chat_graph, bundle);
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
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}
