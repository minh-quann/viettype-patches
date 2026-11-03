package vn.honor.viettype;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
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

/** Vietnamese recognition through Android's installed recognition service. */
public final class VietnameseVoice {
    private static WeakReference<InputMethodService> current = new WeakReference<>(null);
    private static SpeechRecognizer recognizer;
    private static AlertDialog dialog;
    private static int generation;
    public static void attach(InputMethodService service) { cancel(); current = new WeakReference<>(service); }
    public static void cancel() {
        generation++;
        SpeechRecognizer old = recognizer; recognizer = null;
        AlertDialog oldDialog = dialog; dialog = null;
        if (old != null) { old.cancel(); old.destroy(); }
        if (oldDialog != null) oldDialog.dismiss();
    }
    public static boolean start(Context ignored) {
        final InputMethodService service = current.get();
        if (service == null || !Vietnamese.active()) return false;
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
        return request;
    }
    private static void listen(final InputMethodService service) {
        cancel();
        if (service.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            message(service, "Cho phép BuWin Keyboard dùng micro trong Cài đặt ứng dụng."); return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(service)) {
            message(service, "Máy chưa có dịch vụ nhận giọng nói hỗ trợ tiếng Việt."); return;
        }
        final InputConnection input = service.getCurrentInputConnection();
        if (input == null || !Vietnamese.active()) return;
        final int session = generation;
        try {
            recognizer = SpeechRecognizer.createSpeechRecognizer(service);
            dialog = new AlertDialog.Builder(PopupSkin.context(service.getWindow().getWindow().getDecorView()))
                .setTitle("Nhập giọng nói tiếng Việt")
                .setMessage("Đang kết nối micro…")
                .setPositiveButton("Xong", (d, w) -> { if (recognizer != null) recognizer.stopListening(); })
                .setNegativeButton("Hủy", (d, w) -> cancel()).create();
            Window window = dialog.getWindow();
            window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG);
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.token = service.getWindow().getWindow().getDecorView().getWindowToken();
            window.setAttributes(attributes);
            window.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            dialog.setOnCancelListener(d -> cancel());
            dialog.show();
            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) { if (dialog != null) dialog.setMessage("Mời bạn nói tiếng Việt…"); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float value) {}
                public void onBufferReceived(byte[] data) {}
                public void onEndOfSpeech() { if (dialog != null) dialog.setMessage("Đang nhận dạng…"); }
                public void onPartialResults(Bundle results) {
                    ArrayList<String> lines = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (session == generation && dialog != null && lines != null && !lines.isEmpty()) dialog.setMessage(lines.get(0));
                }
                public void onResults(Bundle results) {
                    if (session != generation) return;
                    ArrayList<String> lines = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    // Input-session changes cancel recognition before any result
                    // can be inserted into another app or a password field.
                    if (current.get() == service && Vietnamese.active() && lines != null && !lines.isEmpty())
                        Vietnamese.commitVoice(input, lines.get(0));
                    cancel();
                }
                public void onError(int code) {
                    if (session != generation) return;
                    String text;
                    switch (code) {
                        case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED:
                        case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE:
                            text = "Dịch vụ nhận dạng chưa có tiếng Việt. Bật hoặc tải tiếng Việt trong dịch vụ giọng nói của máy."; break;
                        case SpeechRecognizer.ERROR_NETWORK:
                        case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                            text = "Không kết nối được dịch vụ giọng nói. Kiểm tra mạng rồi thử lại."; break;
                        case SpeechRecognizer.ERROR_NO_MATCH:
                        case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                            text = "Chưa nghe rõ. Chạm micro và nói lại nhé."; break;
                        default: text = "Không nhận dạng được giọng nói (mã " + code + ").";
                    }
                    cancel(); message(service, text);
                }
                public void onEvent(int type, Bundle b) {}
            });
            recognizer.startListening(request());
        } catch (RuntimeException e) {
            cancel(); message(service, "Không mở được nhận dạng tiếng Việt. Kiểm tra dịch vụ giọng nói của máy.");
            android.util.Log.e("VietType", "Vietnamese speech failed", e);
        }
    }
}
