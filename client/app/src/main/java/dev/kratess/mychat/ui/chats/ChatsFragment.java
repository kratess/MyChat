package dev.kratess.mychat.ui.chats;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.databinding.FragmentChatsBinding;
import dev.kratess.mychat.dto.ChatPreviewResponseDto;
import dev.kratess.mychat.ui.common.VerticalSpaceItemDecoration;

public class ChatsFragment extends Fragment {

    private static final String TAG = ChatsFragment.class.getSimpleName();

    private FragmentChatsBinding binding;
    private ChatAdapter adapter;

    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentChatsBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Title component
        binding.title
                .setTitle(getString(R.string.title_chats))
                .setAction(getString(R.string.create_chat))
                .setActionClickListener(v -> {
                    NavController navController = NavHostFragment.findNavController(this);
                    navController.navigate(R.id.action_navigation_chats_to_navigation_create_chat);
                });

        // Set up RecyclerView
        RecyclerView recyclerView = binding.recyclerView;
        int spaceInPixels = getResources().getDimensionPixelSize(R.dimen.recycler_item_space);
        recyclerView.addItemDecoration(new VerticalSpaceItemDecoration(spaceInPixels));
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ChatAdapter(this);
        recyclerView.setAdapter(adapter);

        retrieveChats(null);
    }

    @Override
    public void onStart() {
        super.onStart();

        // Search
        binding.inputSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // No action needed here
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Cancel any pending search tasks
                searchHandler.removeCallbacks(searchRunnable);
            }

            @Override
            public void afterTextChanged(Editable s) {
                // Define new delayed search task
                searchRunnable = new Runnable() {
                    @Override
                    public void run() {
                        performSearch(s.toString());
                    }
                };

                // Post new delayed task with 500ms delay
                searchHandler.postDelayed(searchRunnable, 500);
            }
        });
    }

    private void performSearch(String query) {
        retrieveChats(query.isEmpty() ? null : query);
    }

    private void retrieveChats(@Nullable String search) {
        NetworkManager.getInstance().getChats(search, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<ChatPreviewResponseDto[]> result) {
                ChatPreviewResponseDto[] responseDto = result.getData();

                adapter.setChats(responseDto);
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
