#include <jni.h>
#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <stdio.h>
#include <string.h>
#include <pthread.h>

#define EGL_LOG_TAG "ZqurmForge-EGL"

static pthread_mutex_t egl_mutex = PTHREAD_MUTEX_INITIALIZER;
static EGLDisplay zq_display = EGL_NO_DISPLAY;
static EGLContext zq_context = EGL_NO_CONTEXT;
static EGLSurface zq_surface = EGL_NO_SURFACE;
static ANativeWindow *zq_window = NULL;

static void destroy_locked(void) {
    if (zq_display != EGL_NO_DISPLAY) {
        eglMakeCurrent(zq_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
        if (zq_surface != EGL_NO_SURFACE) eglDestroySurface(zq_display, zq_surface);
        if (zq_context != EGL_NO_CONTEXT) eglDestroyContext(zq_display, zq_context);
        eglTerminate(zq_display);
    }
    zq_display = EGL_NO_DISPLAY;
    zq_context = EGL_NO_CONTEXT;
    zq_surface = EGL_NO_SURFACE;
    if (zq_window != NULL) ANativeWindow_release(zq_window);
    zq_window = NULL;
}

JNIEXPORT jint JNICALL
Java_com_zqurmforge_launcher_NativeEglBridge_nativeCreate(
    JNIEnv *env, jclass clazz, jobject surface) {
    (void) clazz;
    if (surface == NULL) return -1;
    ANativeWindow *window = ANativeWindow_fromSurface(env, surface);
    if (window == NULL) return -2;

    pthread_mutex_lock(&egl_mutex);
    destroy_locked();
    zq_window = window;
    zq_display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (zq_display == EGL_NO_DISPLAY) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -3;
    }
    EGLint major = 0, minor = 0;
    if (!eglInitialize(zq_display, &major, &minor)) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -4;
    }

    const EGLint preferred_config_attributes[] = {
        EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
        EGL_RENDERABLE_TYPE, 0x0040, /* EGL_OPENGL_ES3_BIT_KHR */
        EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8,
        EGL_DEPTH_SIZE, 24, EGL_STENCIL_SIZE, 8, EGL_NONE
    };
    const EGLint fallback_config_attributes[] = {
        EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
        EGL_RENDERABLE_TYPE, 0x0040, /* EGL_OPENGL_ES3_BIT_KHR */
        EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8,
        EGL_DEPTH_SIZE, 16, EGL_NONE
    };
    EGLConfig config = NULL;
    EGLint config_count = 0;
    EGLBoolean config_ok = eglChooseConfig(zq_display, preferred_config_attributes, &config, 1, &config_count);
    if (!config_ok || config_count < 1) {
        config_count = 0;
        config_ok = eglChooseConfig(zq_display, fallback_config_attributes, &config, 1, &config_count);
    }
    if (!config_ok || config_count < 1) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -5;
    }

    EGLint visual = 0;
    eglGetConfigAttrib(zq_display, config, EGL_NATIVE_VISUAL_ID, &visual);
    ANativeWindow_setBuffersGeometry(zq_window, 0, 0, visual);
    zq_surface = eglCreateWindowSurface(zq_display, config, zq_window, NULL);
    if (zq_surface == EGL_NO_SURFACE) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -6;
    }

    if (!eglBindAPI(EGL_OPENGL_ES_API)) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -7;
    }
    const EGLint context_attributes[] = {EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE};
    zq_context = eglCreateContext(zq_display, config, EGL_NO_CONTEXT, context_attributes);
    if (zq_context == EGL_NO_CONTEXT) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -8;
    }
    if (!eglMakeCurrent(zq_display, zq_surface, zq_surface, zq_context)) {
        destroy_locked();
        pthread_mutex_unlock(&egl_mutex);
        return -9;
    }
    /* Release the context from the UI thread; the game thread makes it current. */
    eglMakeCurrent(zq_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    pthread_mutex_unlock(&egl_mutex);
    return 0;
}

JNIEXPORT jint JNICALL
Java_com_zqurmforge_launcher_NativeEglBridge_nativeMakeCurrent(JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&egl_mutex);
    if (zq_display == EGL_NO_DISPLAY || zq_surface == EGL_NO_SURFACE || zq_context == EGL_NO_CONTEXT) {
        pthread_mutex_unlock(&egl_mutex);
        return -1;
    }
    EGLBoolean ok = eglMakeCurrent(zq_display, zq_surface, zq_surface, zq_context);
    EGLint error = ok ? EGL_SUCCESS : eglGetError();
    pthread_mutex_unlock(&egl_mutex);
    return ok ? 0 : (jint) error;
}

JNIEXPORT jint JNICALL
Java_com_zqurmforge_launcher_NativeEglBridge_nativeSwapBuffers(JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&egl_mutex);
    if (zq_display == EGL_NO_DISPLAY || zq_surface == EGL_NO_SURFACE) {
        pthread_mutex_unlock(&egl_mutex);
        return -1;
    }
    EGLBoolean ok = eglSwapBuffers(zq_display, zq_surface);
    EGLint error = ok ? EGL_SUCCESS : eglGetError();
    pthread_mutex_unlock(&egl_mutex);
    return ok ? 0 : (jint) error;
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeEglBridge_nativeClear(JNIEnv *env, jclass clazz, jfloat r, jfloat g, jfloat b, jfloat a) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&egl_mutex);
    if (zq_context != EGL_NO_CONTEXT) {
        glViewport(0, 0, zq_window != NULL ? ANativeWindow_getWidth(zq_window) : 0,
                   zq_window != NULL ? ANativeWindow_getHeight(zq_window) : 0);
        glClearColor(r, g, b, a);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
    }
    pthread_mutex_unlock(&egl_mutex);
}

JNIEXPORT jstring JNICALL
Java_com_zqurmforge_launcher_NativeEglBridge_nativeGetRendererInfo(JNIEnv *env, jclass clazz) {
    (void) clazz;
    const GLubyte *vendor = glGetString(GL_VENDOR);
    const GLubyte *renderer = glGetString(GL_RENDERER);
    const GLubyte *version = glGetString(GL_VERSION);
    char info[1024];
    snprintf(info, sizeof(info), "Vendor: %s\nRenderer: %s\nOpenGL: %s",
             vendor != NULL ? (const char *) vendor : "unknown",
             renderer != NULL ? (const char *) renderer : "unknown",
             version != NULL ? (const char *) version : "unknown");
    return (*env)->NewStringUTF(env, info);
}

JNIEXPORT void JNICALL
Java_com_zqurmforge_launcher_NativeEglBridge_nativeDestroy(JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    pthread_mutex_lock(&egl_mutex);
    destroy_locked();
    pthread_mutex_unlock(&egl_mutex);
}
