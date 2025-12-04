package com.example.image_api;

import android.Manifest;
import android.app.Activity;
import android.app.ProgressDialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.appbar.MaterialToolbar;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UploadImageActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_URL = "extra_image_url";
    Button btnChoose, btnUpload;
    ImageView imagePreview;
    private Uri mUri;
    private ProgressDialog mProgressDialog;
    public static final int MY_REQUEST_CODE = 100;
    public static final String TAG = UploadImageActivity.class.getName();

    public static String[] storge_permissions = {
            android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
            android.Manifest.permission.READ_EXTERNAL_STORAGE
    };
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    public static String[] storge_permissions_33 = {
            android.Manifest.permission.READ_MEDIA_IMAGES,
            android.Manifest.permission.READ_MEDIA_AUDIO,
            android.Manifest.permission.READ_MEDIA_VIDEO
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_image);

        AnhXa();

        mProgressDialog = new ProgressDialog(UploadImageActivity.this);
        mProgressDialog.setMessage("Please wait upload...");

        btnChoose.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                CheckPermission();
            }
        });

        btnUpload.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mUri != null) {
                    UploadImage1();
                }
            }
        });

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
    }

    private void AnhXa() {
        btnChoose = findViewById(R.id.choose_file_button);
        btnUpload = findViewById(R.id.upload_images_button);
        imagePreview = findViewById(R.id.image_preview);
    }

    private ActivityResultLauncher<Intent> mActivityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                @Override
                public void onActivityResult(ActivityResult result) {
                    Log.e(TAG, "onActivityResult");
                    if (result.getResultCode() == Activity.RESULT_OK) {
                        Intent data = result.getData();
                        if (data == null) {
                            return;
                        }
                        Uri uri = data.getData();
                        mUri = uri;
                        try {
                            Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                            imagePreview.setImageBitmap(bitmap);
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
            });

    public String[] permissions() {
        String[] p;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            p = storge_permissions_33;
        } else {
            p = storge_permissions;
        }
        return p;
    }

    private void CheckPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            openGallery();
            return;
        }
        if (checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            requestPermissions(permissions(), MY_REQUEST_CODE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == MY_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                openGallery();
            }
        }
    }

    private void openGallery() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        mActivityResultLauncher.launch(Intent.createChooser(intent, "Select Picture"));
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (nameIndex != -1) {
                        result = cursor.getString(nameIndex);
                    }
                }
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result;
    }

    private void UploadImage1() {
        mProgressDialog.show();

        try {
            InputStream inputStream = getContentResolver().openInputStream(mUri);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int len;
            while ((len = inputStream.read(buffer)) > -1) {
                baos.write(buffer, 0, len);
            }
            byte[] imageBytes = baos.toByteArray();

            RequestBody requestBodyUsername = RequestBody.create(MediaType.parse("multipart/form-data"), "");
            RequestBody requestFile = RequestBody.create(MediaType.parse(getContentResolver().getType(mUri)), imageBytes);

            MultipartBody.Part partbodyavatar = MultipartBody.Part.createFormData(Const.MY_IMAGES, getFileName(mUri), requestFile);

            ServiceAPI.serviceapi.upload(requestBodyUsername, partbodyavatar).enqueue(new Callback<List<ImageUpload>>() {
                @Override
                public void onResponse(Call<List<ImageUpload>> call, Response<List<ImageUpload>> response) {
                    mProgressDialog.dismiss();
                    if (response.isSuccessful()) {
                        List<ImageUpload> imageUpload = response.body();
                        if (imageUpload != null && imageUpload.size() > 0) {
                            String newImageUrl = imageUpload.get(0).getAvatar();
                            Toast.makeText(UploadImageActivity.this, "Thành công", Toast.LENGTH_LONG).show();

                            Intent resultIntent = new Intent();
                            resultIntent.putExtra(EXTRA_IMAGE_URL, newImageUrl);
                            setResult(Activity.RESULT_OK, resultIntent);
                            finish();
                        } else {
                             Log.e(TAG, "Upload response body is empty or null.");
                            Toast.makeText(UploadImageActivity.this, "Thất bại: Dữ liệu trả về rỗng", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        try {
                            Log.e(TAG, "Upload failed. Code: " + response.code() + ", Message: " + response.errorBody().string());
                        } catch (IOException e) {
                            Log.e(TAG, "Error reading error body.", e);
                        }
                        Toast.makeText(UploadImageActivity.this, "Thất bại: " + response.code(), Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<List<ImageUpload>> call, Throwable t) {
                    mProgressDialog.dismiss();
                    Log.e(TAG, "Upload API call failed.", t);
                    Toast.makeText(UploadImageActivity.this, "Goi API thất bại", Toast.LENGTH_SHORT).show();
                }
            });

        } catch (IOException e) {
            e.printStackTrace();
            mProgressDialog.dismiss();
            Toast.makeText(this, "Không thể đọc file ảnh", Toast.LENGTH_SHORT).show();
        }
    }
}
