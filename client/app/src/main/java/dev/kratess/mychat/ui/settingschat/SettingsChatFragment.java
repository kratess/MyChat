package dev.kratess.mychat.ui.settingschat;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.UUID;

import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.databinding.FragmentSettingsChatBinding;
import dev.kratess.mychat.dto.ChatResponseDto;
import dev.kratess.mychat.dto.ChatUserResponseDto;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.ui.common.VerticalSpaceItemDecoration;

public class SettingsChatFragment extends Fragment {

    private static final String TAG = SettingsChatFragment.class.getSimpleName();
    private FragmentSettingsChatBinding binding;
    private RequestAdapter adapter;
    private RecyclerView recyclerView;

    private UUID chatId;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        // Get chat data
        Bundle args = getArguments();
        if (args != null && args.containsKey("chatId")) {
            chatId = UUID.fromString(args.getString("chatId"));
            // safe to use chatId here
        } else {
            // chatId not present
            Log.e("DEBUG", "chatId argument is missing");
            NavController navController = NavHostFragment.findNavController(this);
            navController.navigate(R.id.chats_graph);

            Toast.makeText(getContext(), getString(R.string.select_chat_first), Toast.LENGTH_SHORT).show();
            return null;
        }

        binding = FragmentSettingsChatBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        // Title component
        binding.title
                .showBack()
                .setTitle(getString(R.string.settings_chat))
                .setBackClickListener(v -> {
                    /*Bundle bundle = new Bundle();
                    bundle.putString("chatId", chatId.toString());

                    NavController navController = NavHostFragment.findNavController(this);
                    navController.navigate(R.id.action_navigation_settings_chat_to_navigation_chat, bundle);*/

                    requireActivity().getSupportFragmentManager().popBackStack();
                });

        // Populate chat info
        populateChatInfo(chatId);

        // Set up RecyclerView
        this.recyclerView = binding.recyclerView;
        int spaceInPixels = getResources().getDimensionPixelSize(R.dimen.recycler_item_space);
        recyclerView.addItemDecoration(new VerticalSpaceItemDecoration(spaceInPixels));
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        recyclerView.setLayoutManager(layoutManager);

        adapter = new RequestAdapter(requireContext(), chatId);
        recyclerView.setAdapter(adapter);

        // Submit chat info
        binding.submit.setOnClickListener(v -> changeChatInfo());

        // Delete chat
        binding.chatDelete.setOnClickListener(v -> {
            NetworkManager.getInstance().deleteChat(chatId, new NetworkManager.Callback<>() {
                @Override
                public void onSuccess(ApiSuccess<Object> result) {
                    NavController navController = NavHostFragment.findNavController(SettingsChatFragment.this);
                    navController.navigate(R.id.action_global_chats_graph);

                    Toast.makeText(getContext(), getString(R.string.chat_deleted), Toast.LENGTH_SHORT).show();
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

        return root;
    }

    private void populateChatInfo(UUID chatId) {
        NetworkManager.getInstance().getChat(chatId, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<ChatUserResponseDto> result) {
                ChatUserResponseDto responseDto = result.getData();

                ChatResponseDto chatResponseDto = responseDto.getChat();

                binding.inputName.setText(chatResponseDto.getName());
                binding.inputDescription.setText(chatResponseDto.getDescription());
                binding.inputType.check(chatResponseDto.isPublic() ? R.id.radio_public : R.id.radio_private);
                if (responseDto.getRole().equals(ChatRole.OWNER)) {
                    binding.chatDelete.setVisibility(View.VISIBLE);
                }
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
    }

    private void changeChatInfo() {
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

        NetworkManager.getInstance().updateChat(chatId, name, description.isEmpty() ? null : description, isPublic, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<ChatResponseDto> result) {
                ChatResponseDto responseDto = result.getData();

                Toast.makeText(getContext(), getString(R.string.chat_updated), Toast.LENGTH_SHORT).show();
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
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}
