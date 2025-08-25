package dev.kratess.mychat.ui.chat;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.imageview.ShapeableImageView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.dto.MessageDeleteResponseDto;
import dev.kratess.mychat.dto.MessageUserResponseDto;
import dev.kratess.mychat.model.ChatRole;
import lombok.Setter;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private static final String TAG = MessageAdapter.class.getSimpleName();

    private Context context;
    private List<MessageUserResponseDto> messages;
    @Setter
    private ChatRole role;
    @Setter
    private int userId;

    public MessageAdapter(Context context) {
        this.context = context;
        this.messages = new ArrayList<>();
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        MessageUserResponseDto messageResponseDto = messages.get(position);

        // Set role
        ChatRole role = messageResponseDto.getRelation().getRole();
        if (role.equals(ChatRole.OWNER) || role.equals(ChatRole.ADMIN)) {
            holder.textRoleDash.setVisibility(View.VISIBLE);
            holder.textRole.setVisibility(View.VISIBLE);
            holder.textRole.setText(messageResponseDto.getRelation().getRole().toString());
            holder.textRole.setTextColor(context.getColor(R.color.red));
        } else {
            holder.textRoleDash.setVisibility(View.GONE);
            holder.textRole.setVisibility(View.GONE);
        }

        // Set propic
        UUID propic = messageResponseDto.getUser().getPropic();
        if (propic != null) {
            Glide.with(context)
                    .load(context.getString(R.string.base_url) + "/static/" + propic + ".png")
                    .into(holder.propic);
        } else {
            // Clear the old recycled image if there's no propic
            Glide.with(context).clear(holder.propic);
            holder.propic.setImageResource(R.drawable.default_gradient); // set default or placeholder
        }

        holder.textViewUsername.setText(messageResponseDto.getUser().getUsername());
        holder.textViewContent.setText(messageResponseDto.getMessage().getContent());

        // Set Date
        Date createdAt = messageResponseDto.getMessage().getCreatedAt();

        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM", Locale.getDefault());

        Calendar messageCal = Calendar.getInstance();
        messageCal.setTime(createdAt);

        Calendar todayCal = Calendar.getInstance();

        boolean isToday = messageCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR)
                && messageCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR);

        if (isToday) {
            holder.textDate.setText(timeFormat.format(createdAt));
        } else {
            holder.textDate.setText(dateFormat.format(createdAt));
        }

        // onHold
        holder.itemView.setOnLongClickListener(v -> {
            showPopupMenu(v, messageResponseDto);
            return true; // true means event consumed
        });
    }

    public Date getFirstMessageDate() {
        if (messages.isEmpty()) return null;
        return messages.get(0).getMessage().getCreatedAt();
    }

    public void prependMessages(MessageUserResponseDto[] newMessages) {
        Log.d("PRE", "prependMessages: PREPENED " + newMessages.length);
        List<MessageUserResponseDto> tempList = new ArrayList<>(Arrays.asList(newMessages));
        tempList.addAll(messages);
        messages.clear();
        messages.addAll(tempList);
        notifyItemRangeInserted(0, newMessages.length);
    }

    private void showPopupMenu(View view, MessageUserResponseDto message) {
        PopupMenu popup = new PopupMenu(context, view);
        popup.inflate(R.menu.message_actions_menu); // define this XML below

        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.action_copy) {
                copyToClipboard(message.getMessage().getContent());
                return true;
            } else if (itemId == R.id.action_forward) {
                forwardMessage(message.getMessage().getContent());
                return true;
            } else if (itemId == R.id.action_delete) {
                if (message.getUser().getId() == userId || !role.equals(ChatRole.USER)) {
                    NetworkManager.getInstance().deleteMessage(message.getMessage().getId(), new NetworkManager.Callback<>() {
                        @Override
                        public void onSuccess(ApiSuccess<MessageDeleteResponseDto> result) {
                            MessageDeleteResponseDto responseDto = result.getData();

                            Toast.makeText(context, context.getString(R.string.messaged_deleted), Toast.LENGTH_SHORT).show();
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
                } else {
                    Toast.makeText(context, context.getString(R.string.cannot_delete), Toast.LENGTH_SHORT).show();
                }
                return true;
            }
            return false;
        });

        popup.show();
    }

    private void copyToClipboard(String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText("Message Text", text);
        clipboard.setPrimaryClip(clip);
        Toast.makeText(context, context.getString(R.string.message_copied), Toast.LENGTH_SHORT).show();
    }

    private void forwardMessage(String text) {
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, text);
        sendIntent.setType("text/plain");

        Intent shareIntent = Intent.createChooser(sendIntent, context.getString(R.string.forward_via));
        context.startActivity(shareIntent);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setMessages(MessageUserResponseDto[] newMessages) {
        messages.clear();
        messages.addAll(new ArrayList<>(Arrays.asList(newMessages)));
        notifyDataSetChanged();
    }

    // Message can be already added so check
    public void addMessage(MessageUserResponseDto responseDto) {
        // Check for duplicate by ID
        for (MessageUserResponseDto message : messages) {
            if (message.getMessage().getId().equals(responseDto.getMessage().getId())) {
                return; // Message already exists, do not insert
            }
        }

        // Find the correct position based on createdAt
        int position = 0;
        for (; position < messages.size(); position++) {
            Date existingDate = messages.get(position).getMessage().getCreatedAt();
            if (responseDto.getMessage().getCreatedAt().before(existingDate)) {
                break;
            }
        }

        messages.add(position, responseDto);
        notifyItemInserted(position); // notify RecyclerView of insertion
    }

    public void removeMessage(MessageDeleteResponseDto responseDto) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getMessage().getId().equals(responseDto.getMessageId())) {
                messages.remove(i);
                notifyItemRemoved(i); // Notify RecyclerView
                return; // Exit after removing
            }
        }
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {

        ShapeableImageView propic;
        TextView textRoleDash;
        TextView textRole;
        TextView textViewUsername;
        TextView textViewContent;
        TextView textDate;

        MessageViewHolder(View itemView) {
            super(itemView);
            textRoleDash = itemView.findViewById(R.id.role_dash);
            textRole = itemView.findViewById(R.id.role);
            propic = itemView.findViewById(R.id.propic);
            textViewUsername = itemView.findViewById(R.id.username);
            textViewContent = itemView.findViewById(R.id.content);
            textDate = itemView.findViewById(R.id.date);
        }

    }

}