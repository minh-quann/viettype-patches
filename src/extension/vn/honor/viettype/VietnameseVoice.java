package vn.honor.viettype;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.os.Handler;
import android.speech.*;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputConnection;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * Vietnamese voice recognition through Android's installed recognition services.
 */
public final class VietnameseVoice {
    private static WeakReference<InputMethodService> current = new WeakReference<>(null);
    private static SpeechRecognizer recognizer;
    private static AlertDialog dialog;
    private static int generation;

    public static void attach(InputMethodService service) {
        cancel();
        current = new WeakReference<>(service);
    }

    public static void cancel() {
        generation++;
        SpeechRecognizer old = recognizer;
        recognizer = null;
        AlertDialog oldDialog = dialog;
        dialog = null;
        if (old != null) {
            try {
                old.cancel();
                old.destroy();
            } catch (Throwable ignored) {}
        }
        if (oldDialog != null) {
            try {
                oldDialog.dismiss();
            } catch (Throwable ignored) {}
        }
    }

    public static boolean start(Context ignored) {
        final InputMethodService service = current.get();
        if (service == null) return false;
        new Handler(service.getMainLooper()).post(() -> listen(service));
        return true;
    }

    private static void message(InputMethodService service, String text) {
        Toast.makeText(service, text, Toast.LENGTH_LONG).show();
    }

    public static Intent request() {
        Intent request = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        request.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        request.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        request.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        request.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        request.putExtra("android.speech.extra.DICTATION_MODE", true);
        return request;
    }

    private static SpeechRecognizer createRecognizer(Context context) {
        try {
            PackageManager pm = context.getPackageManager();
            List<ResolveInfo> services = pm.queryIntentServices(new Intent(RecognitionService.SERVICE_INTERFACE), 0);
            ComponentName best = null;
            if (services != null) {
                for (ResolveInfo ri : services) {
                    ServiceInfo si = ri.serviceInfo;
                    if (si == null) continue;
                    String pkg = si.packageName;
                    if (pkg.contains("googlequicksearchbox") || pkg.contains("speechservices")) {
                        best = new ComponentName(pkg, si.name);
                        break;
                    }
                }
            }
            if (best != null) {
                try {
                    return SpeechRecognizer.createSpeechRecognizer(context, best);
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return SpeechRecognizer.createSpeechRecognizer(context);
    }

    private static void listen(final InputMethodService service) {
        cancel();
        if (service.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            try {
                Intent permIntent = new Intent(service, VoicePermissionActivity.class);
                permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                service.startActivity(permIntent);
            } catch (Throwable t) {
                message(service, "Vào Cài đặt ứng dụng và cấp quyền Micro cho BuWin Keyboard.");
            }
            return;
        }

        if (!SpeechRecognizer.isRecognitionAvailable(service)) {
            message(service, "Thiết bị chưa có dịch vụ giọng nói hỗ trợ tiếng Việt (Google Speech Services).");
            return;
        }

        final InputConnection input = service.getCurrentInputConnection();
        if (input == null) return;
        final int session = generation;

        try {
            recognizer = createRecognizer(service);
            dialog = new AlertDialog.Builder(PopupSkin.context(service.getWindow().getWindow().getDecorView()))
                .setTitle("Nhập giọng nói tiếng Việt")
                .setMessage("Đang kết nối micro…")
                .setPositiveButton("Xong", (d, w) -> {
                    if (recognizer != null) {
                        try {
                            recognizer.stopListening();
                        } catch (Throwable ignored) {}
                    }
                })
                .setNegativeButton("Hủy", (d, w) -> cancel())
                .create();

            Window window = dialog.getWindow();
            if (window != null) {
                window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG);
                WindowManager.LayoutParams attributes = window.getAttributes();
                attributes.token = service.getWindow().getWindow().getDecorView().getWindowToken();
                window.setAttributes(attributes);
                window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            }
            dialog.setOnCancelListener(d -> cancel());
            dialog.show();

            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) {
                    if (dialog != null && session == generation) {
                        dialog.setMessage("Mời bạn nói tiếng Việt…");
                    }
                }

                public void onBeginningOfSpeech() {
                    if (dialog != null && session == generation) {
                        dialog.setMessage("Đang lắng nghe…");
                    }
                }

                public void onRmsChanged(float value) {}
                public void onBufferReceived(byte[] data) {}

                public void onEndOfSpeech() {
                    if (dialog != null && session == generation) {
                        dialog.setMessage("Đang nhận dạng…");
                    }
                }

                public void onPartialResults(Bundle results) {
                    if (session != generation || dialog == null || results == null) return;
                    ArrayList<String> lines = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (lines != null && !lines.isEmpty()) {
                        String partial = lines.get(0);
                        if (partial != null && !partial.isEmpty()) {
                            dialog.setMessage(partial);
                        }
                    }
                }

                public void onResults(Bundle results) {
                    if (session != generation) return;
                    if (results != null) {
                        ArrayList<String> lines = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (current.get() == service && lines != null && !lines.isEmpty()) {
                            String text = lines.get(0);
                            if (text != null && !text.isEmpty()) {
                                if (Vietnamese.active()) {
                                    Vietnamese.commitVoice(input, text);
                                } else {
                                    input.commitText(text, 1);
                                }
                            }
                        }
                    }
                    cancel();
                }

                public void onError(int code) {
                    if (session != generation) return;
                    String text;
                    switch (code) {
                        case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:
                        case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:
                            text = "Dịch vụ nhận dạng chưa có tiếng Việt. Cài đặt hoặc cập nhật Google Speech Services.";
                            break;
                        case SpeechRecognizer.ERROR_NETWORK:
                        case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                            text = "Không kết nối được dịch vụ giọng nói. Kiểm tra mạng rồi thử lại.";
                            break;
                        case SpeechRecognizer.ERROR_NO_MATCH:
                        case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                            text = "Chưa nghe rõ giọng nói. Chạm micro và nói lại nhé.";
                            break;
                        default:
                            text = "Không nhận dạng được giọng nói (mã " + code + ").";
                            break;
                    }
                    cancel();
                    message(service, text);
                }

                public void onEvent(int type, Bundle b) {}
            });

            recognizer.startListening(request());
        } catch (Throwable e) {
            cancel();
            message(service, "Không mở được nhận dạng tiếng Việt. Kiểm tra dịch vụ giọng nói của máy.");
            android.util.Log.e("VietType", "Vietnamese speech failed", e);
        }
    }
}
