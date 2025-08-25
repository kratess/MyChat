package dev.kratess.mychat.ui.settingschat;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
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
import dev.kratess.mychat.dto.RequestChatResponseDto;

public class RequestAdapter extends RecyclerView.Adapter<RequestAdapter.RequestViewHolder> {

    private static final String TAG = RequestAdapter.class.getSimpleName();

    private Context context;
    private UUID chatId;
    private List<RequestChatResponseDto> requests;

    public RequestAdapter(Context context, UUID chatId) {
        this.context = context;
        this.chatId = chatId;
        this.requests = new ArrayList<>();

        retrieveRequests(this.chatId);
    }

    @NonNull
    @Override
    public RequestViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_request, parent, false);
        return new RequestViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RequestViewHolder holder, int position) {
        RequestChatResponseDto dto = requests.get(position);

        // Set username
        holder.textViewUsername.setText(dto.getUsername());

        holder.textViewReject.setOnClickListener(v -> reject(dto.getChatId(), dto.getUserId()));
        holder.textViewAccept.setOnClickListener(v -> accept(dto.getChatId(), dto.getUserId()));
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setRequests(RequestChatResponseDto[] newRequests) {
        requests.clear();
        requests.addAll(new ArrayList<>(Arrays.asList(newRequests)));
        notifyDataSetChanged();
    }

    public void removeRequest(UUID chatId, int userId) {
        for (int i = 0; i < requests.size(); i++) {
            if (requests.get(i).getChatId().equals(chatId) && requests.get(i).getUserId() == userId) {
                requests.remove(i);
                notifyItemRemoved(i); // Notify RecyclerView
                return; // Exit after removing
            }
        }
    }

    private void retrieveRequests(UUID chatId) {
        int limit = 10;

        NetworkManager.getInstance().getRequests(chatId, null, limit, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<RequestChatResponseDto[]> result) {
                RequestChatResponseDto[] responseDto = result.getData();

                setRequests(responseDto);
            }

            @Override
            public void onFail(ApiFail result) {
                Toast.makeText(context, result.getFirstErrorMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(ApiError result) {
                Toast.makeText(context, result.getMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onException(Exception ex) {
                Toast.makeText(context, context.getString(R.string.unexpected_error), Toast.LENGTH_SHORT).show();
                Log.e(TAG, ex.getMessage(), ex);
            }
        });
    }

    private void reject(UUID chatId, int userId) {
        NetworkManager.getInstance().rejectRequest(chatId, userId, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<Object> result) {
                removeRequest(chatId, userId);

                Toast.makeText(context, context.getString(R.string.request_rejected), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFail(ApiFail result) {
                Toast.makeText(context, result.getFirstErrorMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(ApiError result) {
                Toast.makeText(context, result.getMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onException(Exception ex) {
                Toast.makeText(context, context.getString(R.string.unexpected_error), Toast.LENGTH_SHORT).show();
                Log.e(TAG, ex.getMessage(), ex);
            }
        });
    }

    private void accept(UUID chatId, int userId) {
        NetworkManager.getInstance().acceptRequest(chatId, userId, new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<Object> result) {
                removeRequest(chatId, userId);

                Toast.makeText(context, context.getString(R.string.request_accepted), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFail(ApiFail result) {
                Toast.makeText(context, result.getFirstErrorMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(ApiError result) {
                Toast.makeText(context, result.getMessage(), Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onException(Exception ex) {
                Toast.makeText(context, context.getString(R.string.unexpected_error), Toast.LENGTH_SHORT).show();
                Log.e(TAG, ex.getMessage(), ex);
            }
        });
    }

    static class RequestViewHolder extends RecyclerView.ViewHolder {

        TextView textViewUsername;
        TextView textViewAccept;
        TextView textViewReject;

        RequestViewHolder(View itemView) {
            super(itemView);
            textViewUsername = itemView.findViewById(R.id.username);
            textViewAccept = itemView.findViewById(R.id.accept);
            textViewReject = itemView.findViewById(R.id.reject);
        }

    }

}