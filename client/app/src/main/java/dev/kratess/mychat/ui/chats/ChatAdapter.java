package dev.kratess.mychat.ui.chats;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.dto.ChatPreviewResponseDto;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.RequestViewHolder> {

    private static final String TAG = ChatAdapter.class.getSimpleName();

    private List<ChatPreviewResponseDto> requests;
    private Fragment fragment;

    public ChatAdapter(Fragment fragment) {
        this.requests = new ArrayList<>();
        this.fragment = fragment;
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        ChatPreviewResponseDto dto = requests.get(position);

        holder.textViewName.setText(dto.getName());
        Log.d("DEBUG", "onBindViewHolder: " + dto.getName() + " - " + dto.getMessageCount());
        if (dto.getMessageCount() == -1) {
            holder.textViewNumber.setVisibility(View.GONE);
        } else {
            holder.textViewNumber.setVisibility(View.VISIBLE);
            holder.textViewNumber.setText(String.valueOf(dto.getMessageCount()));
        }

        // onClick
        holder.itemView.setOnClickListener(v -> {
            Bundle bundle = new Bundle();
            bundle.putString("chatId", dto.getId().toString());

            NavController navController = NavHostFragment.findNavController(this.fragment);
            navController.navigate(R.id.chat_graph, bundle);
        });

        // onHold
        holder.itemView.setOnLongClickListener(v -> {
            showPopupMenu(v, dto);
            return true; // true means event consumed
        });
    }

    private void showPopupMenu(View view, ChatPreviewResponseDto dto) {
        PopupMenu popup = new PopupMenu(view.getContext(), view);
        popup.inflate(R.menu.chat_actions_menu); // define this XML below

        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.action_delete) {
                NetworkManager.getInstance().deleteChat(dto.getId(), new NetworkManager.Callback<>() {
                    @Override
                    public void onSuccess(ApiSuccess<Object> result) {
                        removeChatById(dto.getId());

                        Toast.makeText(view.getContext(), view.getContext().getString(R.string.chat_deleted), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFail(ApiFail result) {
                        Toast.makeText(view.getContext(), result.getFirstErrorMessage(), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(ApiError result) {
                        Toast.makeText(view.getContext(), result.getMessage(), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onException(Exception ex) {
                        Toast.makeText(view.getContext(), view.getContext().getString(R.string.unexpected_error), Toast.LENGTH_SHORT).show();
                        Log.e(TAG, ex.getMessage(), ex);
                    }
                });

                return true;
            }
            return false;
        });

        popup.show();
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setChats(ChatPreviewResponseDto[] newRequests) {
        requests.clear();
        requests.addAll(new ArrayList<>(Arrays.asList(newRequests)));
        notifyDataSetChanged();
    }

    public void removeChatById(UUID chatId) {
        for (int i = 0; i < requests.size(); i++) {
            if (requests.get(i).getId().equals(chatId)) {
                requests.remove(i);
                notifyItemRemoved(i);
                break;
            }
        }
    }

    static class RequestViewHolder extends RecyclerView.ViewHolder {

        TextView textViewName;
        TextView textViewNumber;

        RequestViewHolder(View itemView) {
            super(itemView);
            textViewName = itemView.findViewById(R.id.chat_name);
            textViewNumber = itemView.findViewById(R.id.chat_number);
        }

    }

}