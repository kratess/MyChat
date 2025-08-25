package dev.kratess.mychat.ui.chat;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.Date;
import java.util.UUID;

import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.SseClient;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.databinding.FragmentChatBinding;
import dev.kratess.mychat.dto.ChatResponseDto;
import dev.kratess.mychat.dto.ChatUserResponseDto;
import dev.kratess.mychat.dto.MessageDeleteResponseDto;
import dev.kratess.mychat.dto.MessageUserResponseDto;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.ui.common.VerticalSpaceItemDecoration;

public class ChatFragment extends Fragment {

    private static final String TAG = ChatFragment.class.getSimpleName();

    private FragmentChatBinding binding;
    private MessageAdapter adapter;
    private RecyclerView recyclerView;

    private UUID chatId;
    private boolean isPublic;
    private boolean containsUser;
    private boolean pendingRequest;
    private boolean isLoadingMessages = false;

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

            requireActivity().getSupportFragmentManager().popBackStack();

            Toast.makeText(getContext(), getString(R.string.select_chat_first), Toast.LENGTH_SHORT).show();
            return null;
        }

        // Lifecycle
        getViewLifecycleOwner().getLifecycle().addObserver(new FragmentLifecycleListener());

        binding = FragmentChatBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        // Set up RecyclerView
        this.recyclerView = binding.recyclerView;
        int spaceInPixels = getResources().getDimensionPixelSize(R.dimen.recycler_item_space);
        recyclerView.addItemDecoration(new VerticalSpaceItemDecoration(spaceInPixels));
        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        layoutManager.setStackFromEnd(true); // This makes the RecyclerView show content from the bottom
        recyclerView.setLayoutManager(layoutManager);

        // auto load messages
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);

                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null) {
                    int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();

                    if (firstVisibleItemPosition == 0 && !isLoadingMessages) { // Top reached & not loading
                        retrieveMessages(); // load more when user scrolled to top
                    }
                }
            }
        });

        adapter = new MessageAdapter(requireContext());
        recyclerView.setAdapter(adapter);

        // Input
        EditText input = binding.input;
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                String content = input.getText().toString();

                // Password input
                if (content.isBlank()) {
                    Toast.makeText(getContext(), "content " + getString(R.string.not_blank), Toast.LENGTH_SHORT).show();
                } else if (content.length() > 256) {
                    Toast.makeText(getContext(), "content " + getString(R.string.between_1_256), Toast.LENGTH_SHORT).show();
                } else {
                    input.getText().clear();
                    // Post message
                    postMessage(content);
                }

                // Optionally hide keyboard
                InputMethodManager imm = (InputMethodManager) v.getContext().getSystemService(requireContext().INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(v.getWindowToken(), 0);

                return true; // consume the action
            }
            return false;
        });

        // Ask request chat
        binding.chatRequest.setOnClickListener(v -> {
            if (pendingRequest) {
                // Withdraw request
                NetworkManager.getInstance().withdrawChatRequest(chatId, new NetworkManager.Callback<>() {
                    @Override
                    public void onSuccess(ApiSuccess<Object> result) {
                        pendingRequest = false;
                        binding.chatRequest.setText(getString(R.string.request));

                        Toast.makeText(getContext(), getString(R.string.request_withdrawn), Toast.LENGTH_SHORT).show();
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
            } else {
                // Crete request
                NetworkManager.getInstance().askChatRequest(chatId, new NetworkManager.Callback<>() {
                    @Override
                    public void onSuccess(ApiSuccess<Object> result) {
                        if (isPublic) {
                            binding.input.setVisibility(View.VISIBLE);
                            binding.chatRequest.setVisibility(View.GONE);

                            Toast.makeText(getContext(), getString(R.string.joined_chat), Toast.LENGTH_SHORT).show();
                        } else {
                            pendingRequest = true;
                            binding.chatRequest.setText(getString(R.string.request_pending));

                            Toast.makeText(getContext(), getString(R.string.request_sent), Toast.LENGTH_SHORT).show();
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
        });

        // SSE
        SseClient.getInstance().registerListener("message_created", MessageUserResponseDto.class, event -> {
            Log.d(TAG, "onCreateView: message_created");
            MessageUserResponseDto sseDto = event.getData();

            addMessage(sseDto);
        });

        SseClient.getInstance().registerListener("message_removed", MessageDeleteResponseDto.class, event -> {
            Log.d(TAG, "onCreateView: message_removed");
            MessageDeleteResponseDto sseDto = event.getData();

            removeMessage(sseDto);
        });

        return root;
    }

    private void populateChatInfo(UUID chatId) {
        NetworkManager.getInstance().getChat(chatId, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<ChatUserResponseDto> result) {
                ChatUserResponseDto responseDto = result.getData();

                ChatResponseDto chatResponseDto = responseDto.getChat();
                ChatRole role = responseDto.getRole();

                isPublic = chatResponseDto.isPublic();
                adapter.setRole(role);
                adapter.setUserId(responseDto.getUserId());
                containsUser = role != null;
                pendingRequest = responseDto.isPendingRequest();

                // Title component
                binding.title.setTitle("#" + chatResponseDto.getName());
                if (role != ChatRole.USER) {
                    binding.title.setAction(getString(R.string.settings_chat))
                            .setActionClickListener(v -> {
                                Bundle bundle = new Bundle();
                                bundle.putString("chatId", chatId.toString());

                                NavController navController = NavHostFragment.findNavController(requireParentFragment());
                                navController.navigate(R.id.action_navigation_chat_to_navigation_settings_chat, bundle);
                            });
                }

                if (containsUser) {
                    // user is in chat
                    binding.input.setVisibility(View.VISIBLE);
                    binding.chatRequest.setVisibility(View.GONE);
                } else {
                    binding.input.setVisibility(View.GONE);
                    binding.chatRequest.setVisibility(View.VISIBLE);

                    if (isPublic) {
                        binding.chatRequest.setText(getString(R.string.join));
                    } else {
                        if (pendingRequest) {
                            binding.chatRequest.setText(getString(R.string.request_pending));
                        } else {
                            binding.chatRequest.setText(getString(R.string.request));
                        }
                    }
                }

                if (isPublic || containsUser) retrieveMessages();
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

    private void postMessage(String content) {
        NetworkManager.getInstance().postMessage(chatId, content, new NetworkManager.Callback<MessageUserResponseDto>() {
            @Override
            public void onSuccess(ApiSuccess<MessageUserResponseDto> result) {
                MessageUserResponseDto responseDto = result.getData();

                // only see
                //addMessage(responseDto);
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

    private void retrieveMessages() {
        Log.d(TAG, "retrieveMessages: RETRIEVE");
        int limit = 20;

        isLoadingMessages = true;
        Date firsMessageDate = adapter.getFirstMessageDate();

        NetworkManager.getInstance().getMessages(chatId, firsMessageDate, limit, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<MessageUserResponseDto[]> result) {
                MessageUserResponseDto[] responseDto = result.getData();

                //adapter.setMessages(responseDto);
                // Prepend messages to adapter
                adapter.prependMessages(responseDto);

                isLoadingMessages = false;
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

    private void addMessage(MessageUserResponseDto responseDto) {
        adapter.addMessage(responseDto);

        recyclerView.scrollToPosition(adapter.getItemCount() - 1);
        recyclerView.post(recyclerView::invalidateItemDecorations);
    }

    private void removeMessage(MessageDeleteResponseDto responseDto) {
        adapter.removeMessage(responseDto);

        //recyclerView.scrollToPosition(adapter.getItemCount() - 1);
        recyclerView.post(recyclerView::invalidateItemDecorations);
    }

    private class FragmentLifecycleListener implements DefaultLifecycleObserver {

        @Override
        public void onStart(@NonNull LifecycleOwner owner) {
            // Fragment moved to foreground
            populateChatInfo(chatId);
            //if (isPublic || containsUser) retrieveMessages();
        }

        @Override
        public void onStop(@NonNull LifecycleOwner owner) {
            // Fragment moved to background
        }

    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}