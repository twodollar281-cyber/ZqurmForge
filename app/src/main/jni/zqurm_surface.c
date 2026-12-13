#include <jni.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <android/log.h>
#include <pthread.h>
#include <stdint.h>
#include <stdlib.h>

#include "zqurm_surface.h"

#define LOG_TAG "ZqurmForge-Surface"
#define TOUCH_QUEUE_CAPACITY 256
#define KEY_QUEUE_CAPACITY 128

static pthread_mutex_t surface_mutex = PTHREAD_MUTEX_INITIALIZER;
static ANativeWindow *current_window = NULL;
static int32_t surface_width = 0;
static int32_t surface_height = 0;

static pthread_mutex_t input_mutex = PTHREAD_MUTEX_INITIALIZER;
static ZqurmTouchEvent touch_queue[TOUCH_QUEUE_CAPACITY];
static uint32_t touch_head = 0;
static uint32_t touch_tail = 0;

static pthread_mutex_t key_mutex = PTHREAD_MUTEX_INITIALIZER;
static ZqurmKeyEvent key_queue[KEY_QUEUE_CAPACITY];
static uint32_t key_head = 0;
static uint32_t key_tail = 0;

static void push_touch(int32_t action, int32_t pointer_id, float x, float y, int64_t time_ms) {
    pthread_mutex_lock(&input_mutex);
    uint32_t next = (touch_head + 1U) % TOUCH_QUEUE_CAPACITY;
    if (next == touch_tail) {
        touch_tail = (touch_tail + 1U) % TOUCH_QUEUE_CAPACITY;
    }
    touch_queue[touch_head] = (ZqurmTouchEvent){action, pointer_id, x, y, time_ms};
    touch_head = next;
    pthread_mutex_unlock(&input_mutex);
}

static void push_key(int32_t action, int32_t key_code, int32_t unicode,
                      int32_t meta_state, int64_t time_ms) {
    pthread_mutex_lock(&key_mutex);
    uint32_t next = (key_head + 1U) % KEY_QUEUE_CAPACITY;
    if (next == key_tail) key_tail = (key_tail + 1U) % KEY_QUEUE_CAPACITY;
    key_queue[key_head] = (ZqurmKeyEvent){action, key_code, unicode, meta_state, time_ms};
    key_head = next;
    pthread_mutex_unlock(&key_mutex);
}

ANativeWindow *zqurm_surface_acquire(void) {
    pthread_mutex_lock(&surface_mutex);
    ANativeWindow *window = current_window;
    if (window != NULL) ANativeWindow_acquire(window);
    pthread_mutex_unlock(&surface_mutex);
    return window;
}

int zqurm_surface_poll_touch(ZqurmTouchEvent *event_out) {
    if (event_out == NULL) return 0;
    pthread_mutex_lock(&input_mutex);
    if (touch_tail == touch_head) {
        pthread_mutex_unlock(&input_mutex);
        return 0;
    }
    *event_out = touch_queue[touch_tail];
    touch_tail = (touch_tail + 1U) % TOUCH_QUEUE_CAPACITY;
    pthread_mutex_unlock(&input_mutex);
    return 1;
}

int zqurm_surface_poll_key(ZqurmKeyEvent *event_out) {
    if (event_out == NULL) return 0;
    pthread_mutex_lock(&key_mutex);
    if (key_tail == key_head) {
        pthread_mutex_unlock(&key_mutex);
        return 0;
    }
    *event_out = key_queue[key_tail];
    key_tail = (key_tail + 1U) % KEY_QUEUE_CAPACITY;
    pthread_mutex_unlock(&key_mutex);
    return 1;
}

void zqurm_surface_set_size(int32_t width, int32_t height) {
    pthread_mutex_lock(&surface_mutex);
    surface_width = width;
    surface_height = height;
    pthread_mutex_unlock(&surface_mutex);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativeSetSurface(
    JNIEnv *env, jclass clazz, jobject surface) {
    (void) clazz;
    ANativeWindow *next = surface != NULL ? ANativeWindow_fromSurface(env, surface) : NULL;
    pthread_mutex_lock(&surface_mutex);
    ANativeWindow *previous = current_window;
    current_window = next;
    if (next != NULL) {
        surface_width = ANativeWindow_getWidth(next);
        surface_height = ANativeWindow_getHeight(next);
    } else {
        surface_width = 0;
        surface_height = 0;
    }
    pthread_mutex_unlock(&surface_mutex);
    if (previous != NULL) ANativeWindow_release(previous);
    __android_log_print(ANDROID_LOG_INFO, LOG_TAG, "Surface %s", next != NULL ? "attached" : "detached");
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativeSurfaceChanged(
    JNIEnv *env, jclass clazz, jint width, jint height) {
    (void) env;
    (void) clazz;
    zqurm_surface_set_size(width, height);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativeQueueTouch(
    JNIEnv *env, jclass clazz, jint action, jint pointer_id,
    jfloat x, jfloat y, jlong event_time_ms) {
    (void) env;
    (void) clazz;
    push_touch(action, pointer_id, x, y, event_time_ms);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativeQueueKey(
    JNIEnv *env, jclass clazz, jint action, jint key_code,
    jint unicode_code_point, jint meta_state, jlong event_time_ms) {
    (void) env;
    (void) clazz;
    push_key(action, key_code, unicode_code_point, meta_state, event_time_ms);
}

JNIEXPORT jboolean JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativePollKeyEvent(JNIEnv *env, jclass clazz, jlongArray output) {
    (void) clazz;
    if (output == NULL || (*env)->GetArrayLength(env, output) < 5) return JNI_FALSE;
    ZqurmKeyEvent event;
    if (!zqurm_surface_poll_key(&event)) return JNI_FALSE;
    jlong values[5] = {event.action, event.android_key_code, event.unicode_code_point,
                       event.meta_state, event.event_time_ms};
    (*env)->SetLongArrayRegion(env, output, 0, 5, values);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativePollTouchEvent(JNIEnv *env, jclass clazz, jdoubleArray output) {
    (void) clazz;
    if (output == NULL || (*env)->GetArrayLength(env, output) < 5) return JNI_FALSE;
    ZqurmTouchEvent event;
    if (!zqurm_surface_poll_touch(&event)) return JNI_FALSE;
    jdouble values[5] = {event.action, event.pointer_id, event.x, event.y, (jdouble) event.event_time_ms};
    (*env)->SetDoubleArrayRegion(env, output, 0, 5, values);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativeHasSurface(
    JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    ANativeWindow *window = zqurm_surface_acquire();
    if (window == NULL) return JNI_FALSE;
    ANativeWindow_release(window);
    return JNI_TRUE;
}

JNIEXPORT jintArray JNICALL
Java_com_zqurmforge_launcher_NativeGameSurface_nativeGetSurfaceSize(
    JNIEnv *env, jclass clazz) {
    (void) clazz;
    pthread_mutex_lock(&surface_mutex);
    jint values[2] = {surface_width, surface_height};
    pthread_mutex_unlock(&surface_mutex);
    jintArray result = (*env)->NewIntArray(env, 2);
    if (result != NULL) (*env)->SetIntArrayRegion(env, result, 0, 2, values);
    return result;
}
