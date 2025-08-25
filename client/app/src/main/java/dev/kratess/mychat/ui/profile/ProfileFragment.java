package dev.kratess.mychat.ui.profile;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

import dev.kratess.mychat.AuthActivity;
import dev.kratess.mychat.NetworkManager;
import dev.kratess.mychat.R;
import dev.kratess.mychat.api.ApiError;
import dev.kratess.mychat.api.ApiFail;
import dev.kratess.mychat.api.ApiSuccess;
import dev.kratess.mychat.databinding.FragmentProfileBinding;
import dev.kratess.mychat.dto.UserResponseDto;

public class ProfileFragment extends Fragment {

    private static final String TAG = ProfileFragment.class.getSimpleName();
    private FragmentProfileBinding binding;
    private Uri cameraImageUri;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Title component
        binding.title.setTitle(getString(R.string.title_profile));

        // Get me
        NetworkManager.getInstance().getMe(new NetworkManager.Callback<>() {
            @Override
            public void onSuccess(ApiSuccess<UserResponseDto> result) {
                // Save JWT and user
                UserResponseDto dto = result.getData();

                Log.d(TAG, "onSuccess: " + dto);

                updatePropic(dto.getPropic());
                updateDeletePropicButton(dto.getPropic() != null);
                updateUsernameInput(dto.getUsername());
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
    public void onStart() {
        super.onStart();

        // Change propic
        binding.propicChange.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                    == PackageManager.PERMISSION_GRANTED) {
                openChooserWithCamera();
            } else {
                requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        // Delete propic
        binding.propicDelete.setOnClickListener(v -> {
            NetworkManager.getInstance().deletePropic(new NetworkManager.Callback<>() {
                @Override
                public void onSuccess(ApiSuccess<UserResponseDto> result) {
                    updatePropic(null);

                    Toast.makeText(getContext(), getString(R.string.propic_deleted), Toast.LENGTH_SHORT).show();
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

        // Change username
        binding.usernameChange.setOnClickListener(v -> {
            String username = binding.inputUsername.getText().toString();

            // Username check
            if (username.isBlank()) {
                Toast.makeText(getContext(), "username " + getString(R.string.not_blank), Toast.LENGTH_SHORT).show();
                return;
            }

            if (username.length() < 4 || username.length() > 32) {
                Toast.makeText(getContext(), "username " + getString(R.string.between_4_32), Toast.LENGTH_SHORT).show();
                return;
            }

            // Call NetworkManager
            NetworkManager.getInstance().changeUsername(username, new NetworkManager.Callback<>() {
                @Override
                public void onSuccess(ApiSuccess<UserResponseDto> result) {
                    updateUsernameInput(result.getData().getUsername());

                    Toast.makeText(requireContext(), getString(R.string.username_changed), Toast.LENGTH_SHORT).show();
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

        // Sign out
        binding.signOut.setOnClickListener(v -> {
            if (NetworkManager.getInstance().getToken() == null) {
                signOutUser();
                return;
            }

            // Call NetworkManager
            NetworkManager.getInstance().signOut(new NetworkManager.Callback<>() {
                @Override
                public void onSuccess(ApiSuccess<Object> result) {
                    signOutUser();
                }

                @Override
                public void onFail(ApiFail result) {
                    Toast.makeText(getContext(), result.getFirstErrorMessage(), Toast.LENGTH_SHORT).show();
                }

                @Override
                public void onError(ApiError result) {
                    signOutUser();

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

    private void signOutUser() {
        // Clear prefs
        SharedPreferences prefs = requireContext().getSharedPreferences("app_auth", Context.MODE_PRIVATE);
        prefs.edit().clear().apply();

        Toast.makeText(requireContext(), getString(R.string.signed_out), Toast.LENGTH_SHORT).show();

        // Navigate to MainActivity and finish auth activity
        Intent intent = new Intent(getActivity(), AuthActivity.class);
        startActivity(intent);
        requireActivity().finish();
    }

    private void updatePropic(UUID propic) {
        if (propic != null) {
            Glide.with(requireContext())
                    .load(getString(R.string.base_url) + "/static/" + propic + ".png")
                    .into(binding.propic);
        } else {
            binding.propic.setImageDrawable(ContextCompat.getDrawable(requireContext(), R.drawable.default_gradient));
        }

        updateDeletePropicButton(propic != null);
    }

    private void updateDeletePropicButton(boolean hasPropic) {
        if (hasPropic) {
            binding.propicDelete.setEnabled(true);
            binding.propicDelete.setAlpha(1f);
        } else {
            binding.propicDelete.setEnabled(false);
            binding.propicDelete.setAlpha(0.5f);
        }
    }

    private void updateUsernameInput(@NotNull String username) {
        EditText inputUsername = binding.inputUsername;
        inputUsername.setText(username);
    }

    // Opens chooser with gallery + camera
    private void openChooserWithCamera() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK);
        galleryIntent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");

        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        cameraImageUri = createImageUri();
        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri);

        Intent chooser = Intent.createChooser(galleryIntent, "Select or Take a Picture");
        chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cameraIntent});

        imagePickerLauncher.launch(chooser);
    }

    // Opens gallery only picker
    private void openGalleryOnly() {
        Intent galleryIntent = new Intent(Intent.ACTION_PICK);
        galleryIntent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
        imagePickerLauncher.launch(galleryIntent);
    }

    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    openChooserWithCamera();
                } else {
                    openGalleryOnly();
                }
            });

    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    Uri imageUri = null;

                    if (result.getData() != null && result.getData().getData() != null) {
                        // From gallery
                        imageUri = result.getData().getData();
                    } else if (cameraImageUri != null) {
                        // From camera
                        imageUri = cameraImageUri;
                    }

                    if (imageUri != null) {
                        try {
                            // Get real file path from Uri or save temp file and get path
                            File file = uriToFile(imageUri);
                            Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath());
                            Bitmap rotatedBitmap = rotateBitmapIfRequired(bitmap, file.getAbsolutePath());

                            File rotatedFile = saveBitmapToFile(rotatedBitmap, file);

                            // Call NetworkManager
                            NetworkManager.getInstance().changePropic(rotatedFile, new NetworkManager.Callback<>() {
                                @Override
                                public void onSuccess(ApiSuccess<UserResponseDto> result) {
                                    UserResponseDto responseDto = result.getData();

                                    updatePropic(responseDto.getPropic());

                                    Toast.makeText(getContext(), getString(R.string.propic_changed), Toast.LENGTH_SHORT).show();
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
                        } catch (IOException ex) {
                            Toast.makeText(getContext(), getString(R.string.unexpected_error), Toast.LENGTH_SHORT).show();
                            Log.e(TAG, ex.getMessage(), ex);
                        }
                    }
                }
            });

    private File uriToFile(Uri uri) throws IOException {
        InputStream inputStream = requireContext().getContentResolver().openInputStream(uri);
        File file = new File(requireContext().getCacheDir(), "propic_" + System.currentTimeMillis() + ".jpg");
        try (OutputStream outputStream = new FileOutputStream(file)) {
            byte[] buffer = new byte[1024];
            int length;
            while (true) {
                assert inputStream != null;
                if (!((length = inputStream.read(buffer)) > 0)) break;
                outputStream.write(buffer, 0, length);
            }
            outputStream.flush();
        }
        inputStream.close();
        return file;
    }

    private Uri createImageUri() {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "propic_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        return requireContext().getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
    }

    private int getExifOrientation(String imagePath) throws IOException {
        ExifInterface exif = new ExifInterface(imagePath);
        return exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
    }

    private Bitmap rotateBitmapIfRequired(Bitmap bitmap, String imagePath) throws IOException {
        int orientation = getExifOrientation(imagePath);

        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90:
                matrix.postRotate(90);
                break;
            case ExifInterface.ORIENTATION_ROTATE_180:
                matrix.postRotate(180);
                break;
            case ExifInterface.ORIENTATION_ROTATE_270:
                matrix.postRotate(270);
                break;
            default:
                return bitmap;
        }

        Bitmap rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        bitmap.recycle(); // free the old bitmap
        return rotatedBitmap;
    }

    private File saveBitmapToFile(Bitmap bitmap, File originalFile) throws IOException {
        // Create a new temp file or overwrite the original
        File rotatedFile = new File(originalFile.getParent(), "rotated_" + originalFile.getName());

        try (FileOutputStream out = new FileOutputStream(rotatedFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            out.flush();
        }
        return rotatedFile;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

}