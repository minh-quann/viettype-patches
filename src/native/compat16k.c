#include <dlfcn.h>
#include <stdbool.h>
#include <android/log.h>
#include <jni.h>

#define TAG "BuWin16KbCompat"

static void enable_16kb_compat(void) {
    void (*set_compat)(bool) = (void(*)(bool)) dlsym(RTLD_DEFAULT, "__loader_android_set_16kb_appcompat_mode");
    if (!set_compat) {
        void* handle = dlopen("libc.so", RTLD_NOW);
        if (handle) {
            set_compat = (void(*)(bool)) dlsym(handle, "__loader_android_set_16kb_appcompat_mode");
        }
    }
    if (set_compat) {
        set_compat(true);
        __android_log_print(ANDROID_LOG_INFO, TAG, "Successfully enabled 16KB app compat mode!");
    } else {
        __android_log_print(ANDROID_LOG_INFO, TAG, "__loader_android_set_16kb_appcompat_mode not available (non-16KB or older Android)");
    }
}

__attribute__((constructor))
static void on_library_load(void) {
    enable_16kb_compat();
}

JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void* reserved) {
    enable_16kb_compat();
    return JNI_VERSION_1_6;
}
