package com.br.facecard;

import static androidx.core.content.SharedPreferencesKt.edit;

import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.camera.core.Camera;
import android.os.Bundle;
import android.os.Handler;
import android.text.TextUtils;
import android.widget.Toast;
import android.Manifest;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.br.facecard.Helpers.ImageHelper;
import com.br.facecard.models.MacucoAuthRequest;
import com.br.facecard.models.MacucoAuthResponse;
import com.br.facecard.models.MacucoMatchResponse;
import com.br.facecard.request.ApiPostRequest;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.gson.Gson;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;

import okhttp3.Headers;


public class CaptureImageActivity extends AppCompatActivity {

    interface TokenListener {
        void onToken(String token);
        void onError(Exception e);
    }

    //CameraX, deve ser refeito usando o recurso do CieloLIO
    private ProcessCameraProvider cameraProvider;
    private int retryCount = 0;
    private static final int MAX_RETRIES = 3;
    private PreviewView previewView;
    private ImageCapture imageCapture;
    private Executor executor;
    private static final int REQUEST_CODE_PERMISSIONS = 10;
    private final String[] REQUIRED_PERMISSIONS = new String[]{Manifest.permission.CAMERA};
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_capture_image);
        previewView = findViewById(R.id.previewView);
        executor = ContextCompat.getMainExecutor(this);
        progressDialog = new ProgressDialog(this);

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS);
        }
    }

    private void takePhotoWhenReady() {
        if(retryCount == MAX_RETRIES){
            clearCamera();
            startMainActivity();
            return;
        }

        if (imageCapture != null) {
            retryCount++;
            Toast.makeText(this, "A foto será tirada em 5 segundos!", Toast.LENGTH_SHORT).show();
            new Handler().postDelayed(this::takePhoto, 5000);
        } else {
            new Handler().postDelayed(this::takePhotoWhenReady, 100);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(this);

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();
                cameraProvider.unbindAll();

                Preview preview = new Preview.Builder().build();
                imageCapture = new ImageCapture.Builder().build();

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(CameraSelector.LENS_FACING_FRONT) // câmera frontal
                        .build();

                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                cameraProvider.unbindAll();
                Camera camera = (Camera) cameraProvider.bindToLifecycle(
                        this, cameraSelector, preview, imageCapture
                );

                takePhotoWhenReady();
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, executor);
    }

    private void takePhoto() {
        if (imageCapture == null) return;

        imageCapture.takePicture(ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageCapturedCallback() {
                    @Override
                    public void onCaptureSuccess(@NonNull ImageProxy imageProxy) {
                        analyzePhoto(imageProxy);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Toast.makeText(CaptureImageActivity.this, "Erro ao capturar foto", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void sendPhoto(String token, String image){
        sendProgressMessage("Enviando Foto...");
        ApiPostRequest<MacucoMatchResponse> macucoMatchResponseApiPostRequest = new ApiPostRequest<>();
        macucoMatchResponseApiPostRequest.post(getString(R.string.macuco_match),
                new Headers.Builder().add("Authorization", "Bearer Token " + token).build(),
                image,
                MacucoMatchResponse.class,
                new ApiPostRequest.ApiListener<MacucoMatchResponse>() {
                    @Override
                    public void onSuccess(MacucoMatchResponse responseObject, String rawJson) {
                        runOnUiThread(() -> {
                            try{
                                if(responseObject == null) {
                                    progressDialog.setMessage("Resposta inválida da API");
                                    toResultModeDialog();
                                    return;
                                }

                                if(responseObject.getStatusCode() != 200 || responseObject.getErrors() != null){
                                    sendProgressMessage(TextUtils.join("\n", responseObject.getErrors()));
                                    return;
                                }
                                clearCamera();
                                if(progressDialog.isShowing()) {
                                    progressDialog.dismiss();
                                }
                                startResultActivity(responseObject);
                            } catch (Exception e) {
                                e.printStackTrace();
                                progressDialog.setMessage("Erro ao processar resposta da API");
                                toResultModeDialog();
                            }
                        });

                    }

                    @Override
                    public void onError(Exception e){
                        e.printStackTrace();
                        runOnUiThread(() -> {
                            sendProgressMessage(e.getMessage());
                        });
                    }
                });
    }

    private void toResultModeDialog(){
        progressDialog.resultMode(new ProgressDialog.ActionListener() {
            @Override
            public void onClick() {
                startMainActivity();
            }
        });
    }

    private void startResultActivity(MacucoMatchResponse response){
        Intent intent = new Intent(CaptureImageActivity.this, ResultActivity.class);
        Bundle bundle = new Bundle();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        bundle.putString("card", response.getMensagem());
        bundle.putString("name", "Fulano De Tal");
        bundle.putString("value", "199,00");
        bundle.putString("date", "26/09/2025 02:41:00");
        intent.putExtras(bundle);
        startActivity(intent);
    }

    private void startMainActivity(){
        Intent intent = new Intent(CaptureImageActivity.this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void getToken(TokenListener listener){
        sendProgressMessage("Carregando Token...");
        if(ApiPostRequest.isTokenValid(this)){
            String token = (new Gson().fromJson(
                    getSharedPreferences(getString(R.string.pref_key), MODE_PRIVATE).getString(getString(R.string.pref_api_token), ""),
                    MacucoAuthResponse.class
            )).getToken();
            listener.onToken(token);
            return;
        }

        ApiPostRequest<MacucoAuthResponse> macucoAuthResponse = new ApiPostRequest<>();
        MacucoAuthRequest requestBody = new MacucoAuthRequest(
                getString(R.string.macucp_api_user),
                getString(R.string.macuco_api_password),
                getString(R.string.macuco_api_key));
        macucoAuthResponse.post(getString(R.string.macuco_auth), requestBody, MacucoAuthResponse.class,
                new ApiPostRequest.ApiListener<MacucoAuthResponse>() {
                @Override
                public void onSuccess(MacucoAuthResponse responseObject, String rawJson) {
                    runOnUiThread(() -> {
                        getSharedPreferences(getString(R.string.pref_key), MODE_PRIVATE)
                                .edit()
                                .putString("pref_api_token", rawJson)
                                .apply();
                    });

                    listener.onToken(responseObject.getToken());
                }

                @Override
                public void onError(Exception e) {
                    listener.onError(e);
                }
        });
    }

    private void callApi(ImageProxy imageProxy) {
        try {
           getToken(new TokenListener() {
                @Override
                public void onToken(String token) {
                    String imageBase64 = new ImageHelper().imageProxyToBase64(imageProxy);
                    sendPhoto(token, imageBase64);
                    imageProxy.close();
                }

                @Override
                public void onError(Exception e) {
                    runOnUiThread(() -> progressDialog.setMessage(e.getMessage()));
                    imageProxy.close();
                }
            });

        }catch (Exception e){
            e.printStackTrace();
            sendProgressMessage(e.getMessage());
        }
    }

    private void sendProgressMessage(String message){
            if (!isFinishing() && !isDestroyed()) {
                progressDialog.setMessage(message);
            }
        }

    private void analyzePhoto(ImageProxy imageProxy) {
        @SuppressWarnings("UnsafeOptInUsageError")
        InputImage image = InputImage.fromMediaImage(imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees());

        FaceDetectorOptions options =
                new FaceDetectorOptions.Builder()
                        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                        .build();

        FaceDetector detector = FaceDetection.getClient(options);

        detector.process(image)
                .addOnSuccessListener(faces -> {
                    if (faces.size() > 0) {
                        runOnUiThread(() -> progressDialog.show("Aguarde..."));
                        clearCamera();
                        callApi(imageProxy);
                    }else{
                        if(progressDialog.isShowing()) {
                            progressDialog.dismiss();
                        }
                        imageProxy.close();
                        Toast.makeText(this, "❌ Nenhum rosto detectado!", Toast.LENGTH_SHORT).show();
                        takePhotoWhenReady();
                    }
                })
                .addOnFailureListener(e -> {
                    callApi(imageProxy);
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        clearCamera();
    }

    private void clearCamera(){
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
            cameraProvider = null;
        }
    }

    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Permissões não concedidas", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
}