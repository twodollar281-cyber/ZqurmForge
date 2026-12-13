#include <jni.h>
#include <pthread.h>
#include <stdint.h>

typedef void (*ZqurmGlfwKeyCallback)(void *, int, int, int, int);
typedef void (*ZqurmGlfwCharCallback)(void *, unsigned int);
typedef void (*ZqurmGlfwCursorCallback)(void *, double, double);
typedef void (*ZqurmGlfwMouseButtonCallback)(void *, int, int, int);

static pthread_mutex_t callback_mutex = PTHREAD_MUTEX_INITIALIZER;
static void *glfw_window = NULL;
static ZqurmGlfwKeyCallback key_callback = NULL;
static ZqurmGlfwCharCallback char_callback = NULL;
static ZqurmGlfwCursorCallback cursor_callback = NULL;
static ZqurmGlfwMouseButtonCallback mouse_callback = NULL;

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGlfwCallbacks_nativeRegisterCallbacks(
    JNIEnv *env, jclass clazz, jlong window, jlong key, jlong character,
    jlong cursor, jlong mouse) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&callback_mutex);
    glfw_window = (void *) (intptr_t) window;
    key_callback = (ZqurmGlfwKeyCallback) (uintptr_t) key;
    char_callback = (ZqurmGlfwCharCallback) (uintptr_t) character;
    cursor_callback = (ZqurmGlfwCursorCallback) (uintptr_t) cursor;
    mouse_callback = (ZqurmGlfwMouseButtonCallback) (uintptr_t) mouse;
    pthread_mutex_unlock(&callback_mutex);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGlfwCallbacks_nativeClearCallbacks(
    JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&callback_mutex);
    glfw_window = NULL;
    key_callback = NULL;
    char_callback = NULL;
    cursor_callback = NULL;
    mouse_callback = NULL;
    pthread_mutex_unlock(&callback_mutex);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGlfwCallbacks_nativeDispatchKey(
    JNIEnv *env, jclass clazz, jint key, jint scancode, jint action, jint mods) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&callback_mutex);
    void *window = glfw_window;
    ZqurmGlfwKeyCallback callback = key_callback;
    pthread_mutex_unlock(&callback_mutex);
    if (window != NULL && callback != NULL) callback(window, key, scancode, action, mods);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGlfwCallbacks_nativeDispatchChar(
    JNIEnv *env, jclass clazz, jint code_point) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&callback_mutex);
    void *window = glfw_window;
    ZqurmGlfwCharCallback callback = char_callback;
    pthread_mutex_unlock(&callback_mutex);
    if (window != NULL && callback != NULL) callback(window, (unsigned int) code_point);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGlfwCallbacks_nativeDispatchCursor(
    JNIEnv *env, jclass clazz, jdouble x, jdouble y) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&callback_mutex);
    void *window = glfw_window;
    ZqurmGlfwCursorCallback callback = cursor_callback;
    pthread_mutex_unlock(&callback_mutex);
    if (window != NULL && callback != NULL) callback(window, x, y);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeGlfwCallbacks_nativeDispatchMouseButton(
    JNIEnv *env, jclass clazz, jint button, jint action, jint mods) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&callback_mutex);
    void *window = glfw_window;
    ZqurmGlfwMouseButtonCallback callback = mouse_callback;
    pthread_mutex_unlock(&callback_mutex);
    if (window != NULL && callback != NULL) callback(window, button, action, mods);
}
